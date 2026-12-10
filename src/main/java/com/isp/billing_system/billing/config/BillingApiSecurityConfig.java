

package com.isp.billing_system.billing.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class BillingApiSecurityConfig {

    @Bean
    @Order(1)
    public SecurityFilterChain billingSecurityFilterChain(
            HttpSecurity http) throws Exception {

        http
            .securityMatcher("/api/invoices/**")
            .authorizeHttpRequests(auth -> auth
                .anyRequest().permitAll()
            )
            .csrf(csrf -> csrf.disable());

        return http.build();
    }
}
