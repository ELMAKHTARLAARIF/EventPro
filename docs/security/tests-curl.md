# Tests cURL — EventPro Basic Authentication

Base URL (adaptez le port si besoin) :

```bash
BASE=http://localhost:8081
```

Application lancée avec le profil `dev` : `--spring.profiles.active=dev`.

Comptes de test :

| Username | Password | Rôle |
|---|---|---|
| `admin` | `Admin@123` | ADMIN |
| `organisateur` | `Orga@123` | ORGANISATEUR |
| `agent` | `Agent@123` | AGENT_CONTROLE |
| `client` | `Client@123` | CLIENT |

> `-i` affiche les headers de réponse. `-o /dev/null -w "%{http_code}\n" -s` n'affiche que le code HTTP.

---

## 1. Sans authentification

```bash
# Catalogue public → 200
curl -i $BASE/api/v1/events

# Route protégée sans identifiants → 401 + header WWW-Authenticate
curl -i $BASE/api/v1/auth/me
```

Réponse attendue pour la 2e commande :

```
HTTP/1.1 401
WWW-Authenticate: Basic realm="EventPro"
Content-Type: application/json

{"timestamp":"...","status":401,"error":"Unauthorized","message":"Authentification requise ou identifiants invalides","path":"/api/v1/auth/me"}
```

## 2. Identifiants valides

```bash
curl -i -u client:Client@123 $BASE/api/v1/auth/me
# → 200 {"username":"client","authorities":["ROLE_CLIENT"]}
```

## 3. Mauvais mot de passe / utilisateur inconnu

```bash
# Mauvais mot de passe → 401
curl -i -u client:wrong $BASE/api/v1/auth/me

# Utilisateur inconnu → 401 (même message : on ne révèle pas si le compte existe)
curl -i -u inconnu:Whatever@1 $BASE/api/v1/auth/me
```

## 4. Rôle insuffisant

```bash
# CLIENT crée un événement → 403
curl -i -u client:Client@123 -X POST $BASE/api/v1/events \
  -H "Content-Type: application/json" -d '{"titre":"Concert"}'

# ORGANISATEUR sur le dashboard admin → 403
curl -i -u organisateur:Orga@123 $BASE/api/v1/admin/dashboard
```

## 5. Vérifier le header `WWW-Authenticate`

```bash
curl -s -i $BASE/api/v1/auth/me | grep -i "www-authenticate"
# WWW-Authenticate: Basic realm="EventPro"
```

## 6. Vérifier l'absence de session (STATELESS)

```bash
curl -s -i -u client:Client@123 $BASE/api/v1/auth/me | grep -i "set-cookie" || echo "Aucun Set-Cookie : OK"
```

## 7. Vérifier CORS (preflight)

```bash
curl -i -X OPTIONS $BASE/api/v1/events \
  -H "Origin: http://localhost:4200" \
  -H "Access-Control-Request-Method: POST" \
  -H "Access-Control-Request-Headers: authorization,content-type"
# → 200 + Access-Control-Allow-Origin: http://localhost:4200

# Origine non autorisée → 403 "Invalid CORS request"
curl -i -X OPTIONS $BASE/api/v1/events \
  -H "Origin: http://evil.tld" -H "Access-Control-Request-Method: POST"
```

## 8. Démonstration Base64 (pas un chiffrement)

```bash
echo -n 'client:Client@123' | base64          # Y2xpZW50OkNsaWVudEAxMjM=
echo 'Y2xpZW50OkNsaWVudEAxMjM=' | base64 -d   # client:Client@123

# Équivalent à -u
curl -i -H "Authorization: Basic Y2xpZW50OkNsaWVudEAxMjM=" $BASE/api/v1/auth/me
```

---

## 9. Scénarios fonctionnels T01 → T13

