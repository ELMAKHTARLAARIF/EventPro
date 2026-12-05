# EventPro API

Plateforme de billetterie événementielle : événements, catégories de billets, réservations, paiements, remboursements, promotions et contrôle des billets.

**Stack** : Java 17, Spring Boot, Spring Security, Spring Data JPA, PostgreSQL (H2 pour les tests), Gradle.

---

## Sécurité — HTTP Basic Authentication (POC)

L'API est protégée par **HTTP Basic** en mode **stateless**, avec un contrôle d'accès par rôles.

| Élément | Choix |
|---|---|
| Authentification | HTTP Basic, realm `EventPro` |
| Sessions | `STATELESS` (aucun `JSESSIONID`) |
| CSRF | Désactivé (API stateless, aucun cookie d'authentification) |
| Mots de passe | BCrypt (`BCryptPasswordEncoder`) |
| Utilisateurs | `InMemoryUserDetailsManager`, comptes du profil `dev` |
| Erreurs | JSON `ErrorResponse` (`timestamp`, `status`, `error`, `message`, `path`) pour 401 et 403 |
| CORS | `http://localhost:4200` |
| Swagger | Schéma `basicAuth`, bouton **Authorize** |

> HTTP Basic n'est **pas** un chiffrement : utiliser HTTPS en production. Les comptes de test ci-dessous ne servent qu'en développement.

### Comptes de test (profil `dev`)

| Username | Password | Rôle |
|---|---|---|
| `admin` | `Admin@123` | `ADMIN` |
| `organisateur` | `Orga@123` | `ORGANISATEUR` |
| `agent` | `Agent@123` | `AGENT_CONTROLE` |
| `client` | `Client@123` | `CLIENT` |

Ils sont déclarés dans `src/main/resources/application-dev.yml`.

### Matrice des autorisations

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

Toute route non déclarée exige une authentification (`anyRequest().authenticated()`).

### Endpoints complémentaires

| Méthode | Endpoint | Description | Accès |
|---|---|---|---|
| GET | `/api/v1/auth/me` | Utilisateur connecté et ses authorities | Tous les authentifiés |
| GET | `/api/v1/admin/dashboard` | Statistiques simples | ADMIN |

---

## Lancer l'application

```bash
# Base PostgreSQL EventPro_DB disponible sur localhost:5432
./gradlew bootRun --args='--spring.profiles.active=dev'
```

- API : http://localhost:8081
- Swagger UI : http://localhost:8081/swagger-ui.html → bouton **Authorize** → `client` / `Client@123`

## Tester

```bash
# Tests automatisés (JUnit, MockMvc) + couverture Jacoco
./gradlew clean test

# Scénarios cURL (T01 à T13)
# voir docs/security/tests-curl.md

# Collection Postman
# importer postman/EventPro-BasicAuth.postman_collection.json
# variables : baseUrl, username, password
```

Exemples rapides :

```bash
curl -i http://localhost:8081/api/v1/events                         # 200
curl -i http://localhost:8081/api/v1/auth/me                        # 401 + WWW-Authenticate: Basic realm="EventPro"
curl -i -u client:Client@123 http://localhost:8081/api/v1/auth/me   # 200
curl -i -u client:Client@123 -X POST http://localhost:8081/api/v1/events \
  -H "Content-Type: application/json" -d '{}'                       # 403
```

---

## Documentation

| Fichier | Contenu |
|---|---|
| [`docs/security/01-fondamentaux-security.md`](docs/security/01-fondamentaux-security.md) | Fondamentaux de la sécurité Web, attaques, OWASP |
| [`docs/security/02-architecture-spring-security.md`](docs/security/02-architecture-spring-security.md) | Filtres, authentification, rôles, évolution de la config, schéma complet |
| [`docs/security/03-configuration-spring-security.md`](docs/security/03-configuration-spring-security.md) | `SecurityFilterChain`, implémentation EventPro, matrice |
| [`docs/security/04-basic-authentication.md`](docs/security/04-basic-authentication.md) | HTTP Basic, RFC 7617, Base64, `WWW-Authenticate` |
| [`docs/security/05-csrf-cors-sessions.md`](docs/security/05-csrf-cors-sessions.md) | CSRF, CORS, sessions |
| [`docs/security/06-form-login.md`](docs/security/06-form-login.md) | Form Login (documentation) et comparaison avec Basic |
| [`docs/security/07-userdetails-providers-encoders.md`](docs/security/07-userdetails-providers-encoders.md) | `UserDetails`, providers, BCrypt, Argon2, `DelegatingPasswordEncoder` |
| [`docs/security/tests-curl.md`](docs/security/tests-curl.md) | Tests cURL et scénarios T01 → T13 |

Export PDF de la documentation complète, par exemple avec Pandoc :

```bash
pandoc docs/security/0*.md -o docs/security/EventPro-Security.pdf --toc
```

(les schémas Mermaid doivent être rendus au préalable, par exemple avec `mermaid-cli`).

## Structure

```
EventPro/
├── docs/security/                 # documentation (chapitres 1 à 7 + tests cURL)
├── postman/EventPro-BasicAuth.postman_collection.json
├── src/main/java/com/eventpro/
│   ├── config/SecurityConfig.java
│   ├── security/RestAuthenticationEntryPoint.java
│   ├── security/RestAccessDeniedHandler.java
│   └── controller/{AuthController,AdminController}.java
└── README.md
```

## Livraison Git

```bash
git checkout -b feature/security-basic-auth
git add .
git commit -m "feat(security): HTTP Basic authentication with role-based access control"
git push -u origin feature/security-basic-auth
```
