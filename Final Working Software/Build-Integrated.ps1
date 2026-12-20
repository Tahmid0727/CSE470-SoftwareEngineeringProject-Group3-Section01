param(
    [switch]$Run,
    [switch]$Offline,
    [string]$MavenLocalRepository
)

$ErrorActionPreference = 'Stop'
$workspace = Split-Path -Parent $PSScriptRoot
$helpdesk = Join-Path $workspace 'Person-D/src/main'
$archiveRelativePath = 'Final Working Software/Final Project Software.zip'
$output = Join-Path $PSScriptRoot 'Final Project Software - Version 1.1.zip'
$buildRoot = Join-Path $workspace ('target/integration-' + [Guid]::NewGuid().ToString('N'))
$temporaryZip = Join-Path $PSScriptRoot ('.abcd-' + [Guid]::NewGuid().ToString('N') + '.zip')
$utf8 = [Text.UTF8Encoding]::new($false)

function Edit-Source($File, $Pattern, $Replacement) {
    $source = [IO.File]::ReadAllText($File)
    $match = [regex]::Matches($source, $Pattern)
    if ($match.Count -ne 1) { throw "Expected one integration anchor in $File, found $($match.Count)." }
    $updated = $source.Substring(0, $match[0].Index) + $Replacement + $source.Substring($match[0].Index + $match[0].Length)
    [IO.File]::WriteAllText($File, $updated, $utf8)
}