| ID | Scénario | Compte | Attendu | Commande |
|---|---|---|---|---|
| T01 | Consulter les événements | Anonyme | 200 | `curl -i $BASE/api/v1/events` |
| T02 | `/auth/me` sans identifiants | Anonyme | 401 | `curl -i $BASE/api/v1/auth/me` |
| T03 | Mauvais mot de passe | CLIENT | 401 | `curl -i -u client:wrong $BASE/api/v1/auth/me` |
| T04 | Utilisateur inconnu | Inconnu | 401 | `curl -i -u ghost:Pass@123 $BASE/api/v1/auth/me` |
| T05 | Consulter son identité | CLIENT | 200 | `curl -i -u client:Client@123 $BASE/api/v1/auth/me` |
| T06 | Créer un événement | ORGANISATEUR | 201 | `curl -i -u organisateur:Orga@123 -X POST $BASE/api/v1/events -H "Content-Type: application/json" -d '<json valide>'` |
| T07 | Créer un événement | CLIENT | 403 | `curl -i -u client:Client@123 -X POST $BASE/api/v1/events -H "Content-Type: application/json" -d '{}'` |
| T08 | Créer une réservation | CLIENT | 201 | `curl -i -u client:Client@123 -X POST $BASE/api/v1/reservations -H "Content-Type: application/json" -d '<json valide>'` |
| T09 | Créer une réservation | ORGANISATEUR | 403 | `curl -i -u organisateur:Orga@123 -X POST $BASE/api/v1/reservations -H "Content-Type: application/json" -d '{}'` |
| T10 | Effectuer un check-in | AGENT_CONTROLE | 200 | `curl -i -u agent:Agent@123 -X POST $BASE/api/v1/check-in -H "Content-Type: application/json" -d '<json valide>'` |
| T11 | Effectuer un check-in | CLIENT | 403 | `curl -i -u client:Client@123 -X POST $BASE/api/v1/check-in -H "Content-Type: application/json" -d '{}'` |
| T12 | Consulter le dashboard | ADMIN | 200 | `curl -i -u admin:Admin@123 $BASE/api/v1/admin/dashboard` |
| T13 | Consulter le dashboard | ORGANISATEUR | 403 | `curl -i -u organisateur:Orga@123 $BASE/api/v1/admin/dashboard` |

> **Lecture des résultats** : seuls **401** et **403** sont des décisions de sécurité. Pour T06, T08 et T10, un `400` (corps invalide) ou `404` (ressource inexistante) prouve que la sécurité a laissé passer la requête ; utilisez un JSON valide pour obtenir le `201`/`200` attendu.

## 10. Script de vérification rapide

```bash
#!/usr/bin/env bash
BASE=${BASE:-http://localhost:8081}
check() { # description  attendu  commande...
  desc=$1; exp=$2; shift 2
  got=$("$@" -s -o /dev/null -w "%{http_code}")
  [ "$got" = "$exp" ] && echo "OK   $desc ($got)" || echo "FAIL $desc (attendu $exp, reçu $got)"
}

check "T01 events public"        200 curl $BASE/api/v1/events
check "T02 me anonyme"           401 curl $BASE/api/v1/auth/me
check "T03 mauvais mot de passe" 401 curl -u client:wrong $BASE/api/v1/auth/me
check "T04 utilisateur inconnu"  401 curl -u ghost:Pass@123 $BASE/api/v1/auth/me
check "T05 me client"            200 curl -u client:Client@123 $BASE/api/v1/auth/me
check "T07 client crée event"    403 curl -u client:Client@123 -X POST -H "Content-Type: application/json" -d '{}' $BASE/api/v1/events
check "T09 orga réserve"         403 curl -u organisateur:Orga@123 -X POST -H "Content-Type: application/json" -d '{}' $BASE/api/v1/reservations
check "T11 client check-in"      403 curl -u client:Client@123 -X POST -H "Content-Type: application/json" -d '{}' $BASE/api/v1/check-in
check "T12 admin dashboard"      200 curl -u admin:Admin@123 $BASE/api/v1/admin/dashboard
check "T13 orga dashboard"       403 curl -u organisateur:Orga@123 $BASE/api/v1/admin/dashboard
```
