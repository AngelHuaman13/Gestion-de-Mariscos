package com.gestionhoteles.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/",
                    "/css/**",
                    "/js/**",
                    "/img/**",
                    "/icons/**",
                    "/login",
                    "/registro",
                    "/h2-console/**",
                    "/api/**",
                    "/error"
                ).permitAll()
                .anyRequest().permitAll()
            )
            // AGREGA ESTO: Configuración de Logout para que te mande a la tienda al cerrar sesión
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/") // Te manda a la tienda pública en lugar del login
                .permitAll()
            )
            .csrf(csrf -> csrf.disable())
            .headers(headers -> headers
                .frameOptions(frame -> frame.sameOrigin())
            );

        return http.build();
    }
}