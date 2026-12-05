# Chapitre 6 — Form Login (documentation uniquement) et comparaison avec Basic

> **Important** : Form Login est étudié sur le plan documentaire. **Aucune implémentation** n'est demandée dans EventPro, qui reste en HTTP Basic stateless.

---

## 6.1. Principe

Form Login authentifie l'utilisateur via un **formulaire HTML** (`username` + `password`) envoyé en `POST /login`. En cas de succès, le serveur crée une **session** et renvoie un cookie `JSESSIONID`. Les requêtes suivantes sont authentifiées par ce cookie.

Activation (à titre d'exemple, non utilisé dans EventPro) :

```java
http.formLogin(Customizer.withDefaults());
```

### Page de connexion générée automatiquement

Sans `loginPage(...)`, Spring génère une page `GET /login` ("Please sign in") grâce à **`DefaultLoginPageGeneratingFilter`**. Elle contient les champs `username`, `password` et un champ caché `_csrf`. Elle est utile pour les tests, pas pour la production.

> Si vous voyez cette page dans EventPro alors que `httpBasic` est configuré, c'est que votre `SecurityFilterChain` n'est pas appliquée (configuration par défaut de Spring Boot active).

---

## 6.2. Composants impliqués

| Composant | Rôle |
|---|---|
| `DefaultLoginPageGeneratingFilter` | Génère la page `/login` (et `/logout` page). |
| `UsernamePasswordAuthenticationFilter` | Intercepte `POST /login`, lit les paramètres `username`/`password`. |
| `AuthenticationManager` / `ProviderManager` | Orchestre la vérification. |
| `DaoAuthenticationProvider` | Charge l'utilisateur (`UserDetailsService`) et compare le mot de passe (`PasswordEncoder`). |
| `HttpSessionSecurityContextRepository` | Sauvegarde le `SecurityContext` dans la `HttpSession`. |
| `SessionAuthenticationStrategy` | Protège contre la Session Fixation (change l'ID de session). |
| `AuthenticationSuccessHandler` / `AuthenticationFailureHandler` | Décident de la redirection après succès ou échec. |
| `LogoutFilter` | Gère `POST /logout`. |

---

## 6.3. Cycle d'authentification (schéma)

```mermaid
sequenceDiagram
    participant B as Navigateur
    participant F as UsernamePasswordAuthenticationFilter
    participant AM as AuthenticationManager (ProviderManager)
    participant DP as DaoAuthenticationProvider
    participant US as UserDetailsService
    participant SR as HttpSessionSecurityContextRepository
    participant S as HttpSession

    B->>F: POST /login (username, password, _csrf)
    F->>AM: authenticate(UsernamePasswordAuthenticationToken)
    AM->>DP: authenticate(token)
    DP->>US: loadUserByUsername
    US-->>DP: UserDetails
    DP->>DP: PasswordEncoder.matches
    alt Succès
        DP-->>F: Authentication authentifiée
        F->>F: SessionAuthenticationStrategy (change l'ID de session)
        F->>SR: saveContext(SecurityContext)
        SR->>S: stocke SPRING_SECURITY_CONTEXT
        F-->>B: 302 → defaultSuccessUrl + Set-Cookie: JSESSIONID
    else Échec
        DP-->>F: BadCredentialsException
        F-->>B: 302 → /login?error
    end
    B->>S: requêtes suivantes avec le cookie JSESSIONID
    S-->>B: SecurityContext restauré, utilisateur reconnu
```

> Depuis Spring Security 6, `SecurityContextHolderFilter` charge le contexte depuis la session et le sauvegarde doit être **explicite** (`requireExplicitSave`), ce que Form Login fait pour vous.

### Erreurs de connexion

- Identifiants invalides → redirection vers `/login?error` (la page affiche « Invalid credentials » / « Bad credentials »).
- Compte désactivé, verrouillé ou expiré → exceptions spécifiques (`DisabledException`, `LockedException`...).
- Jeton CSRF manquant → **403** avant même la vérification des identifiants.

---

## 6.4. Redirections et personnalisation

```java
http.formLogin(form -> form
    .loginPage("/connexion")                 // page personnalisée (vous la fournissez)
    .loginProcessingUrl("/connexion")        // URL qui reçoit le POST
    .defaultSuccessUrl("/dashboard", true)   // redirection après succès
    .failureUrl("/connexion?erreur")         // redirection après échec
    .permitAll());
```

| Méthode | Effet |
|---|---|
| `defaultSuccessUrl(url, alwaysUse)` | URL après succès. Si `alwaysUse=false`, on retourne d'abord à la page initialement demandée. |
| `failureUrl(url)` | URL après échec. |
| `successHandler(handler)` | Logique personnalisée après succès (ex. réponse JSON). Remplace `defaultSuccessUrl`. |
| `failureHandler(handler)` | Logique personnalisée après échec (ex. 401 JSON). |
| `loginPage(url)` | Page de connexion maison. Il faut `permitAll()` sur cette URL. |

### Form Login et CSRF

Le `POST /login` est protégé par CSRF : le formulaire doit contenir le champ `_csrf`. Comme Form Login repose sur un **cookie de session**, la protection CSRF doit **rester activée**.

### `LogoutFilter`

```java
http.logout(l -> l.logoutUrl("/logout").logoutSuccessUrl("/connexion?logout"));
```

`POST /logout` : invalide la session, efface le `SecurityContext` et les cookies configurés, puis redirige.

---

## 6.5. Comparaison Basic Auth vs Form Login

| Critère | HTTP Basic | Form Login |
|---|---|---|
| **Transmission des identifiants** | Header `Authorization: Basic base64(user:pass)` à **chaque requête** | `POST /login` (corps du formulaire) **une seule fois** |
| **Gestion de l'authentification** | `BasicAuthenticationFilter` à chaque requête | `UsernamePasswordAuthenticationFilter` à la connexion, puis session |
| **Sessions** | Aucune (stateless) | `HttpSession` côté serveur |
| **Stockage du SecurityContext** | Uniquement le temps de la requête (`ThreadLocal`) | `HttpSessionSecurityContextRepository` (dans la session) |
| **Cookies** | Aucun | `JSESSIONID` (+ éventuel `remember-me`) |
| **Protection CSRF** | Non nécessaire (pas de cookie d'auth) | **Obligatoire** |
| **Page de connexion** | Popup du navigateur ou aucune | Page HTML (générée ou personnalisée) |
| **Déconnexion** | Pas de vraie déconnexion | `LogoutFilter`, invalidation de session |
| **Cas d'utilisation** | API REST, POC, outils internes, service à service | Applications web classiques avec navigateur |
| **Avantages** | Simple, stateless, standard, facile à tester (cURL) | Bonne expérience utilisateur, identifiants envoyés une fois, logout, remember-me |
| **Limites** | Identifiants envoyés partout, HTTPS obligatoire, BCrypt à chaque appel, pas de logout | Stateful (mémoire, scalabilité), CSRF à gérer, moins adapté aux API et clients mobiles |

### Quand choisir quoi pour EventPro

- **API REST consommée par Angular/mobile/Postman** → Basic (POC) puis JWT/OAuth2.
- **Back-office web rendu côté serveur** → Form Login.

---

## 6.6. Schémas obligatoires — récapitulatif

| Schéma | Où le trouver |
|---|---|
| Processus de vérification des identifiants | `02-architecture-spring-security.md` §2.2 et `04-basic-authentication.md` §4.5 |
| Fonctionnement de HTTP Basic et header `Authorization` | `04-basic-authentication.md` §4.2 et §4.4 |
| Cycle d'authentification Form Login | §6.3 de ce document |

---

## Sources

- Spring Security — *Form Login* : https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/form.html
- Spring Security — *Logout* : https://docs.spring.io/spring-security/reference/servlet/authentication/logout.html
- Spring Security — *Persisting Authentication* : https://docs.spring.io/spring-security/reference/servlet/authentication/persistence.html