try {
    [void][IO.Directory]::CreateDirectory($buildRoot)
    $snapshot = Join-Path $buildRoot 'original-snapshot.zip'
    & git -C $workspace archive --format=zip "--output=$snapshot" a4e8fb5 -- $archiveRelativePath
    if ($LASTEXITCODE -ne 0) { throw 'Could not read the original A-C ZIP from Git commit a4e8fb5.' }
    $baseFolder = Join-Path $buildRoot 'base'
    Expand-Archive -LiteralPath $snapshot -DestinationPath $baseFolder
    $assemblyFolder = Join-Path $buildRoot 'assembly'
    Expand-Archive -LiteralPath (Join-Path $baseFolder $archiveRelativePath) -DestinationPath $assemblyFolder
    $base = @(Get-ChildItem -LiteralPath $assemblyFolder -Directory)
    if ($base.Count -ne 1 -or !(Test-Path -LiteralPath (Join-Path $base[0].FullName 'pom.xml'))) {
        throw 'Expected one Maven project in the original ZIP.'
    }
    $project = $base[0].FullName
    $java = Join-Path $project 'src/main/java'
    $resources = Join-Path $project 'src/main/resources'
    $helpdeskJava = Join-Path $helpdesk 'java'
    $sharedHelpdeskFiles = @('com/isp/entity/SupportTicket.java', 'com/isp/repository/SupportTicketRepository.java',
        'com/isp/repository/UserRepository.java')

    # Copy Person D's feature code and resolve the shared files explicitly below.
    foreach ($file in Get-ChildItem -LiteralPath $helpdeskJava -Recurse -File -Filter '*.java') {
        $relative = $file.FullName.Substring($helpdeskJava.Length + 1).Replace('\', '/')
        $destination = Join-Path $java $relative
        if (!(Test-Path -LiteralPath $destination) -or $relative -in $sharedHelpdeskFiles) {
            [void][IO.Directory]::CreateDirectory((Split-Path -Parent $destination))
            Copy-Item -LiteralPath $file.FullName -Destination $destination
        }
    }

    Copy-Item -LiteralPath (Join-Path $helpdesk 'resources/templates/tickets') -Destination (Join-Path $resources 'templates') -Recurse
    Copy-Item -LiteralPath (Join-Path $helpdesk 'resources/static/css/style.css') -Destination (Join-Path $resources 'static/css/helpdesk.css')
    foreach ($template in Get-ChildItem -LiteralPath (Join-Path $resources 'templates/tickets') -Recurse -File -Filter '*.html') {
        Edit-Source $template.FullName '/css/style\.css' '/css/helpdesk.css'
    }

    $security = [IO.File]::ReadAllText((Join-Path $helpdeskJava 'com/isp/config/SecurityConfig.java'))
    $ticketRules = [regex]::Match($security, '(?ms)^\s*\.requestMatchers\("/tickets/manage/escalated".*?\.requestMatchers\("/tickets", "/tickets/\*\*"\)\.hasRole\("CUSTOMER"\)').Value.TrimStart()
    if (!$ticketRules) { throw 'Could not locate the Person D ticket access rules.' }
    $accountRule = '.requestMatchers("/accounts/**", "/admin/dashboard", "/admin/reports/**",'
    Edit-Source (Join-Path $java 'com/isp/config/SecurityConfig.java') ([regex]::Escape($accountRule)) "$ticketRules`r`n            $accountRule"

    Edit-Source (Join-Path $java 'com/isp/repository/UserRepository.java') '    Optional<User> findByEmail\(String email\);' @'
    Optional<User> findByEmail(String email);

    /** Locks the customer while a subscription is being created. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.id = :id")
    Optional<User> findByIdForUpdate(@Param("id") Long id);
'@

    Edit-Source (Join-Path $java 'com/isp/repository/SupportTicketRepository.java') '    long countByStatus\(TicketStatus status\);' @'
    long countByStatus(TicketStatus status);

    @EntityGraph(attributePaths = "assignedTechnician")
    @Query("select ticket from SupportTicket ticket")
    List<SupportTicket> findAllForReports();
'@
    $reportFile = Join-Path $java 'com/isp/controller/ReportController.java'
    foreach ($file in @((Join-Path $java 'com/isp/controller/DashboardController.java'), $reportFile)) {
        Edit-Source $file 'supportTicketRepository\.countByStatus\("OPEN"\)' 'supportTicketRepository.countByStatus(com.isp.entity.SupportTicket.TicketStatus.OPEN)'
    }
    $report = [IO.File]::ReadAllText($reportFile)
    if (!$report.Contains('ticket.getCreatedDate()') -or !$report.Contains('ticket.getResolvedDate()')) { throw 'Expected the original ticket report date fields.' }
    $report = $report.Replace('supportTicketRepository.findAll()', 'supportTicketRepository.findAllForReports()')
    $report = $report.Replace('ticket.getCreatedDate()', 'ticketDate(ticket.getCreatedAt())').Replace('ticket.getResolvedDate()', 'ticketDate(ticket.getResolvedAt())')
    [IO.File]::WriteAllText($reportFile, $report, $utf8)
    Edit-Source $reportFile '\}(\s*)\z' @'
    private LocalDate ticketDate(java.time.Instant timestamp) {
        return timestamp == null ? null : timestamp.atOffset(java.time.ZoneOffset.UTC).toLocalDate();
    }
}
'@

    Edit-Source (Join-Path $resources 'templates/home.html') '<form th:action="@\{/logout\}" method="post">' @'
<p sec:authorize="hasRole('CUSTOMER')"><a th:href="@{/tickets}">My support tickets</a></p>
    <p sec:authorize="hasRole('SUPPORT_TECHNICIAN')"><a th:href="@{/tickets/assigned}">Assigned tickets</a></p>
    <p sec:authorize="hasAnyRole('ADMIN','ISP_EMPLOYEE')"><a th:href="@{/tickets/manage}">Manage tickets</a></p>

    <form th:action="@{/logout}" method="post">
'@

    Edit-Source (Join-Path $resources 'application.properties') '/isp_management\?' '/isp_management_abcd?'
    Edit-Source (Join-Path $project 'database/create_database.sql') '\bisp_management\b' 'isp_management_abcd'
    Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'README-INTEGRATED.md') -Destination (Join-Path $project 'README-RUN.md')
    Copy-Item -LiteralPath (Join-Path $PSScriptRoot 'RUN-ABCD.bat') -Destination (Join-Path $project 'RUN-WINDOWS.bat')

    $maven = @('-B', '-f', (Join-Path $project 'pom.xml'), '-Dmaven.test.skip=true', 'package')
    if ($Offline) { $maven = @('-o') + $maven }
    if ($MavenLocalRepository) { $maven = @("-Dmaven.repo.local=$MavenLocalRepository") + $maven }
    & mvn @maven
    if ($LASTEXITCODE -ne 0) { throw "Integrated Maven build failed ($LASTEXITCODE)." }

    $jarName = 'isp-management-integrated-1.0.0.jar'
    $jar = Join-Path $project "target/$jarName"
    Copy-Item -LiteralPath $jar -Destination (Join-Path $project $jarName) -Force
    Compress-Archive -LiteralPath @((Join-Path $project 'src'), (Join-Path $project 'database'),
        (Join-Path $project 'pom.xml'), (Join-Path $project 'README-RUN.md'), (Join-Path $project 'RUN-WINDOWS.bat'),
        (Join-Path $project $jarName)) -DestinationPath $temporaryZip
    if (Test-Path -LiteralPath $output) { [IO.File]::Replace($temporaryZip, $output, "$temporaryZip.backup") }
    else { [IO.File]::Move($temporaryZip, $output) }
    Write-Output "Integrated ZIP: $output"
    if ($Run) {
        if (!$env:DB_PASSWORD) {
            $password = Read-Host 'MySQL password (press Enter if empty)' -AsSecureString
            $env:DB_PASSWORD = [Net.NetworkCredential]::new('', $password).Password
        }
        & java -jar $jar
        if ($LASTEXITCODE -ne 0) { throw "Integrated application exited with code $LASTEXITCODE." }
    }
} finally {
    if (Test-Path -LiteralPath $temporaryZip) { Remove-Item -LiteralPath $temporaryZip }
    if (Test-Path -LiteralPath "$temporaryZip.backup") { Remove-Item -LiteralPath "$temporaryZip.backup" }
    if (Test-Path -LiteralPath $buildRoot) {
        $resolved = (Resolve-Path -LiteralPath $buildRoot).Path
        $target = (Resolve-Path -LiteralPath (Join-Path $workspace 'target')).Path + [IO.Path]::DirectorySeparatorChar
        if ($resolved.StartsWith($target, [StringComparison]::OrdinalIgnoreCase) -and !(Get-Item -LiteralPath $resolved).LinkType) {
            Remove-Item -LiteralPath $resolved -Recurse -Force
        }
    }
}
