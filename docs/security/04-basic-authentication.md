# Chapitre 4 — HTTP Basic Authentication

---

## 4.1. Définition et RFC 7617

**HTTP Basic Authentication** est le schéma d'authentification le plus simple de HTTP. Il est défini par la **RFC 7617** (*The 'Basic' HTTP Authentication Scheme*, 2015), qui s'appuie sur le cadre général de la **RFC 7235** (*HTTP Authentication*, remplacée par la RFC 9110).

Principe : le client envoie ses identifiants **dans chaque requête**, dans le header `Authorization`.

---

## 4.2. Le header `Authorization`

Format :

```
Authorization: Basic <base64(username:password)>
```

Construction :

1. Concaténer `username` + `:` + `password` → `client:Client@123`
2. Encoder en Base64 → `Y2xpZW50OkNsaWVudEAxMjM=`
3. Préfixer par `Basic ` :

```
Authorization: Basic Y2xpZW50OkNsaWVudEAxMjM=
```

> Conséquence du format : le `username` ne peut **pas** contenir `:`. Le mot de passe, lui, le peut.

### Base64 n'est pas un chiffrement

Base64 est un **encodage** réversible, sans clé ni secret. Il sert à représenter des octets avec des caractères ASCII.

```bash
# Encoder
echo -n 'client:Client@123' | base64
# Y2xpZW50OkNsaWVudEAxMjM=

# Décoder : aucun secret nécessaire
echo 'Y2xpZW50OkNsaWVudEAxMjM=' | base64 -d
# client:Client@123
```

Autres exemples : `admin:Admin@123` → `YWRtaW46QWRtaW5AMTIz`.

**Démonstration** : n'importe qui qui voit la requête (Wi-Fi public, proxy, journal d'accès mal configuré) récupère le mot de passe en une commande. D'où l'obligation d'utiliser **HTTPS**.

En Java :

```java
String header = "Basic " + Base64.getEncoder()
    .encodeToString("client:Client@123".getBytes(StandardCharsets.UTF_8));

String decoded = new String(Base64.getDecoder().decode("Y2xpZW50OkNsaWVudEAxMjM="),
    StandardCharsets.UTF_8);
```

---

## 4.3. Le challenge `WWW-Authenticate`

Quand la requête n'a pas d'identifiants valides, le serveur répond :

```
HTTP/1.1 401
WWW-Authenticate: Basic realm="EventPro"
Content-Type: application/json
```

- `Basic` : schéma attendu.
- `realm="EventPro"` : nom de la zone protégée (affiché dans la popup du navigateur).
- Option `charset="UTF-8"` : indique l'encodage des identifiants (RFC 7617).

Le client doit alors réessayer avec un header `Authorization`.

---

## 4.4. Rôle de `BasicAuthenticationFilter`

```mermaid
flowchart TD
    A[Requête] --> B{Header Authorization<br/>commence par Basic ?}
    B -- Non --> Z[Passe au filtre suivant]
    B -- Oui --> C[Décode Base64 → username:password]
    C --> D[Crée UsernamePasswordAuthenticationToken non authentifié]
    D --> E[AuthenticationManager.authenticate]
    E -- Succès --> F[SecurityContextHolder.setContext]
    F --> Z
    E -- Échec --> G[AuthenticationEntryPoint → 401 + WWW-Authenticate]
```

Points clés :

- Il ne s'active que si le header est présent. Sans header, la requête continue **anonyme** ; c'est `AuthorizationFilter` qui refuse si la route est protégée.
- En `STATELESS`, le `SecurityContext` n'est pas sauvegardé en session : tout est refait à la requête suivante.
- En cas d'échec, `BasicAuthenticationEntryPoint` (ou votre `RestAuthenticationEntryPoint`) renvoie le 401.

---

## 4.5. Vérification des identifiants (schéma)

```mermaid
sequenceDiagram
    participant C as Client (Postman/cURL/Angular)
    participant S as EventPro API
    participant DB as UserDetailsService (mémoire ou BD)

    C->>S: GET /api/v1/auth/me<br/>Authorization: Basic Y2xpZW50OkNsaWVudEAxMjM=
    S->>S: décode → client / Client@123
    S->>DB: loadUserByUsername("client")
    DB-->>S: hash BCrypt + ROLE_CLIENT
    S->>S: BCrypt.matches("Client@123", hash)
    alt identifiants valides
        S-->>C: 200 OK {"username":"client","authorities":["ROLE_CLIENT"]}
    else invalides
        S-->>C: 401 + WWW-Authenticate: Basic realm="EventPro"
    end
```

---

## 4.6. Avantages, limites, HTTPS

| Avantages | Limites |
|---|---|
| Très simple, standard, supporté partout (navigateurs, Postman, cURL). | Identifiants **renvoyés à chaque requête** (surface d'exposition accrue). |
| Aucun état serveur (stateless), facile à faire monter en charge. | Base64 ≠ chiffrement : **HTTPS obligatoire**. |
| Pas de cookie → pas de CSRF (si aucun cookie d'auth). | Pas de déconnexion réelle (le navigateur garde les identifiants). |
| Idéal pour POC, outils internes, appels service à service. | Vérification BCrypt à **chaque** requête (coût CPU). |
| | Pas de MFA, pas de délégation, pas d'expiration (contrairement à JWT/OAuth2). |

### Importance de HTTPS

Sans TLS, le header est lisible par n'importe quel intermédiaire. En production :

```yaml
server:
  ssl:
    enabled: true
    key-store: classpath:keystore.p12
    key-store-password: ${KEYSTORE_PASSWORD}
```

ou terminaison TLS sur un reverse proxy (Nginx, Traefik), avec redirection HTTP → HTTPS et HSTS.

### Évolution possible

Basic convient pour cette phase. Pour une application réelle avec un frontend Angular, on migre généralement vers **JWT** ou **OAuth2 / OIDC** (`spring-boot-starter-oauth2-resource-server`), en conservant le même modèle stateless.

---

## Sources

- RFC 7617 : https://www.rfc-editor.org/rfc/rfc7617
- RFC 9110, section 11 (HTTP Authentication) : https://www.rfc-editor.org/rfc/rfc9110
- Spring Security Reference — *Basic Authentication* : https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/basic.html
- MDN — *HTTP authentication* : https://developer.mozilla.org/docs/Web/HTTP/Authentication
