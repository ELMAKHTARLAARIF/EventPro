# Chapitre 3 — Configuration de Spring Security (théorie + implémentation EventPro)

---

## 3.1. Configuration moderne

### Les briques

- **`SecurityFilterChain`** : bean qui décrit la chaîne de filtres.
- **`HttpSecurity`** : constructeur (builder) de cette chaîne, injecté par Spring.
- **DSL Lambda** : chaque option se configure avec une lambda `x -> x.option()`. Obligatoire depuis Spring Security 7.

```java
@Bean
SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    http
        .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
        .httpBasic(Customizer.withDefaults());
    return http.build();
}
```

### Rôle de chaque mécanisme

| Méthode | Rôle | Exemple |
|---|---|---|
| `authorizeHttpRequests()` | Règles d'accès par URL (installe `AuthorizationFilter`). | `auth.anyRequest().authenticated()` |
| `requestMatchers()` | Désigne les URL/méthodes concernées. **Première règle correspondante gagne.** | `requestMatchers(HttpMethod.GET, "/api/v1/events/**")` |
| `csrf()` | Active/désactive la protection CSRF. | `csrf(c -> c.disable())` |
| `cors()` | Active `CorsFilter` avec un `CorsConfigurationSource`. | `cors(Customizer.withDefaults())` |
| `sessionManagement()` | Politique de session. | `sessionCreationPolicy(STATELESS)` |
| `httpBasic()` | Active `BasicAuthenticationFilter`, définit le realm. | `httpBasic(b -> b.realmName("EventPro"))` |
| `exceptionHandling()` | Définit les réponses 401 et 403. | `authenticationEntryPoint(...)`, `accessDeniedHandler(...)` |

---

## 3.2. Implémentation EventPro (Jour 4)

### Arborescence

```
src/main/java/com/eventpro/
├── config/
│   ├── SecurityConfig.java
│   ├── DevUsersProperties.java
│   └── OpenApiConfig.java
├── security/
│   ├── RestAuthenticationEntryPoint.java
│   └── RestAccessDeniedHandler.java
└── controller/
    ├── AuthController.java
    └── AdminController.java
```

### Dépendances (`../../../../Downloads/build.gradle`)

```groovy
implementation 'org.springframework.boot:spring-boot-starter-security'
testImplementation 'org.springframework.security:spring-security-test'
```

> Ne **pas** forcer de version de `spring-security-web` / `-config` : Spring Boot gère les versions. Le brief mentionne Boot 3.2 / Security 6 ; si votre projet est en Boot 4, c'est Security 7 et le code ci-dessous reste valable.

### `SecurityConfig.java`

