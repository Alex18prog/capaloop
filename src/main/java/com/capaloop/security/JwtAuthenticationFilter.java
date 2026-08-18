package com.capaloop.security;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Se ejecuta en cada peticion, antes de que llegue a ningun controlador.
 * Si trae "Authorization: Bearer <token>" y el token es valido, puebla el
 * SecurityContext con el usuario y su rol (extraidos del propio token, sin
 * tocar la base de datos: la API es completamente stateless). Si el token
 * falta, es invalido o esta expirado, simplemente NO autentica -no lanza
 * un error aqui- y deja que la cadena continue: sera el propio
 * SecurityFilterChain (authorizeHttpRequests + el AuthenticationEntryPoint
 * de SecurityConfig) quien devuelva un 401 claro si el endpoint pedido
 * requeria estar autenticado.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String HEADER = "Authorization";
    private static final String PREFIX = "Bearer ";

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                     @NonNull FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader(HEADER);

        if (header != null && header.startsWith(PREFIX) && SecurityContextHolder.getContext().getAuthentication() == null) {
            String token = header.substring(PREFIX.length());
            try {
                JwtService.ParsedToken parsed = jwtService.parse(token);
                var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + parsed.role().name()));
                var authentication = new UsernamePasswordAuthenticationToken(parsed.username(), null, authorities);
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (JwtException | IllegalArgumentException e) {
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }
}
