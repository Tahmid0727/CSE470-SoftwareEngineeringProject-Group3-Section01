package com.isp.config;

import com.isp.service.CustomUserDetailsService;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                             CustomUserDetailsService userDetailsService) throws Exception {

        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/css/**", "/403").permitAll()

                .requestMatchers("/accounts/**").hasRole("ADMIN")
                .requestMatchers("/tickets/manage/workload",
                        "/tickets/manage/escalated",
                        "/tickets/manage/*/escalation",
                        "/tickets/manage/*/reopening/review",
                        "/tickets/manage/*/status",
                        "/tickets/manage/*/comments",
                        "/tickets/manage/*/assignment/remove").hasRole("ADMIN")
                .requestMatchers("/tickets/assigned", "/tickets/assigned/**").hasRole("SUPPORT_TECHNICIAN")
                .requestMatchers("/tickets/manage", "/tickets/manage/**").hasAnyRole("ADMIN", "ISP_EMPLOYEE")
                .requestMatchers("/tickets", "/tickets/**").hasRole("CUSTOMER")

                .requestMatchers("/admin/dashboard").hasRole("ADMIN")

                .requestMatchers("/home", "/profile", "/change-password")
                .hasAnyRole("ADMIN", "ISP_EMPLOYEE", "SUPPORT_TECHNICIAN", "CUSTOMER")

                .anyRequest().authenticated()
            )

            .formLogin(form -> form
                .loginPage("/login")
                .defaultSuccessUrl("/home", true)
                .permitAll()
            )

            .exceptionHandling(exception -> exception
                .accessDeniedPage("/403")
            )

            .logout(logout -> logout
                .logoutSuccessUrl("/login?logout")
            );

        return http.build();
    }
}
