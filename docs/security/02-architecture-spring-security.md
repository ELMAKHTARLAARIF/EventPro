# Chapitre 2 — Architecture interne de Spring Security

> Spring Security est entièrement construit sur des **filtres Servlet**. Il intervient donc **avant** que la requête n'atteigne le `DispatcherServlet` et vos contrôleurs.

---

## 2.1. Architecture des filtres

| Composant | Rôle |
|---|---|
| **DelegatingFilterProxy** | Filtre Servlet standard enregistré dans le conteneur. Il délègue au bean Spring `springSecurityFilterChain`. Avec Spring Boot, c'est `DelegatingFilterProxyRegistrationBean` qui l'installe. |
| **FilterChainProxy** | Bean Spring qui est le **point d'entrée** de Spring Security. Il choisit la `SecurityFilterChain` à appliquer selon la requête, applique le pare-feu (`HttpFirewall`). |
| **SecurityFilterChain** | Liste ordonnée de filtres de sécurité associée à un `RequestMatcher`. Vous la déclarez avec un bean `SecurityFilterChain`. On peut en avoir plusieurs (ex. `/api/**` et le reste). |
| **BasicAuthenticationFilter** | Lit `Authorization: Basic ...`, construit un `UsernamePasswordAuthenticationToken` et appelle l'`AuthenticationManager`. |
| **UsernamePasswordAuthenticationFilter** | Intercepte `POST /login` (Form Login) et lit `username`/`password` du formulaire. **Inactif** si `formLogin()` n'est pas configuré. |
| **ExceptionTranslationFilter** | Capte `AuthenticationException` → déclenche l'`AuthenticationEntryPoint` (**401**) et `AccessDeniedException` → `AccessDeniedHandler` (**403**). |
| **AuthorizationFilter** | Dernier filtre : vérifie que l'`Authentication` du `SecurityContext` satisfait la règle (`hasRole`, `authenticated`...). Remplace `FilterSecurityInterceptor` depuis Spring Security 5.5/6. |

### Position dans la chaîne

```mermaid
flowchart LR
    C[Client] --> T[Tomcat / conteneur Servlet]
    T --> D[DelegatingFilterProxy]
    D --> F[FilterChainProxy]
    F --> S[SecurityFilterChain choisie]
    S --> DS[DispatcherServlet]
    DS --> CT[Controller]
```

### Ordre typique des filtres (EventPro, HTTP Basic + stateless)

1. `DisableEncodeUrlFilter`
2. `WebAsyncManagerIntegrationFilter`
3. `SecurityContextHolderFilter`
4. `HeaderWriterFilter`
5. `CorsFilter`
6. `CsrfFilter` *(absent si CSRF désactivé)*
7. `LogoutFilter`
8. `BasicAuthenticationFilter`
9. `RequestCacheAwareFilter`
10. `SecurityContextHolderAwareRequestFilter`
11. `AnonymousAuthenticationFilter`
12. `SessionManagementFilter`
13. `ExceptionTranslationFilter`
14. `AuthorizationFilter`

> Pour voir la liste réelle : `logging.level.org.springframework.security=DEBUG` ou `@EnableWebSecurity(debug = true)` (développement uniquement).

---

## 2.2. Architecture de l'authentification

