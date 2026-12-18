# CSE470-SoftwareEngineeringProject-Group3-Section01
Software Engineering Project for CSE 470, BRACU
## Sprint 2 – User Management

### Implemented Features

1. **Profile Management**
   - Users can view and update their personal information.
   - Users can update their phone number and address.

2. **Account Management**
   - Administrators can create customer and ISP employee accounts.
   - Administrators can search for accounts by name or email.
   - Administrators can activate and deactivate accounts.

3. **Password Management**
   - Users can change their passwords.
   - Passwords are securely stored using BCrypt hashing.

4. **Role-Based Access Control (RBAC)**
   - Access is restricted according to user roles.
   - Only administrators can access account management features.
   - Unauthorized access displays a custom 403 Access Denied page.



### Automatic technician assignment

From a managed ticket, an administrator or ISP employee can assign an active support technician automatically. The score is the number of assigned Open, In Progress, and Escalated tickets plus the number of those tickets with staff-confirmed High or Critical priority. This counts urgent work twice using the existing workload totals. The lowest score wins, with the lowest technician account ID breaking ties. The system has no technician skill records to match against ticket categories.

Automatic assignment preserves an existing assignee. The **Automatically reassign** action chooses from the other active technicians. Concurrent automatic requests take a shared database row lock before calculating workload, so each request sees the preceding committed assignment. Hibernate creates the `automatic_assignment_lock` table on startup with the existing schema update setting.

### Login Demo (Sprint 1)

A basic login page made using Spring Boot, Spring Security, HTML/CSS and MySQL.

**Demo credentials:**
- Email: `admin@isp.com`
- Password: `admin123`

These credentials are automatically created by Spring Boot when the application starts for the first time.
