package com.capaloop.web;

import com.capaloop.domain.Role;
import com.capaloop.dto.LoginRequest;
import com.capaloop.dto.LoginResponse;
import com.capaloop.security.JwtService;
import com.capaloop.security.SecurityRoles;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthController(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        // Si el usuario/contrasena no son validos, authenticate(...) lanza
        // BadCredentialsException (subclase de AuthenticationException), que
        // ApiExceptionHandler traduce a 401 con un mensaje claro.
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));

        Role role = SecurityRoles.singleRoleOf(authentication);
        String token = jwtService.generateToken(authentication.getName(), role);
        Instant expiresAt = Instant.now().plusSeconds(jwtService.getExpirationMinutes() * 60);

        return new LoginResponse(token, authentication.getName(), role.name(), expiresAt);
    }
}