```java
package com.eventpro.config;

import com.eventpro.security.RestAccessDeniedHandler;
import com.eventpro.security.RestAuthenticationEntryPoint;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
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
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // CSRF désactivé : EventPro est une API REST stateless. Chaque requête porte ses
            // identifiants dans l'en-tête Authorization et aucun cookie de session n'existe :
            // le navigateur n'envoie donc rien automatiquement, une attaque CSRF n'a rien à exploiter.
            .csrf(csrf -> csrf.disable())

            // CORS pour le frontend Angular (voir corsConfigurationSource())
            .cors(Customizer.withDefaults())

            // Aucune HttpSession : les identifiants sont revérifiés à chaque requête
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            // HTTP Basic avec le realm "EventPro"
            .httpBasic(basic -> basic.realmName("EventPro"))

            // Réponses JSON pour 401 et 403
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(authenticationEntryPoint)
                .accessDeniedHandler(accessDeniedHandler))

            // Règles du plus spécifique au plus général : la première qui correspond l'emporte
            .authorizeHttpRequests(auth -> auth

                // --- Public ---
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                .requestMatchers("/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/events/**").permitAll()

                // --- Événements : ORGANISATEUR + ADMIN ---
                .requestMatchers(HttpMethod.POST, "/api/v1/events").hasAnyRole("ORGANISATEUR", "ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/v1/events/**").hasAnyRole("ORGANISATEUR", "ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/v1/events/**").hasAnyRole("ORGANISATEUR", "ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/v1/events/**").hasAnyRole("ORGANISATEUR", "ADMIN")

                // --- Réservations ---
                .requestMatchers(HttpMethod.POST, "/api/v1/reservations").hasRole("CLIENT")
                .requestMatchers(HttpMethod.GET, "/api/v1/reservations/**").hasAnyRole("CLIENT", "ADMIN")

                // --- Paiements ---
                .requestMatchers(HttpMethod.POST, "/api/v1/payments").hasRole("CLIENT")
                .requestMatchers(HttpMethod.GET, "/api/v1/payments/**").hasAnyRole("CLIENT", "ADMIN")

                // --- Remboursements ---
                .requestMatchers(HttpMethod.POST, "/api/v1/refunds").hasAnyRole("CLIENT", "ADMIN")

                // --- Validation des billets ---
                .requestMatchers(HttpMethod.POST, "/api/v1/check-in").hasAnyRole("AGENT_CONTROLE", "ADMIN")

                // --- Administration ---
                .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")

                // --- Identité : tout utilisateur authentifié ---
                .requestMatchers(HttpMethod.GET, "/api/v1/auth/me").authenticated()

                // --- Par défaut : authentification obligatoire ---
                .anyRequest().authenticated());

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /** Comptes de test lus depuis application-dev.yml (brief 4.2 et 4.7). */
    @Bean
    @Profile("dev")
    public UserDetailsService userDetailsService(DevUsersProperties props, PasswordEncoder encoder) {
        List<UserDetails> users = props.users().stream()
            .map(u -> User.withUsername(u.username())
                .password(encoder.encode(u.password()))   // BCrypt
                .roles(u.role())                          // pas de préfixe ROLE_
                .build())
            .toList();
        return new InMemoryUserDetailsManager(users);
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("http://localhost:4200"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
```

> **Un seul** bean `PasswordEncoder` et **un seul** `UserDetailsService` dans l'application. Si vous gardez un `AppUserDetailsService` (base de données), désactivez-le (`@Profile("!dev")` ou retirez `@Service`) pendant le POC.

### `DevUsersProperties.java`

```java
package com.eventpro.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "eventpro.security")
public record DevUsersProperties(List<TestUser> users) {
    public record TestUser(String username, String password, String role) {}
}
```

Activez-la avec `@ConfigurationPropertiesScan` (ou `@EnableConfigurationProperties(DevUsersProperties.class)`) sur la classe principale.

### `src/main/resources/application-dev.yml`

```yaml
eventpro:
  security:
    users:
      - { username: admin,        password: "Admin@123",  role: ADMIN }
      - { username: organisateur, password: "Orga@123",   role: ORGANISATEUR }
      - { username: agent,        password: "Agent@123",  role: AGENT_CONTROLE }
      - { username: client,       password: "Client@123", role: CLIENT }
```

Lancement : `--spring.profiles.active=dev`. Ces mots de passe sont **uniquement** pour le développement : ils ne doivent jamais exister dans un profil de production.

### `RestAuthenticationEntryPoint.java` (401)

```java
package com.eventpro.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
// Boot 4 / Jackson 3 : tools.jackson.databind.ObjectMapper
// Boot 3 / Jackson 2 : com.fasterxml.jackson.databind.ObjectMapper
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException ex) throws IOException {

        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        // Sans ce header, un client Basic ne sait pas qu'il doit envoyer des identifiants
        response.setHeader("WWW-Authenticate", "Basic realm=\"EventPro\"");

        // Adaptez le constructeur à votre DTO ErrorResponse existant
        ErrorResponse body = new ErrorResponse(
            LocalDateTime.now(),
            HttpStatus.UNAUTHORIZED.value(),
            HttpStatus.UNAUTHORIZED.getReasonPhrase(),
            "Authentification requise ou identifiants invalides",   // message générique
            request.getRequestURI());

        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
```

### `RestAccessDeniedHandler.java` (403)

