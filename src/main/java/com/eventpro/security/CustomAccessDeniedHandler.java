package com.eventpro.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;

@Component
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException ex) throws IOException {

        response.setStatus(403);
        response.setContentType("application/json;charset=UTF-8");

        response.getWriter().write("""
                {"timestamp":"%s","status":403,"error":"Forbidden","message":"Acces refuse : droits insuffisants","path":"%s"}
                """.formatted(LocalDateTime.now(), request.getRequestURI()));
    }
}