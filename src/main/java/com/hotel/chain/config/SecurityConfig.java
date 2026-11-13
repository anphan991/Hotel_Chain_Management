package com.hotel.chain.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**", "/ws/**"))
            .authorizeHttpRequests(auth -> auth
                // Tài nguyên tĩnh và endpoint công khai
                .requestMatchers(
                    "/", "/index", "/home", "/about",
                    "/branches/**", "/rooms/**",
                    "/login", "/register", "/forgot-password",
                    "/css/**", "/js/**", "/images/**", "/vendor/**", "/favicon.ico",
                    "/ws/**"
                ).permitAll()

                // Phân quyền theo vai trò
                .requestMatchers("/admin/**").hasRole("ADMIN")
                .requestMatchers("/manager/**").hasAnyRole("MANAGER", "ADMIN")
                .requestMatchers("/reception/**").hasAnyRole("RECEPTIONIST", "MANAGER", "ADMIN")
                .requestMatchers("/housekeeping/**").hasAnyRole("HOUSEKEEPER", "MANAGER", "ADMIN")
                .requestMatchers("/customer/**").hasAnyRole("CUSTOMER", "ADMIN")

                // Mọi request khác cần đăng nhập
                .anyRequest().authenticated()
            )
            .formLogin(login -> login
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/", false)
                .failureUrl("/login?error=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout=true")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID", "ACCESS_TOKEN")
                .permitAll()
            );

        return http.build();
    }
}
