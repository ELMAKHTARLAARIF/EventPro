package com.eventpro.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;

@Component
public class CustomAuthenticationEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException ex) throws IOException {

        response.setStatus(401);
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("WWW-Authenticate", "Basic realm=\"EventPro\"");

        response.getWriter().write("""
                {"timestamp":"%s","status":401,"error":"Unauthorized","message":"Authentification requise ou identifiants invalides","path":"%s"}
                """.formatted(LocalDateTime.now(), request.getRequestURI()));
    }
}