| Composant | Responsabilité |
|---|---|
| **Authentication** | Objet représentant l'identité. Avant vérification : `principal` + `credentials`, `authenticated=false`. Après : `principal` = `UserDetails`, `authorities` remplies, `authenticated=true`. |
| **AuthenticationManager** | Interface avec une seule méthode `authenticate(Authentication)`. |
| **ProviderManager** | Implémentation standard : parcourt une liste d'`AuthenticationProvider` jusqu'à ce que l'un accepte le type de jeton et réussisse. |
| **AuthenticationProvider** | Sait vérifier **un type** d'`Authentication` (`supports(...)`). |
| **DaoAuthenticationProvider** | Provider qui utilise un `UserDetailsService` + un `PasswordEncoder`. |
| **UserDetailsService** | Charge un utilisateur par son nom : `loadUserByUsername(String)`. |
| **UserDetails** | Représentation de l'utilisateur : username, hash du mot de passe, authorities, état du compte (`enabled`, `locked`...). |
| **PasswordEncoder** | Encode les mots de passe et compare `matches(brut, hash)`. |
| **SecurityContextHolder** | Stocke le `SecurityContext` (donc l'`Authentication`) du thread courant (`ThreadLocal`). |

### Interactions pendant une authentification HTTP Basic

```mermaid
sequenceDiagram
    participant C as Client
    participant BF as BasicAuthenticationFilter
    participant PM as ProviderManager
    participant DP as DaoAuthenticationProvider
    participant US as UserDetailsService
    participant PE as PasswordEncoder
    participant SCH as SecurityContextHolder

    C->>BF: GET /api/v1/auth/me + Authorization: Basic ...
    BF->>BF: décode Base64 → username, password
    BF->>PM: authenticate(UsernamePasswordAuthenticationToken non authentifié)
    PM->>DP: authenticate(token)
    DP->>US: loadUserByUsername("client")
    US-->>DP: UserDetails (hash BCrypt, ROLE_CLIENT)
    DP->>PE: matches("Client@123", hash)
    PE-->>DP: true
    DP-->>PM: Authentication authentifiée
    PM-->>BF: Authentication authentifiée
    BF->>SCH: setContext(authentication)
    BF-->>C: la requête continue dans la chaîne
```

En cas d'échec : `BadCredentialsException` → `AuthenticationEntryPoint` → **401** + `WWW-Authenticate`.

> Pour éviter de révéler si un utilisateur existe, Spring renvoie la même `BadCredentialsException` pour « utilisateur inconnu » et « mauvais mot de passe » (`hideUserNotFoundExceptions=true`).

---

## 2.3. Gestion des rôles et authorities

### Définitions

- **GrantedAuthority** : interface à une méthode `getAuthority()` qui renvoie une `String`. C'est la **seule** notion native de Spring Security pour les droits.
- **Rôle** : convention d'usage — une `GrantedAuthority` dont le nom commence par `ROLE_`.
- **Authority** (au sens strict) : droit fin, sans préfixe (`ticket:validate`).

### Le préfixe `ROLE_`

```java
User.withUsername("admin").roles("ADMIN")            // authority stockée : ROLE_ADMIN
User.withUsername("admin").authorities("ROLE_ADMIN") // équivalent
```

- `.roles("X")` **ajoute** `ROLE_` automatiquement ; il lève une erreur si vous écrivez déjà `ROLE_X`.
- `hasRole("X")` **ajoute** `ROLE_` à la comparaison.

### `hasRole()` vs `hasAuthority()`

| | `hasRole("ADMIN")` | `hasAuthority("ROLE_ADMIN")` |
|---|---|---|
| Préfixe | ajouté automatiquement | à écrire soi-même |
| Compare avec | `ROLE_ADMIN` | `ROLE_ADMIN` |
| Usage | profils (grands groupes) | droits fins (`ticket:validate`) |

`hasRole("ADMIN")` ≡ `hasAuthority("ROLE_ADMIN")`.

### Mapping des rôles EventPro

| Compte | Rôle déclaré (`.roles`) | Authority réelle | Accès principal |
|---|---|---|---|
| admin | `ADMIN` | `ROLE_ADMIN` | Administration, supervision |
| organisateur | `ORGANISATEUR` | `ROLE_ORGANISATEUR` | Gestion des événements |
| agent | `AGENT_CONTROLE` | `ROLE_AGENT_CONTROLE` | Check-in des billets |
| client | `CLIENT` | `ROLE_CLIENT` | Réservations, paiements |

---

## 2.4. Évolution de la configuration Spring Security

### Ancienne approche : `WebSecurityConfigurerAdapter`

```java
// Spring Security 5.x — OBSOLÈTE
@Configuration
@EnableWebSecurity
public class SecurityConfig extends WebSecurityConfigurerAdapter {

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http.csrf().disable()
            .authorizeRequests()
                .antMatchers("/api/v1/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            .and()
            .httpBasic();
    }

    @Override
    protected void configure(AuthenticationManagerBuilder auth) throws Exception {
        auth.inMemoryAuthentication()
            .withUser("admin").password("{noop}x").roles("ADMIN");
    }
}
```

### Dépréciation et suppression

| Version | Événement |
|---|---|
| **5.7** (2022) | `WebSecurityConfigurerAdapter` **déprécié**. |
| **6.0** (2022) | Classe **supprimée**. `antMatchers`, `authorizeRequests` et `mvcMatchers` aussi remplacés/supprimés. |
| **7.0** | Suppression de `and()`; le DSL Lambda est obligatoire. |

**Raisons** : l'héritage rendait la configuration difficile à tester et à composer, imposait une classe unique, et allait à l'encontre du modèle Spring (beans déclaratifs). La nouvelle approche est basée sur des **composants** (`@Bean`).

### Approche moderne : bean `SecurityFilterChain`

```java
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .httpBasic(Customizer.withDefaults())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated());
        return http.build();
    }

    @Bean
    UserDetailsService users(PasswordEncoder encoder) {
        return new InMemoryUserDetailsManager(
            User.withUsername("admin").password(encoder.encode("Admin@123")).roles("ADMIN").build());
    }
}
```

### Comparaison

| Critère | Ancienne (≤ 5.6) | Moderne (≥ 5.7 / 6+) |
|---|---|---|
| Déclaration | Héritage de classe | Beans `@Bean` |
| Chaînage | `.and()` | Lambdas `x -> x...` |
| Matchers | `antMatchers`, `mvcMatchers` | `requestMatchers` |
| Autorisation | `authorizeRequests()` (`FilterSecurityInterceptor`) | `authorizeHttpRequests()` (`AuthorizationFilter`) |
| Utilisateurs | `configure(AuthenticationManagerBuilder)` | Bean `UserDetailsService` |
| Plusieurs chaînes | Plusieurs classes imbriquées | Plusieurs beans avec `@Order` |
| Testabilité | Difficile | Simple |
| Statut | Supprimé en 6.0 | Standard |

---

## 2.5. Schéma obligatoire — traitement complet d'une requête sécurisée

```mermaid
flowchart TD
    A[Client : GET /api/v1/reservations<br/>Authorization: Basic ...] --> B[DelegatingFilterProxy]
    B --> C[FilterChainProxy<br/>choix de la SecurityFilterChain]
    C --> D[SecurityContextHolderFilter<br/>charge un contexte vide en STATELESS]
    D --> E[CorsFilter]
    E --> F[BasicAuthenticationFilter]
    F --> G{En-tête Basic présent ?}
    G -- Non --> K[AnonymousAuthenticationFilter<br/>Authentication anonyme]
    G -- Oui --> H[AuthenticationManager / ProviderManager]
    H --> I[DaoAuthenticationProvider]
    I --> J[UserDetailsService + PasswordEncoder]
    J -- Échec --> X1[AuthenticationEntryPoint<br/>401 + WWW-Authenticate]
    J -- OK --> L[SecurityContextHolder.setContext]
    L --> K
    K --> M[ExceptionTranslationFilter]
    M --> N[AuthorizationFilter<br/>hasRole / authenticated / permitAll]
    N -- Anonyme sur route protégée --> X1
    N -- Rôle insuffisant --> X2[AccessDeniedHandler<br/>403]
    N -- Autorisé --> O[DispatcherServlet]
    O --> P[Controller]
    P --> Q[Réponse 200/201]
    Q --> R[Nettoyage du SecurityContext]
```

---

## Sources

- Spring Security Reference — *Architecture* : https://docs.spring.io/spring-security/reference/servlet/architecture.html
- Spring Security Reference — *Authentication* : https://docs.spring.io/spring-security/reference/servlet/authentication/architecture.html
- Spring Blog — *Spring Security without the WebSecurityConfigurerAdapter* (2022).
