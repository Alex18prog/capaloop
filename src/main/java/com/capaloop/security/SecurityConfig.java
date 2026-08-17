package com.capaloop.security;

import com.capaloop.domain.Role;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.util.Map;

/**
 * Fase 2: autenticacion HTTP Basic con usuarios EN MEMORIA -suficiente para
 * desarrollo, tal y como pedia el encargo-. El dia que haga falta gestionar
 * usuarios de verdad (altas, bajas, cambio de contrasena) esto se sustituye
 * por un UserDetailsService respaldado por una tabla, sin tocar el resto de
 * la app: los controladores y guards solo dependen de Authentication/Role,
 * nunca de como se autentico.
 *
 * CSRF va desactivado porque la API es sin sesion (HTTP Basic, sin cookies):
 * la proteccion CSRF esta pensada para flujos autenticados por cookie, aqui
 * no aporta nada y solo estorbaria a clientes API.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    /** username -> rol unico. Todas las contrasenas de desarrollo son "password123". */
    private static final Map<String, Role> DEV_USERS = Map.of(
            "reporter1", Role.REPORTER,
            "deptowner1", Role.DEPARTMENT_OWNER,
            "qm1", Role.QUALITY_MANAGER,
            "qm2", Role.QUALITY_MANAGER,
            "auditor1", Role.AUDITOR
    );

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder passwordEncoder) {
        UserDetails[] users = DEV_USERS.entrySet().stream()
                .map(e -> User.withUsername(e.getKey())
                        .password(passwordEncoder.encode("password123"))
                        .roles(e.getValue().name())
                        .build())
                .toArray(UserDetails[]::new);
        return new InMemoryUserDetailsManager(users);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/h2-console/**").permitAll()
                        .anyRequest().authenticated())
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin())) // necesario para la consola H2
                .httpBasic(Customizer.withDefaults())
                .exceptionHandling(ex -> ex.accessDeniedHandler(jsonAccessDeniedHandler()));
        return http.build();
    }

    @Bean
    public AccessDeniedHandler jsonAccessDeniedHandler() {
        ObjectMapper objectMapper = new ObjectMapper();
        return (request, response, accessDeniedException) -> {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.getWriter().write(
                    objectMapper.writeValueAsString(new com.capaloop.dto.ErrorResponse(
                            "No tienes permiso para realizar esta accion")));
        };
    }
}
