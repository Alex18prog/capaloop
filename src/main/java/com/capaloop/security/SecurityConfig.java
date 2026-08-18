package com.capaloop.security;

import com.capaloop.domain.Role;
import com.capaloop.dto.ErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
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
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.util.Map;

/**
 * Fase 3: autenticacion con JWT, sin estado de sesion. POST /api/auth/login
 * (ver AuthController) autentica usuario/contrasena contra el
 * UserDetailsService de abajo (via AuthenticationManager) y devuelve un
 * token; a partir de ahi, JwtAuthenticationFilter valida ese token en cada
 * peticion sin volver a tocar el UserDetailsService (el rol viaja dentro
 * del propio token). Los 5 usuarios en memoria son los mismos de la Fase 2
 * -uno por rol, dos QUALITY_MANAGER-: solo cambio el mecanismo de
 * autenticacion, no quien puede autenticarse ni con que rol.
 *
 * CSRF sigue desactivado: la API es stateless (sin cookies de sesion), y
 * la proteccion CSRF esta pensada para flujos autenticados por cookie.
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

    /** Usado por AuthController para verificar usuario/contrasena en /api/auth/login. */
    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService userDetailsService,
                                                         PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, JwtAuthenticationFilter jwtAuthenticationFilter)
            throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/login").permitAll()
                        .requestMatchers("/h2-console/**").permitAll()
                        .anyRequest().authenticated())
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin())) // necesario para la consola H2
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
                .exceptionHandling(ex -> ex
                        .accessDeniedHandler(jsonAccessDeniedHandler())
                        .authenticationEntryPoint(jsonAuthenticationEntryPoint()));
        return http.build();
    }

    @Bean
    public AccessDeniedHandler jsonAccessDeniedHandler() {
        ObjectMapper objectMapper = new ObjectMapper();
        return (request, response, accessDeniedException) -> {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.getWriter().write(
                    objectMapper.writeValueAsString(new ErrorResponse("No tienes permiso para realizar esta accion")));
        };
    }

    /** Se dispara cuando una peticion sin token (o con uno invalido/expirado) pide un endpoint protegido. */
    @Bean
    public AuthenticationEntryPoint jsonAuthenticationEntryPoint() {
        ObjectMapper objectMapper = new ObjectMapper();
        return (request, response, authException) -> {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write(objectMapper.writeValueAsString(
                    new ErrorResponse("Falta autenticacion valida: token ausente, invalido o expirado")));
        };
    }
}
