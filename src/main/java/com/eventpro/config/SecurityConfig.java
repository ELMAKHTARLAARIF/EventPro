package com.eventpro.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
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

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // CSRF disabled: EventPro is a stateless REST API. Every request carries its own
                // credentials in the Authorization header, and no session cookie exists that a
                // browser could send automatically, so a CSRF attack has nothing to exploit.
                .csrf(csrf -> csrf.disable())

                // No HttpSession is created: credentials are checked on every request.
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // HTTP Basic with realm "EventPro"
                .httpBasic(basic -> basic.realmName("EventPro"))

                .authorizeHttpRequests(auth -> auth

                        // 1. Public: Swagger + event catalogue (read only)
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/evenements/**").permitAll()

                        // 2. Event management: organisateur + admin
                        .requestMatchers(HttpMethod.POST, "/api/evenements/**").hasAnyRole("ORGANISATEUR", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/evenements/**").hasAnyRole("ORGANISATEUR", "ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/evenements/**").hasAnyRole("ORGANISATEUR", "ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/evenements/**").hasAnyRole("ORGANISATEUR", "ADMIN")

                        // 3. Reservations and payments: client + admin
                        .requestMatchers("/api/reservations/**").hasAnyRole("CLIENT", "ADMIN")
                        .requestMatchers("/api/paiements/**").hasAnyRole("CLIENT", "ADMIN")

                        // 4. Ticket validation: agent de contrôle + admin
                        .requestMatchers("/api/billets/valider/**").hasAnyRole("AGENT_CONTROLE", "ADMIN")

                        // 5. Administration: admin only
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")

                        // 6. Everything not declared above requires authentication
                        .anyRequest().authenticated()
                );

        return http.build();
    }

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder encoder) {
        UserDetails admin = User.withUsername("admin").password(encoder.encode("Admin@123")).roles("ADMIN").build();

        UserDetails organisateur = User.withUsername("organisateur").password(encoder.encode("Orga@123")).roles("ORGANISATEUR").build();

        UserDetails agent = User.withUsername("agent").password(encoder.encode("Agent@123")).roles("AGENT_CONTROLE").build();

        UserDetails client = User.withUsername("client").password(encoder.encode("Client@123")).roles("CLIENT").build();

        return new InMemoryUserDetailsManager(admin, organisateur, agent, client);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}