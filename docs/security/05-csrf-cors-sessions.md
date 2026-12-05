# Chapitre 5 — CSRF, CORS et gestion des sessions

---

## 5.1. CSRF (Cross-Site Request Forgery)

### Principe

Le navigateur joint **automatiquement** les cookies d'un site à toute requête vers ce site, même si la requête est déclenchée par une **autre** page. Un attaquant en profite :

```mermaid
sequenceDiagram
    participant V as Victime (connectée à EventPro par cookie)
    participant E as evil.tld
    participant API as EventPro API

    V->>E: visite une page piégée
    E-->>V: formulaire caché POST https://eventpro/api/v1/refunds
    V->>API: POST /api/v1/refunds + cookie JSESSIONID (envoyé automatiquement)
    API-->>V: 200 (le serveur croit à une action légitime)
```

### Rôle de `CsrfFilter`

- Placé avant l'authentification dans la chaîne.
- Pour les méthodes **non sûres** (`POST`, `PUT`, `PATCH`, `DELETE`), il exige un jeton CSRF valide.
- Pour `GET`, `HEAD`, `OPTIONS`, `TRACE` il ne vérifie rien (ces méthodes ne doivent pas modifier l'état).
- Jeton absent ou invalide → **403**.

### Synchronizer Token Pattern

1. Le serveur génère un jeton aléatoire, le stocke côté serveur (session) et l'envoie au client.
2. Le client le renvoie dans un **header** (`X-CSRF-TOKEN`) ou un champ caché du formulaire.
3. Le serveur compare. L'attaquant ne peut pas lire le jeton (Same-Origin Policy) donc ne peut pas le fournir.

Variante SPA/Angular (*double submit cookie*) :

```java
http.csrf(csrf -> csrf
    .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse()));
// Cookie XSRF-TOKEN lu par Angular, renvoyé dans l'en-tête X-XSRF-TOKEN
```

### Désactiver CSRF pour une API REST stateless

On peut désactiver CSRF **si toutes ces conditions sont vraies** :

- l'authentification passe par un **header** (`Authorization: Basic` ou `Bearer`), pas par un cookie ;
- aucun cookie de session ou d'authentification n'est utilisé (`STATELESS`) ;
- les clients ne sont pas des navigateurs qui s'appuient sur des cookies.

Le navigateur n'ajoute jamais `Authorization` tout seul sur une requête cross-site : l'attaquant ne peut donc pas forger une requête authentifiée.

### Quand CSRF doit rester activé

- Application web classique avec **Form Login** et session (`JSESSIONID`).
- Authentification par **cookie** (y compris un JWT stocké dans un cookie).
- Formulaires HTML rendus côté serveur (Thymeleaf inclut le jeton automatiquement).
- Tout cas où le navigateur envoie des identifiants **sans action explicite** du code JavaScript.

> **Piège** : le navigateur mémorise aussi les identifiants Basic saisis dans la popup et les renvoie automatiquement au même site. Si votre API est consommée par des navigateurs via la popup Basic, le risque CSRF réapparaît. Pour EventPro, Angular envoie le header explicitement : la désactivation reste justifiée.

---

## 5.2. CORS (Cross-Origin Resource Sharing)

### Same-Origin Policy

Une **origine** = schéma + hôte + port. `http://localhost:4200` (Angular) et `http://localhost:8081` (Spring Boot) sont **deux origines différentes** (ports différents). Par défaut, le navigateur empêche le JavaScript d'une origine de **lire** les réponses d'une autre.

### Fonctionnement de CORS

CORS est un mécanisme **du navigateur** qui permet au serveur d'autoriser explicitement certaines origines, via des headers de réponse. Ce n'est **pas** une protection côté serveur : cURL et Postman ignorent CORS.

### Requête simple et requête preflight

Une requête avec `Authorization`, ou un `Content-Type: application/json`, ou une méthode `PUT`/`DELETE` n'est pas « simple » : le navigateur envoie d'abord une requête **preflight** `OPTIONS`.

```mermaid
sequenceDiagram
    participant A as Angular (localhost:4200)
    participant API as Spring Boot (localhost:8081)

    A->>API: OPTIONS /api/v1/events<br/>Origin: http://localhost:4200<br/>Access-Control-Request-Method: POST<br/>Access-Control-Request-Headers: authorization,content-type
    API-->>A: 200<br/>Access-Control-Allow-Origin: http://localhost:4200<br/>Access-Control-Allow-Methods: POST<br/>Access-Control-Allow-Headers: Authorization, Content-Type<br/>Access-Control-Max-Age: 3600
    A->>API: POST /api/v1/events + Authorization: Basic ...
    API-->>A: 201 + Access-Control-Allow-Origin: http://localhost:4200
```

Le preflight **ne contient pas** le header `Authorization`. Si Spring Security le bloquait en 401, le navigateur annulerait la vraie requête. C'est pourquoi il faut activer `.cors(...)` : `CorsFilter` répond au preflight **avant** les filtres d'authentification.

### Headers CORS

| Header | Sens | Direction |
|---|---|---|
| `Origin` | Origine de la page appelante | Requête |
| `Access-Control-Request-Method` | Méthode que la vraie requête utilisera | Preflight |
| `Access-Control-Request-Headers` | Headers que la vraie requête enverra | Preflight |
| `Access-Control-Allow-Origin` | Origine autorisée | Réponse |
| `Access-Control-Allow-Methods` | Méthodes autorisées | Réponse |
| `Access-Control-Allow-Headers` | Headers autorisés | Réponse |
| `Access-Control-Allow-Credentials` | Autorise cookies / identifiants du navigateur | Réponse |
| `Access-Control-Max-Age` | Durée de mise en cache du preflight (s) | Réponse |

> `Access-Control-Allow-Origin: *` est **interdit** avec `Allow-Credentials: true`. En production, listez des origines exactes.

### `CorsConfigurationSource` (Spring)

```java
@Bean
CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration config = new CorsConfiguration();
    config.setAllowedOrigins(List.of("http://localhost:4200"));
    config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
    config.setMaxAge(3600L);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);
    return source;
}

// Dans la SecurityFilterChain
http.cors(Customizer.withDefaults());   // utilise le bean ci-dessus
```

### Exemple Angular → Spring Boot

```typescript
// auth.interceptor.ts
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const creds = sessionStorage.getItem('basic');   // base64(user:pass) saisi au login
  return next(creds ? req.clone({ setHeaders: { Authorization: `Basic ${creds}` } }) : req);
};

// event.service.ts
this.http.get<Event[]>('http://localhost:8081/api/v1/events');
this.http.post('http://localhost:8081/api/v1/events', body);
```

Pas besoin de `withCredentials: true` : on envoie un header, pas un cookie.

---

## 5.3. Gestion des sessions

### `HttpSession` et `JSESSIONID`

1. Après une connexion réussie en mode stateful, Tomcat crée une `HttpSession` et envoie :
   `Set-Cookie: JSESSIONID=ABC123; Path=/; HttpOnly`
2. Le navigateur renvoie ce cookie à chaque requête.
3. Le serveur retrouve la session (et le `SecurityContext` qu'elle contient).

### Attributs du cookie

| Attribut | Effet | Protège contre |
|---|---|---|
| `HttpOnly` | Inaccessible à JavaScript (`document.cookie`). | Vol par XSS |
| `Secure` | Envoyé uniquement en HTTPS. | Interception réseau |
| `SameSite=Lax/Strict` | Non envoyé sur la plupart des requêtes cross-site. | CSRF |

```yaml
server:
  servlet:
    session:
      cookie:
        http-only: true
        secure: true
        same-site: lax
      timeout: 30m
```

### Session Fixation et protection

Spring Security **change l'identifiant de session à la connexion** par défaut :

```java
http.sessionManagement(s -> s.sessionFixation(f -> f.changeSessionId())); // défaut
```

Autres stratégies : `newSession()`, `migrateSession()`, `none()` (à éviter).

### Remember-Me

Cookie `remember-me` permettant de se reconnecter après expiration de la session. Deux modes : hash simple (déconseillé) ou jeton persistant en base. À utiliser avec précaution (HTTPS obligatoire, durée limitée).

### Logout et invalidation

`LogoutFilter` intercepte `POST /logout` (CSRF actif) : il invalide la session, vide le `SecurityContext` et supprime les cookies configurés.

```java
http.logout(l -> l
    .logoutUrl("/logout")
    .invalidateHttpSession(true)
    .deleteCookies("JSESSIONID"));
```

Contrôles utiles : `maximumSessions(1)` (une connexion par compte), `invalidSessionUrl`, expiration.

### STATEFUL vs STATELESS

| Critère | STATEFUL | STATELESS |
|---|---|---|
| Mémoire serveur | Une session par utilisateur | Aucune |
| Identification | Cookie `JSESSIONID` | Header `Authorization` à chaque requête |
| Montée en charge | Sessions partagées (Redis/Spring Session) ou *sticky sessions* | Triviale |
| CSRF | Protection à garder | Peut être désactivée |
| Logout | Invalidation côté serveur | Inexistant (jeton expire / client oublie) |
| Cas typique | Application web avec Form Login | API REST, mobile, SPA |
| Config Spring | `IF_REQUIRED` (défaut) | `SessionCreationPolicy.STATELESS` |

EventPro utilise **STATELESS**.

---

## Sources

- Spring Security — *CSRF* : https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html
- Spring Security — *CORS* : https://docs.spring.io/spring-security/reference/servlet/integrations/cors.html
- Spring Security — *Session Management* : https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html
- MDN — *CORS* : https://developer.mozilla.org/docs/Web/HTTP/CORS
- OWASP — *CSRF Prevention Cheat Sheet*