```java
package com.eventpro.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException ex) throws IOException {

        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        ErrorResponse body = new ErrorResponse(
            LocalDateTime.now(),
            HttpStatus.FORBIDDEN.value(),
            HttpStatus.FORBIDDEN.getReasonPhrase(),
            "Vous n'avez pas les droits nécessaires pour cette ressource",
            request.getRequestURI());

        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
```

> `ErrorResponse` = votre DTO existant (`timestamp`, `status`, `error`, `message`, `path`). Ajoutez son `import` selon son package.

### `AuthController.java` — `GET /api/v1/auth/me`

```java
package com.eventpro.controller;

import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    @GetMapping("/me")
    public Map<String, Object> me(Authentication authentication) {
        List<String> authorities = authentication.getAuthorities().stream()
            .map(a -> a.getAuthority())
            .toList();
        return Map.of(
            "username", authentication.getName(),
            "authorities", authorities);
    }
}
```

### `AdminController.java` — `GET /api/v1/admin/dashboard`

```java
package com.eventpro.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        // À remplacer par de vrais compteurs (services/repositories)
        return Map.of(
            "evenements", 0,
            "reservations", 0,
            "paiements", 0);
    }
}
```

### Swagger — schéma `basicAuth` (`OpenApiConfig.java`)

```java
package com.eventpro.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI eventProOpenApi() {
        return new OpenAPI()
            .info(new Info().title("EventPro API").version("1.0"))
            .components(new Components().addSecuritySchemes("basicAuth",
                new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("basic")))
            .addSecurityItem(new SecurityRequirement().addList("basicAuth"));
    }
}
```

Le bouton **Authorize** apparaît dans Swagger UI ; saisissez `client` / `Client@123`, etc.

---

## 3.3. Matrice des autorisations implémentée

| Endpoint | Anonyme | CLIENT | ORGA | AGENT | ADMIN |
|---|---|---|---|---|---|
| `GET /api/v1/events/**` | Public | Oui | Oui | Oui | Oui |
| `POST /api/v1/events` | 401 | 403 | Oui | 403 | Oui |
| `PUT /api/v1/events/{id}/publish` | 401 | 403 | Oui | 403 | Oui |
| `POST /api/v1/reservations` | 401 | Oui | 403 | 403 | 403 |
| `GET /api/v1/reservations/**` | 401 | Oui | 403 | 403 | Oui |
| `POST /api/v1/payments` | 401 | Oui | 403 | 403 | 403 |
| `GET /api/v1/payments/**` | 401 | Oui | 403 | 403 | Oui |
| `POST /api/v1/refunds` | 401 | Oui | 403 | 403 | Oui |
| `POST /api/v1/check-in` | 401 | 403 | 403 | Oui | Oui |
| `GET /api/v1/admin/**` | 401 | 403 | 403 | 403 | Oui |
| `GET /api/v1/auth/me` | 401 | Oui | Oui | Oui | Oui |

---

## 3.4. Test automatisé (MockMvc)

```java
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class SecurityRulesTest {

    @Autowired MockMvc mvc;

    @Test void eventsArePublic() throws Exception {
        mvc.perform(get("/api/v1/events")).andExpect(status().isOk());
    }

    @Test void meWithoutCredentialsIs401() throws Exception {
        mvc.perform(get("/api/v1/auth/me"))
           .andExpect(status().isUnauthorized())
           .andExpect(header().string("WWW-Authenticate", containsString("EventPro")));
    }

    @Test void clientCannotCreateEvent() throws Exception {
        mvc.perform(post("/api/v1/events").with(httpBasic("client", "Client@123"))
               .contentType(MediaType.APPLICATION_JSON).content("{}"))
           .andExpect(status().isForbidden());
    }

    @Test void adminSeesDashboard() throws Exception {
        mvc.perform(get("/api/v1/admin/dashboard").with(httpBasic("admin", "Admin@123")))
           .andExpect(status().isOk());
    }
}
```

Imports utiles : `SecurityMockMvcRequestPostProcessors.httpBasic`, `MockMvcRequestBuilders.*`, `MockMvcResultMatchers.*`.
En Spring Boot 4, la dépendance `spring-boot-starter-webmvc-test` fournit `@AutoConfigureMockMvc`.
