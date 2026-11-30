# Spring Security : Fondamentaux & Basic Authentication

# 1.1. Authentification et autorisation

<span style="color: green;">**L'authentification (Authentication) :**</span>

L'authentification est le processus qui permet de vérifier l'identité d'un utilisateur avant de lui donner accès à un système.

Elle répond à la question : **« Qui êtes-vous ? »**

Exemples :
- Identifiant et mot de passe.
- Empreinte digitale.
- Code de vérification (OTP).
- Authentification multifacteur (MFA).

<span style="color: green;">**L'autorisation (Authorization) :**</span>

L'autorisation est le processus qui permet de déterminer les ressources auxquelles un utilisateur authentifié peut accéder et les actions qu'il peut effectuer.

Elle répond à la question : **« Qu'avez-vous le droit de faire ? »**

Exemple : Dans EventPro, un administrateur peut gérer tous les événements, tandis qu'un organisateur peut uniquement gérer ses propres événements.

<span style="color: green;">**Authentification VS Autorisation :**</span>

L'authentification permet de savoir qui est l'utilisateur, tandis que l'autorisation permet de savoir ce qu'il a le droit de faire.

| Authentification | Autorisation |
|---|---|
| Vérifie l'identité. | Vérifie les droits d'accès. |
| Répond à « Qui êtes-vous ? » | Répond à « Que pouvez-vous faire ? » |
| Utilise des identifiants, mots de passe, tokens, etc. | Utilise des rôles, permissions et authorities. |
| Se déroule généralement en premier. | Intervient après l'authentification. |

<span style="color: green;">**HTTP 401 Authentication problem :**</span> **Unauthorized**

Le code HTTP 401 signifie que l'utilisateur n'est pas correctement authentifié.

Causes possibles :
- L'utilisateur n'est pas connecté.
- Le mot de passe est incorrect.
- Le token est absent.
- Le token est invalide ou expiré.

Exemple : Un utilisateur essaie d'accéder à `/api/events` sans fournir des informations d'authentification valides.

<span style="color: green;">**HTTP 403 Authorization problem :**</span> **Forbidden**

Le code HTTP 403 signifie que le serveur a compris la demande, mais refuse l'accès à la ressource.

L'utilisateur peut être correctement authentifié, mais il ne possède pas les autorisations nécessaires.

Exemple : Un organisateur connecté essaie d'accéder à une fonctionnalité réservée aux administrateurs.

<span style="color: green;">**Role :**</span>

Un rôle est un ensemble de responsabilités ou de droits attribués à un utilisateur en fonction de sa fonction dans une application.

Exemples :
- `ROLE_ADMIN` : administrateur.
- `ROLE_ORGANIZER` : organisateur.
- `ROLE_USER` : utilisateur standard.

<span style="color: green;">**Permission :**</span>

Une permission représente un droit précis permettant d'effectuer une action sur une ressource.

Exemples :
- `EVENT_READ` : consulter un événement.
- `EVENT_CREATE` : créer un événement.
- `EVENT_UPDATE` : modifier un événement.
- `EVENT_DELETE` : supprimer un événement.

<span style="color: green;">**Authority :**</span> `GrantedAuthority`

Une authority est un droit ou une autorité reconnue par le système de sécurité pour déterminer les actions qu'un utilisateur peut effectuer.

Dans Spring Security, une authority est représentée par une chaîne de caractères et implémente généralement l'interface `GrantedAuthority`.

Exemples :
- `ROLE_ADMIN`
- `ROLE_ORGANIZER`
- `EVENT_READ`
- `EVENT_DELETE`

Un rôle est généralement une authority regroupant plusieurs permissions. Dans Spring Security, les méthodes `hasRole("ADMIN")` et `hasAuthority("ROLE_ADMIN")` permettent de vérifier une autorité de rôle.

<span style="color: green;">**Moindre Privilège (Principle of Least Privilege) :**</span>

Le principe du moindre privilège est une règle fondamentale de la cybersécurité.

Il consiste à accorder à chaque utilisateur uniquement les droits strictement nécessaires pour accomplir ses tâches, et rien de plus.

Exemple dans EventPro :
- Un participant peut consulter les événements et gérer ses propres réservations.
- Un organisateur peut créer et modifier ses propres événements.
- Un administrateur peut gérer l'ensemble des utilisateurs et des événements.

L'objectif est de limiter les risques liés aux erreurs humaines, aux accès non autorisés et aux attaques informatiques.

---

# 1.2. Principales attaques Web

Les applications Web peuvent être exposées à plusieurs attaques qui exploitent des failles d'authentification, d'autorisation, de gestion des sessions ou de validation des données.

Les six attaques étudiées sont :
1. Brute Force.
2. Cross-Site Scripting (XSS).
3. Cross-Site Request Forgery (CSRF).
4. Session Fixation.
5. Session Hijacking.
6. Broken Object Level Authorization (BOLA).

## 1.2.1. Brute Force (Force brute)

<span style="color: green;">**Définition :**</span>

Le Brute Force est une attaque informatique qui consiste à essayer automatiquement un grand nombre de combinaisons de mots de passe jusqu'à trouver les bonnes informations d'authentification.

L'objectif est d'accéder au compte d'un utilisateur sans connaître son mot de passe.

<span style="color: green;">**Principe de fonctionnement :**</span>

1. L'attaquant identifie la page de connexion d'EventPro.
2. Il récupère ou devine l'identifiant de la victime.
3. Il utilise un programme automatisé pour tester plusieurs mots de passe.
4. Il répète les tentatives jusqu'à trouver le bon mot de passe.
5. Si une combinaison fonctionne, il accède au compte de la victime.

<span style="color: green;">**Exemple concret dans EventPro :**</span>

Un attaquant souhaite accéder au compte d'un organisateur.

Il connaît son adresse e-mail et lance un programme qui teste automatiquement plusieurs mots de passe.

Si le mot de passe est faible, par exemple `event123`, l'attaquant peut finir par le découvrir.

Il peut alors :
- Modifier les informations des événements.
- Supprimer des événements.
- Consulter les données des participants.
- Modifier les paramètres du compte.

<span style="color: green;">**Risques associés :**</span>

- Piratage des comptes utilisateurs.
- Vol de données personnelles.
- Usurpation d'identité.
- Accès non autorisé aux fonctionnalités administratives.
- Modification ou suppression des événements.

<span style="color: green;">**Mécanismes de protection :**</span>

- **Rate Limiting :** limiter le nombre de tentatives de connexion.
- **Verrouillage temporaire :** bloquer temporairement les tentatives après plusieurs échecs, avec une protection contre le verrouillage abusif des comptes.
- **MFA :** demander un deuxième facteur d'authentification.
- **Mots de passe robustes :** imposer des mots de passe difficiles à deviner.
- **Surveillance :** détecter les tentatives répétées et inhabituelles.
- **Stockage sécurisé :** utiliser un algorithme de hachage adapté comme BCrypt ou Argon2 pour stocker les mots de passe.

## 1.2.2. Cross-Site Scripting (XSS)

<span style="color: green;">**Définition :**</span>

Le Cross-Site Scripting (XSS) est une attaque qui consiste à injecter du code JavaScript malveillant dans une page Web afin qu'il soit exécuté dans le navigateur d'autres utilisateurs.

Cette attaque exploite généralement une mauvaise validation ou un mauvais encodage des données affichées par une application.

<span style="color: green;">**Principe de fonctionnement :**</span>

1. L'attaquant identifie un champ qui accepte du contenu utilisateur.
2. Il y introduit un contenu contenant du JavaScript malveillant.
3. L'application enregistre ou affiche ce contenu sans protection adaptée.
4. Un autre utilisateur consulte la page concernée.
5. Le navigateur exécute le script injecté.

**Les principaux types de XSS :**

- **Stored XSS :** le script malveillant est enregistré dans la base de données puis exécuté lorsque d'autres utilisateurs consultent le contenu.
- **Reflected XSS :** le script est intégré dans une requête et renvoyé immédiatement dans la réponse de l'application.
- **DOM-based XSS :** la vulnérabilité se trouve dans le JavaScript côté client, qui manipule dangereusement les données reçues.

<span style="color: green;">**Exemple concret dans EventPro :**</span>

EventPro permet aux organisateurs de publier une description de leurs événements.

Un attaquant insère le code suivant dans la description :

```html
<script>
    alert("Test XSS");
</script>
```

Si EventPro affiche ce contenu sans protection, le navigateur d'un participant peut exécuter le script lorsqu'il consulte la page de l'événement.

Un script malveillant pourrait également tenter de récupérer des informations accessibles dans le navigateur ou de modifier le contenu affiché.

<span style="color: green;">**Risques associés :**</span>

- Vol d'informations accessibles depuis le navigateur.
- Usurpation d'identité.
- Manipulation du contenu des pages.
- Réalisation d'actions non autorisées dans le contexte de la victime.
- Atteinte à la confidentialité des participants.

<span style="color: green;">**Mécanismes de protection :**</span>

- **Output Encoding :** encoder les caractères spéciaux avant leur affichage.
- **Validation des entrées :** contrôler les données saisies par les utilisateurs.
- **HTML Sanitization :** nettoyer le HTML autorisé avec une bibliothèque spécialisée.
- **Content Security Policy (CSP) :** limiter les sources de scripts autorisées.
- **Éviter innerHTML :** privilégier `textContent` pour afficher du texte.
- **Cookies HttpOnly :** empêcher JavaScript d'accéder directement aux cookies de session.

Attention : HttpOnly ne corrige pas une faille XSS. Il limite notamment le vol direct des cookies, mais un script injecté peut encore effectuer certaines actions dans le navigateur de la victime.

## 1.2.3. Cross-Site Request Forgery (CSRF)

<span style="color: green;">**Définition :**</span>

Le Cross-Site Request Forgery (CSRF), ou falsification de requête intersite, est une attaque qui consiste à pousser un utilisateur authentifié à effectuer une action non souhaitée sur une application Web.

L'attaquant profite du fait que le navigateur peut envoyer automatiquement les cookies de session de la victime lors d'une requête.

<span style="color: green;">**Principe de fonctionnement :**</span>

1. La victime se connecte à EventPro.
2. Sa session reste active dans son navigateur.
3. L'attaquant lui fait visiter un site malveillant.
4. Ce site provoque l'envoi d'une requête vers EventPro.
5. Le navigateur transmet automatiquement le cookie de session si les conditions le permettent.
6. Si EventPro ne vérifie pas correctement le jeton CSRF, l'action peut être exécutée.

<span style="color: green;">**Exemple concret dans EventPro :**</span>

Un organisateur est connecté à son compte EventPro.

Il reçoit un lien vers un site malveillant et clique dessus.

Ce site déclenche à son insu une requête visant à modifier les informations de son événement.

Si EventPro ne dispose pas d'une protection CSRF adaptée, le navigateur peut envoyer le cookie de session de l'organisateur avec cette requête.

Le serveur peut alors croire que la demande provient légitimement de l'organisateur.

Conséquence : les informations de l'événement peuvent être modifiées sans son consentement.

<span style="color: green;">**Risques associés :**</span>

- Modification non autorisée des événements.
- Suppression d'événements.
- Modification des paramètres du compte.
- Actions réalisées à l'insu de l'utilisateur.
- Atteinte à l'intégrité des données.

<span style="color: green;">**Mécanismes de protection :**</span>

- **CSRF Token :** générer un jeton unique et imprévisible et le vérifier pour chaque requête sensible.
- **SameSite Cookies :** utiliser les attributs `SameSite=Lax` ou `SameSite=Strict` selon les besoins.
- **Vérification de l'origine :** contrôler les en-têtes `Origin` et éventuellement `Referer`.
- **Méthodes HTTP appropriées :** ne jamais effectuer de modification de données avec une requête GET.
- **Réauthentification :** demander une nouvelle authentification pour les opérations particulièrement sensibles.

**Dans Spring Security :**

La protection CSRF est activée par défaut dans la configuration standard de Spring Security.

Pour une application utilisant des sessions et des cookies, il est généralement recommandé de la conserver.

Pour une API REST utilisant une authentification Basic ou une authentification par session, il faut analyser le mécanisme d'authentification et le mode de stockage des identifiants avant de désactiver CSRF.

## 1.2.4. Session Fixation (Fixation de session)

<span style="color: green;">**Définition :**</span>

La Session Fixation est une attaque qui consiste à imposer à une victime un identifiant de session connu à l'avance par l'attaquant.

Si l'application conserve cet identifiant après l'authentification de la victime, l'attaquant peut tenter de réutiliser le même identifiant pour accéder à sa session.

Cette attaque exploite une mauvaise gestion du cycle de vie des sessions.

<span style="color: green;">**Principe de fonctionnement :**</span>

1. L'attaquant obtient ou choisit un identifiant de session.
2. Il transmet cet identifiant à la victime.
3. La victime utilise EventPro avec cet identifiant.
4. Elle saisit ses identifiants et se connecte.
5. Si EventPro conserve le même identifiant après la connexion, celui-ci reste connu de l'attaquant.
6. L'attaquant tente de réutiliser cet identifiant pour accéder à la session de la victime.

<span style="color: green;">**Exemple concret dans EventPro :**</span>

Un attaquant parvient à faire utiliser à un organisateur un identifiant de session qu'il connaît déjà.

L'organisateur se connecte normalement à EventPro.

Cependant, l'application ne renouvelle pas l'identifiant de session après l'authentification.

L'attaquant peut alors tenter d'utiliser cet identifiant pour accéder à l'espace organisateur.

<span style="color: green;">**Risques associés :**</span>

- Usurpation de session.
- Accès non autorisé aux comptes.
- Vol de données personnelles.
- Modification des événements.
- Compromission des comptes administrateurs.

<span style="color: green;">**Mécanismes de protection :**</span>

- **Session ID Rotation :** générer un nouvel identifiant de session après une authentification réussie.
- **Invalidation de l'ancienne session :** rendre inutilisable l'ancien identifiant.
- **Identifiants aléatoires :** utiliser des identifiants longs et imprévisibles.
- **Cookies sécurisés :** utiliser les attributs `Secure`, `HttpOnly` et `SameSite`.
- **Expiration des sessions :** définir une durée de vie maximale et une expiration après inactivité.
- **HTTPS obligatoire :** protéger les échanges entre le navigateur et le serveur.

**Dans Spring Security :**

Spring Security protège contre la fixation de session en changeant par défaut l'identifiant de session lors de l'authentification, selon le mécanisme de gestion de session utilisé.

## 1.2.5. Session Hijacking (Détournement de session)

<span style="color: green;">**Définition :**</span>

Le Session Hijacking est une attaque qui consiste à voler ou récupérer l'identifiant de session d'un utilisateur légitime afin d'usurper son identité et d'accéder à son compte sans connaître son mot de passe.

Contrairement à la Session Fixation, l'attaquant cherche ici à récupérer une session déjà établie.

<span style="color: green;">**Principe de fonctionnement :**</span>

1. Un utilisateur se connecte à EventPro.
2. Le serveur lui attribue un identifiant de session.
3. Cet identifiant est stocké généralement dans un cookie.
4. L'attaquant parvient à récupérer cet identifiant.
5. Il le réutilise pour envoyer des requêtes au serveur.
6. Le serveur reconnaît la session et peut lui accorder l'accès associé.

<span style="color: green;">**Exemple concret dans EventPro :**</span>

Un organisateur se connecte à EventPro depuis un réseau Wi-Fi public.

Si les communications ne sont pas protégées par HTTPS, un attaquant présent sur le réseau pourrait tenter d'intercepter les échanges et de récupérer le cookie de session.

Il pourrait ensuite utiliser ce cookie pour accéder au compte de l'organisateur sans connaître son mot de passe.

<span style="color: green;">**Risques associés :**</span>

- Usurpation d'identité.
- Accès frauduleux aux comptes.
- Vol de données sensibles.
- Modification ou suppression des événements.
- Compromission des comptes à privilèges élevés.

<span style="color: green;">**Mécanismes de protection :**</span>

- **HTTPS/TLS :** chiffrer toutes les communications.
- **Cookies HttpOnly :** empêcher JavaScript d'accéder directement aux cookies de session.
- **Cookies Secure :** transmettre les cookies uniquement via HTTPS.
- **Cookies SameSite :** réduire certains risques de requêtes intersites.
- **Expiration des sessions :** limiter la durée d'utilisation d'une session.
- **Déconnexion sécurisée :** invalider la session côté serveur lors de la déconnexion.
- **Rotation des identifiants :** renouveler les identifiants après certaines opérations sensibles.
- **Surveillance des sessions :** détecter les connexions anormales et révoquer les sessions suspectes.

## 1.2.6. Broken Object Level Authorization (BOLA)

<span style="color: green;">**Définition :**</span>

Le Broken Object Level Authorization (BOLA), également appelé défaut d'autorisation au niveau des objets, est une vulnérabilité qui apparaît lorsqu'une application ne vérifie pas correctement si un utilisateur a le droit d'accéder à une ressource particulière.

L'attaquant peut alors accéder aux données d'un autre utilisateur en modifiant simplement l'identifiant d'un objet dans une requête.

Cette vulnérabilité concerne principalement les API REST qui utilisent des identifiants pour accéder aux ressources.

<span style="color: green;">**Principe de fonctionnement :**</span>

1. Un utilisateur authentifié accède à une ressource qui lui appartient.
2. L'application utilise un identifiant pour retrouver cette ressource.
3. L'attaquant modifie cet identifiant dans la requête.
4. Le serveur reçoit la demande.
5. Si le serveur vérifie uniquement l'authentification sans vérifier les droits sur l'objet demandé, il retourne les données d'un autre utilisateur.

<span style="color: green;">**Exemple concret dans EventPro :**</span>

EventPro permet aux organisateurs de consulter les détails de leurs événements.

Un organisateur possède l'événement numéro 10 et accède à ses informations via une API :

```http
GET /api/events/10
```

Un autre organisateur possède l'événement numéro 11.

Le premier organisateur modifie l'identifiant dans sa requête :

```http
GET /api/events/11
```

Si EventPro vérifie uniquement que l'utilisateur est connecté, sans vérifier qu'il est propriétaire de l'événement 11 ou qu'il possède une permission appropriée, le serveur peut lui retourner les informations de cet événement.

<span style="color: green;">**Risques associés :**</span>

- Accès non autorisé aux événements.
- Consultation des réservations d'autres organisateurs.
- Vol des données personnelles des participants.
- Modification ou suppression des ressources d'autres utilisateurs.
- Violation de la confidentialité des données.

<span style="color: green;">**Mécanismes de protection :**</span>

- **Contrôle d'accès au niveau des objets :** vérifier les droits de l'utilisateur sur chaque ressource demandée.
- **Vérification de propriété :** contrôler que l'événement appartient bien à l'organisateur connecté.
- **Contrôle des permissions :** vérifier les rôles et permissions avant chaque opération.
- **Filtrage des requêtes :** récupérer uniquement les ressources accessibles à l'utilisateur.
- **Contrôle côté serveur :** ne jamais faire confiance aux identifiants envoyés par le client.
- **Tests de sécurité :** vérifier qu'un utilisateur ne peut pas consulter ou modifier les ressources d'un autre utilisateur.

**Exemple de protection avec Spring Security :**

```java
public Event getEvent(Long eventId, User user) {

    Event event = eventRepository
        .findById(eventId)
        .orElseThrow(() -> new RuntimeException("Event not found"));

    if (!event.getOrganizer().getId().equals(user.getId())) {
        throw new AccessDeniedException("Access denied");
    }

    return event;
}
```

Ce code vérifie que l'utilisateur est bien l'organisateur de l'événement demandé.

Dans une application réelle, il faut également prendre en compte les permissions des administrateurs et les autres règles métier.

---

# 1.3. Sécurité des communications

La sécurité des communications permet de protéger les données échangées entre le navigateur et le serveur d'EventPro.

Elle repose principalement sur HTTPS et TLS.

## 1.3.1. HTTPS (HyperText Transfer Protocol Secure)

<span style="color: green;">**Définition :**</span>

HTTPS est la version sécurisée du protocole HTTP.

Il permet de protéger les communications entre un client (navigateur ou application) et un serveur grâce au protocole TLS.

Contrairement à HTTP, HTTPS chiffre les données échangées afin d'empêcher leur lecture ou leur modification par un attaquant présent sur le réseau.

**Différence entre HTTP et HTTPS :**

| HTTP | HTTPS |
|---|---|
| Communications non chiffrées. | Communications chiffrées avec TLS. |
| Port par défaut : 80. | Port par défaut : 443. |
| Données susceptibles d'être interceptées et lues. | Données protégées pendant leur transport. |
| N'assure pas l'authenticité du serveur par TLS. | Authentifie le serveur grâce à son certificat TLS. |

<span style="color: green;">**Exemple dans EventPro :**</span>

Un utilisateur se connecte à EventPro et transmet son identifiant et son mot de passe.

Avec HTTP, un attaquant capable d'intercepter le trafic réseau peut lire les informations transmises.

Avec HTTPS, les informations sont chiffrées avant leur transmission et ne sont pas directement lisibles par un observateur du réseau.

## 1.3.2. TLS (Transport Layer Security)

<span style="color: green;">**Définition :**</span>

TLS est un protocole cryptographique qui permet de sécuriser les communications sur un réseau informatique.

Il est utilisé notamment par HTTPS pour protéger les échanges entre le navigateur et le serveur.

TLS assure principalement trois propriétés :

1. Confidentialité.
2. Intégrité.
3. Authenticité.

TLS utilise des mécanismes cryptographiques comme le chiffrement symétrique, la cryptographie asymétrique et les certificats numériques.

**Principe général de fonctionnement :**

1. Le client contacte le serveur.
2. Le serveur présente son certificat numérique.
3. Le client vérifie le certificat et l'identité du serveur.
4. Le client et le serveur négocient les paramètres cryptographiques.
5. Ils établissent des clés de session.
6. Les communications sont ensuite chiffrées et protégées contre les modifications.

Cette phase initiale est appelée le **TLS Handshake**.

## 1.3.3. Confidentialité, intégrité et authenticité

<span style="color: green;">**Confidentialité (Confidentiality) :**</span>

La confidentialité garantit que seules les personnes autorisées peuvent consulter les informations échangées.

Les données ne doivent pas être accessibles à des personnes non autorisées.

Exemple dans EventPro :

Lorsqu'un participant saisit ses informations personnelles et effectue une réservation, HTTPS empêche un attaquant présent sur le réseau de lire directement ces informations.

<span style="color: green;">**Intégrité (Integrity) :**</span>

L'intégrité garantit que les données ne sont pas modifiées de manière non autorisée pendant leur transmission.

Le destinataire doit pouvoir détecter toute modification des données.

Exemple dans EventPro :

Lorsqu'un utilisateur réserve une place pour un événement, un attaquant ne doit pas pouvoir modifier le contenu de la requête pour changer le nombre de places demandées sans être détecté.

TLS utilise des mécanismes cryptographiques d'authentification des messages pour assurer cette protection.

<span style="color: green;">**Authenticité (Authenticity) :**</span>

L'authenticité permet de vérifier l'identité de l'interlocuteur avec lequel on communique.

Dans HTTPS, le certificat TLS permet au navigateur de vérifier l'identité du serveur auquel il se connecte.

Exemple dans EventPro :

Lorsqu'un utilisateur visite `https://eventpro.com`, son navigateur vérifie le certificat présenté par le serveur afin de s'assurer qu'il communique avec le serveur correspondant au domaine demandé.

**Résumé :**

| Propriété | Objectif | Exemple |
|---|---|---|
| Confidentialité | Empêcher la lecture des données par des tiers. | Protéger les mots de passe. |
| Intégrité | Empêcher ou détecter les modifications. | Protéger les informations d'une réservation. |
| Authenticité | Vérifier l'identité de l'interlocuteur. | Vérifier le certificat du serveur EventPro. |

## 1.3.4. HSTS (HTTP Strict Transport Security)

<span style="color: green;">**Définition :**</span>

HSTS est un mécanisme de sécurité qui permet à un serveur d'indiquer au navigateur qu'il doit communiquer avec ce serveur uniquement en HTTPS pendant une durée déterminée.

Il permet de réduire les risques liés à l'utilisation accidentelle de HTTP et certaines attaques de type SSL Stripping.

<span style="color: green;">**Principe de fonctionnement :**</span>

1. Le navigateur contacte le serveur EventPro en HTTPS.
2. Le serveur retourne un en-tête HTTP appelé `Strict-Transport-Security`.
3. Le navigateur mémorise cette politique pendant la durée définie.
4. Lors des visites suivantes, le navigateur utilise automatiquement HTTPS pour ce domaine.

**Exemple d'en-tête HSTS :**

```http
Strict-Transport-Security: max-age=31536000; includeSubDomains
```

Signification :

- `max-age=31536000` : la politique est conservée pendant un an.
- `includeSubDomains` : la politique s'applique également aux sous-domaines.

L'option `preload` peut être utilisée pour demander l'inclusion du domaine dans les listes HSTS Preload, sous réserve de respecter les conditions nécessaires.

<span style="color: green;">**Exemple dans EventPro :**</span>

Un utilisateur essaie d'accéder à EventPro avec :

```text
http://eventpro.com
```

Grâce à HSTS, son navigateur utilise automatiquement HTTPS pour les connexions suivantes, pendant la durée de validité de la politique.

**Avantages de HSTS :**

- Force l'utilisation de HTTPS après réception de la politique.
- Réduit les risques de connexion en HTTP.
- Protège contre certaines attaques de rétrogradation vers HTTP.
- Renforce la sécurité des communications.

**Dans Spring Security :**

Spring Security prend en charge HSTS et peut ajouter automatiquement l'en-tête correspondant dans les réponses HTTPS.

## 1.3.5. Pourquoi HTTPS est indispensable pour HTTP Basic ?

<span style="color: green;">**Définition de HTTP Basic Authentication :**</span>

HTTP Basic Authentication est un mécanisme d'authentification HTTP dans lequel le client transmet son nom d'utilisateur et son mot de passe dans l'en-tête `Authorization`.

Le format est le suivant :

```http
Authorization: Basic base64(username:password)
```

La valeur après `Basic` correspond à l'encodage Base64 de la combinaison identifiant et mot de passe.

**Important : Base64 n'est pas un mécanisme de chiffrement.**

Il est facilement réversible et ne protège donc pas les identifiants.

<span style="color: green;">**Exemple dans EventPro :**</span>

Un utilisateur souhaite accéder à une API protégée :

```http
GET /api/events
Authorization: Basic dXNlcjpwYXNzd29yZA==
```

Un attaquant qui intercepte cette requête peut décoder la valeur Base64 et récupérer les identifiants.

Avec HTTPS, l'en-tête `Authorization` est transmis dans un canal chiffré grâce à TLS.

<span style="color: green;">**Risques de HTTP Basic sans HTTPS :**</span>

- Vol des identifiants.
- Interception des requêtes.
- Usurpation d'identité.
- Accès non autorisé aux API.
- Compromission des comptes utilisateurs.

<span style="color: green;">**Pourquoi HTTPS est indispensable :**</span>

HTTPS protège les identifiants transmis dans l'en-tête `Authorization` contre la lecture par un attaquant présent sur le réseau.

Il protège également les réponses du serveur et les autres données échangées.

**À retenir :**

HTTP Basic encode les identifiants en Base64, mais ne les chiffre pas.

HTTPS chiffre les communications et permet donc de protéger les identifiants pendant leur transport.

**Règle fondamentale : ne jamais utiliser HTTP Basic sur une connexion HTTP non chiffrée.**

---

# 1.4. Sécurité des API REST

Une API REST permet à différentes applications de communiquer avec un serveur à travers des requêtes HTTP.

Dans EventPro, le frontend communique avec le backend à travers des API REST pour effectuer des opérations telles que :

- Consulter les événements.
- Créer un événement.
- Modifier les informations d'un événement.
- Effectuer une réservation.
- Consulter les informations des utilisateurs.

La sécurité des API est essentielle, car le backend expose des fonctionnalités et des données qui doivent être protégées.

## 1.4.1. Pourquoi le frontend ne peut pas assurer seul la sécurité du backend ?

<span style="color: green;">**Définition :**</span>

Le frontend est la partie de l'application visible par l'utilisateur. Il s'exécute généralement dans son navigateur.

Le backend est la partie serveur qui traite les requêtes, applique les règles métier, accède à la base de données et contrôle les autorisations.

La sécurité ne doit jamais dépendre uniquement du frontend, car le code frontend est accessible, modifiable et contrôlable par l'utilisateur.

<span style="color: green;">**Pourquoi le frontend n'est pas fiable :**</span>

1. Le code JavaScript peut être consulté et modifié.
2. Les boutons et les formulaires peuvent être manipulés.
3. Les contrôles d'accès côté client peuvent être contournés.
4. Les requêtes HTTP peuvent être envoyées directement au backend.
5. Les identifiants et les paramètres transmis par le client peuvent être modifiés.

<span style="color: green;">**Exemple concret dans EventPro :**</span>

EventPro affiche un bouton « Supprimer un événement » uniquement pour les administrateurs.

Le frontend vérifie le rôle de l'utilisateur et masque ce bouton pour les organisateurs.

Cependant, un organisateur peut utiliser un outil externe pour envoyer directement une requête :

```http
DELETE /api/events/10
```

Si le backend ne vérifie pas les autorisations, l'organisateur peut supprimer un événement malgré l'absence du bouton dans l'interface.

<span style="color: green;">**Solution :**</span>

Le backend doit systématiquement vérifier :

- L'identité de l'utilisateur.
- Ses rôles et authorities.
- Ses permissions.
- Son droit d'accès à la ressource demandée.
- Les règles métier associées à l'opération.

**Règle fondamentale : le frontend améliore l'expérience utilisateur, mais seul le backend doit faire respecter les règles de sécurité.**

## 1.4.2. Risques liés aux appels directs avec Postman et cURL

<span style="color: green;">**Définition :**</span>

Postman et cURL sont des outils qui permettent d'envoyer directement des requêtes HTTP vers une API.

Ils permettent de tester les API REST sans utiliser l'interface graphique de l'application.

- **Postman :** outil graphique permettant de créer, envoyer et analyser des requêtes HTTP.
- **cURL :** outil en ligne de commande permettant d'effectuer des requêtes HTTP.

Ces outils sont parfaitement légitimes pour le développement et les tests, mais ils peuvent également être utilisés pour contourner les restrictions imposées uniquement par le frontend.

<span style="color: green;">**Exemple avec Postman :**</span>

Un organisateur connecté à EventPro ne voit pas le bouton permettant de supprimer un événement.

Il utilise Postman pour envoyer directement :

```http
DELETE /api/events/10
Authorization: Basic <credentials>
```

Si le backend ne vérifie pas le rôle et les permissions de l'utilisateur, la suppression peut être exécutée.

<span style="color: green;">**Exemple avec cURL :**</span>

```bash
curl -X GET http://localhost:8080/api/events
```

Cette commande permet d'appeler directement l'API sans passer par l'interface frontend.

Pour une API protégée par HTTP Basic :

```bash
curl -u username:password \
  https://localhost:8080/api/events
```

<span style="color: green;">**Risques associés :**</span>

- Contournement des restrictions du frontend.
- Accès direct aux ressources protégées.
- Modification des identifiants dans les requêtes.
- Suppression de données.
- Exploitation de failles d'autorisation.
- Accès aux informations d'autres utilisateurs.

<span style="color: green;">**Mécanismes de protection :**</span>

- Mettre en place l'authentification côté backend.
- Configurer les règles d'autorisation avec Spring Security.
- Vérifier les permissions pour chaque endpoint.
- Vérifier les droits sur chaque objet demandé.
- Valider les données reçues.
- Utiliser HTTPS.
- Journaliser les opérations sensibles.
- Tester les API indépendamment du frontend avec Postman et cURL.

**À retenir :**

Une API REST doit rester sécurisée même si toutes les requêtes sont envoyées directement depuis Postman ou cURL.

## 1.4.3. OWASP API Security Top 10

<span style="color: green;">**Définition :**</span>

OWASP (Open Worldwide Application Security Project) est une organisation qui fournit des ressources, des recommandations et des outils pour améliorer la sécurité des applications.

L'OWASP API Security Top 10 présente les principales catégories de vulnérabilités qui menacent les API.

La version de référence présentée ici est **OWASP API Security Top 10 – 2023**.

### API1:2023 – Broken Object Level Authorization (BOLA)

<span style="color: green;">**Définition :**</span>

Cette vulnérabilité apparaît lorsqu'une API ne vérifie pas correctement si un utilisateur a le droit d'accéder à un objet particulier.

**Exemple dans EventPro :**

Un organisateur possède l'événement 10. Il modifie l'identifiant de la requête pour accéder à l'événement 11 appartenant à un autre organisateur.

```http
GET /api/events/11
```

Si le backend ne vérifie pas la propriété de l'événement, les données peuvent être accessibles.

**Risques :**

- Vol de données.
- Consultation des réservations d'autres organisateurs.
- Modification ou suppression des ressources d'autres utilisateurs.

**Protection :**

- Vérifier les droits sur chaque objet.
- Vérifier la propriété de la ressource.
- Appliquer des contrôles d'autorisation côté serveur.

### API2:2023 – Broken Authentication

<span style="color: green;">**Définition :**</span>

Cette vulnérabilité apparaît lorsque les mécanismes d'authentification sont mal conçus ou insuffisamment protégés.

**Exemple dans EventPro :**

Un attaquant effectue un grand nombre de tentatives de connexion sur le compte d'un administrateur.

Si EventPro ne limite pas les tentatives, il peut finir par découvrir le mot de passe.

**Risques :**

- Piratage de comptes.
- Usurpation d'identité.
- Accès non autorisé aux ressources.

**Protection :**

- Utiliser des mots de passe robustes.
- Limiter les tentatives de connexion.
- Mettre en place une authentification multifacteur.
- Stocker les mots de passe avec BCrypt ou Argon2.
- Gérer correctement les sessions et les tokens.

### API3:2023 – Broken Object Property Level Authorization

<span style="color: green;">**Définition :**</span>

Cette vulnérabilité apparaît lorsqu'une API ne contrôle pas correctement les propriétés d'un objet auxquelles un utilisateur peut accéder ou qu'il peut modifier.

Elle regroupe notamment les problèmes d'exposition excessive de données et d'affectation massive (Mass Assignment).

**Exemple dans EventPro :**

Un participant peut modifier son profil à travers :

```http
PATCH /api/users/15
```

Il envoie :

```json
{
  "firstName": "Ahmed",
  "role": "ROLE_ADMIN"
}
```

Si le backend accepte toutes les propriétés sans vérifier les permissions, le participant pourrait tenter de modifier son propre rôle et devenir administrateur.

Autre exemple : une API retourne le mot de passe haché ou des informations internes qui ne devraient pas être visibles.

**Risques :**

- Élévation de privilèges.
- Modification de propriétés sensibles.
- Exposition de données personnelles.
- Compromission des comptes.

**Protection :**

- Utiliser des DTO (Data Transfer Objects).
- Autoriser explicitement les propriétés modifiables.
- Ne jamais accepter directement les propriétés sensibles comme `role` ou `isAdmin`.
- Filtrer les données retournées.
- Vérifier les permissions au niveau des propriétés.

### API4:2023 – Unrestricted Resource Consumption

<span style="color: green;">**Définition :**</span>

Cette vulnérabilité apparaît lorsqu'une API ne limite pas suffisamment l'utilisation de ses ressources.

Un attaquant peut envoyer un grand nombre de requêtes ou demander des traitements coûteux afin de saturer le serveur.

**Exemple dans EventPro :**

Un attaquant envoie des milliers de requêtes vers :

```http
GET /api/events
```

Il peut également demander une quantité excessive de résultats ou provoquer des traitements lourds.

**Risques :**

- Déni de service (DoS).
- Ralentissement de l'application.
- Indisponibilité des API.
- Augmentation des coûts d'infrastructure.

**Protection :**

- Mettre en place du Rate Limiting.
- Limiter la taille des requêtes.
- Limiter le nombre de résultats retournés.
- Utiliser la pagination.
- Définir des délais d'exécution (Timeout).
- Limiter les ressources consommées par les opérations coûteuses.

### API5:2023 – Broken Function Level Authorization (BFLA)

<span style="color: green;">**Définition :**</span>

Cette vulnérabilité apparaît lorsqu'un utilisateur peut accéder à une fonctionnalité qui devrait être réservée à un autre rôle ou à un autre niveau de privilège.

Contrairement à BOLA, qui concerne l'accès à un objet particulier, BFLA concerne l'accès à une fonctionnalité ou à une opération.

**Exemple dans EventPro :**

Un organisateur ne doit pas pouvoir supprimer un utilisateur.

Cependant, il tente directement :

```http
DELETE /api/users/15
```

Si le backend ne vérifie pas que l'utilisateur possède le rôle administrateur, l'opération peut être exécutée.

**Risques :**

- Élévation de privilèges.
- Accès aux fonctions administratives.
- Suppression ou modification de données.
- Compromission de l'application.

**Protection :**

- Définir des règles d'accès pour chaque endpoint.
- Utiliser les annotations `@PreAuthorize`.
- Vérifier les rôles et authorities.
- Appliquer le principe du moindre privilège.

**Exemple avec Spring Security :**

```java
@PreAuthorize("hasRole('ADMIN')")
@DeleteMapping("/users/{id}")
public void deleteUser(@PathVariable Long id) {
    userService.deleteUser(id);
}
```

Cette annotation permet de réserver la suppression des utilisateurs aux administrateurs.

### API6:2023 – Unrestricted Access to Sensitive Business Flows

<span style="color: green;">**Définition :**</span>

Cette vulnérabilité apparaît lorsqu'une API expose des fonctionnalités métier sensibles qui peuvent être utilisées de manière excessive ou automatisée sans protection suffisante.

Le problème ne vient pas nécessairement d'une faille technique classique, mais de l'exploitation abusive d'une fonctionnalité légitime.

**Exemple dans EventPro :**

Un attaquant utilise un script pour réserver automatiquement toutes les places disponibles d'un événement très populaire.

Il empêche ainsi les véritables participants de réserver.

**Risques :**

- Réservation abusive de places.
- Blocage des événements.
- Perte financière.
- Perturbation de l'activité.
- Dégradation de l'expérience utilisateur.

**Protection :**

- Limiter le nombre de réservations par utilisateur.
- Détecter les comportements automatisés.
- Mettre en place des CAPTCHA lorsque nécessaire.
- Ajouter des règles métier.
- Limiter la fréquence des opérations sensibles.
- Vérifier les réservations avant leur confirmation.

### API7:2023 – Server Side Request Forgery (SSRF)

<span style="color: green;">**Définition :**</span>

Le Server Side Request Forgery (SSRF) est une attaque qui consiste à manipuler une application pour qu'elle effectue des requêtes vers des ressources internes ou externes choisies par l'attaquant.

L'attaquant exploite une fonctionnalité du serveur qui permet de récupérer une ressource à partir d'une URL fournie par l'utilisateur.

**Exemple dans EventPro :**

EventPro permet aux organisateurs d'importer une image d'événement à partir d'une URL.

Un attaquant fournit une URL pointant vers une ressource interne du serveur plutôt que vers une image publique.

Si le backend récupère cette URL sans contrôle, il peut être amené à accéder à des services internes qui ne devraient pas être accessibles depuis Internet.

**Risques :**

- Accès à des ressources internes.
- Exposition d'informations sensibles.
- Accès à des services non publics.
- Compromission de l'infrastructure.

**Protection :**

- Valider les URL fournies par les utilisateurs.
- Autoriser uniquement les domaines nécessaires.
- Bloquer les adresses IP privées et les adresses locales.
- Contrôler les redirections.
- Utiliser des règles de filtrage réseau.
- Ne pas permettre au serveur de contacter librement n'importe quelle destination.

### API8:2023 – Security Misconfiguration

<span style="color: green;">**Définition :**</span>

Cette vulnérabilité apparaît lorsqu'une application ou son infrastructure possède une configuration de sécurité incorrecte, incomplète ou trop permissive.

**Exemple dans EventPro :**

Le développeur configure Spring Security avec toutes les routes accessibles publiquement :

```java
http.authorizeHttpRequests(auth ->
    auth.anyRequest().permitAll()
);
```

Les endpoints qui devraient être protégés deviennent alors accessibles sans authentification.

Autres exemples :

- CORS trop permissif.
- Messages d'erreur révélant des informations internes.
- Absence de HTTPS.
- Console d'administration accessible publiquement.
- En-têtes de sécurité manquants.

**Risques :**

- Accès non autorisé.
- Exposition d'informations techniques.
- Exploitation de fonctionnalités sensibles.
- Compromission de l'application.

**Protection :**

- Configurer correctement Spring Security.
- Appliquer le principe du refus par défaut.
- Limiter les origines CORS autorisées.
- Utiliser HTTPS.
- Désactiver les fonctionnalités inutiles en production.
- Masquer les détails techniques dans les réponses d'erreur.
- Auditer régulièrement la configuration.

### API9:2023 – Improper Inventory Management

<span style="color: green;">**Définition :**</span>

Cette vulnérabilité apparaît lorsqu'une organisation ne possède pas un inventaire correct de ses API, de leurs versions et de leurs environnements.

Des API anciennes, oubliées ou non documentées peuvent rester accessibles sans protection suffisante.

**Exemple dans EventPro :**

EventPro utilise une nouvelle API :

```text
/api/v2/users
```

Cependant, l'ancienne version reste accessible :

```text
/api/v1/users
```

Cette ancienne API ne possède pas les mêmes protections de sécurité et expose certaines informations personnelles.

**Risques :**

- Exploitation d'anciennes API.
- Accès à des données sensibles.
- Utilisation de fonctionnalités obsolètes.
- Exposition de versions non maintenues.

**Protection :**

- Maintenir un inventaire des API.
- Documenter les endpoints.
- Supprimer les anciennes versions inutilisées.
- Contrôler les environnements de développement et de production.
- Appliquer les mêmes exigences de sécurité à toutes les versions.

### API10:2023 – Unsafe Consumption of APIs

<span style="color: green;">**Définition :**</span>

Cette vulnérabilité apparaît lorsqu'une application consomme des données provenant d'API externes sans les vérifier ou les traiter correctement.

Le développeur suppose parfois que les API externes sont fiables et ne valide pas suffisamment leurs réponses.

**Exemple dans EventPro :**

EventPro utilise une API externe pour récupérer les informations d'un événement ou les données d'un service de paiement.

Un service externe retourne des données malformées ou malveillantes.

Si EventPro utilise directement ces données sans validation, cela peut entraîner des erreurs, des injections ou des comportements dangereux.

**Risques :**

- Injection de données malveillantes.
- Exécution de traitements inattendus.
- Compromission de l'application.
- Exposition de données.
- Indisponibilité du service.

**Protection :**

- Valider les données reçues des API externes.
- Vérifier les formats et les types attendus.
- Utiliser HTTPS.
- Définir des délais d'attente (Timeout).
- Limiter les redirections et les destinations autorisées.
- Gérer correctement les erreurs.
- Ne jamais considérer une API externe comme totalement fiable.

## 1.4.4. Tableau récapitulatif de l'OWASP API Security Top 10 (2023)

| Référence | Vulnérabilité | Principal risque |
|---|---|---|
| API1 | Broken Object Level Authorization | Accès aux objets d'autres utilisateurs. |
| API2 | Broken Authentication | Compromission des comptes. |
| API3 | Broken Object Property Level Authorization | Exposition ou modification de propriétés sensibles. |
| API4 | Unrestricted Resource Consumption | Épuisement des ressources et déni de service. |
| API5 | Broken Function Level Authorization | Accès à des fonctionnalités interdites. |
| API6 | Unrestricted Access to Sensitive Business Flows | Abus des fonctionnalités métier. |
| API7 | Server Side Request Forgery (SSRF) | Accès à des ressources internes. |
| API8 | Security Misconfiguration | Mauvaise configuration de sécurité. |
| API9 | Improper Inventory Management | API anciennes ou oubliées non protégées. |
| API10 | Unsafe Consumption of APIs | Exploitation de données provenant d'API externes. |

## 1.4.5. Defense in Depth (Défense en profondeur)

<span style="color: green;">**Définition :**</span>

La Defense in Depth est une stratégie de sécurité qui consiste à mettre en place plusieurs couches de protection indépendantes afin de protéger une application.

L'objectif est de ne pas dépendre d'un seul mécanisme de sécurité.

Si une protection est contournée ou compromise, les autres couches doivent continuer à protéger le système.

<span style="color: green;">**Principe de fonctionnement :**</span>

La sécurité est organisée en plusieurs niveaux complémentaires :

1. Sécurité du réseau.
2. Sécurité des communications.
3. Sécurité de l'authentification.
4. Sécurité de l'autorisation.
5. Sécurité des données.
6. Surveillance et journalisation.

<span style="color: green;">**Exemple concret dans EventPro :**</span>

Un attaquant souhaite supprimer un événement appartenant à un autre organisateur.

EventPro applique plusieurs couches de protection :

**Couche 1 : HTTPS**

Les communications entre le client et le serveur sont chiffrées.

**Couche 2 : Authentification**

L'utilisateur doit être correctement authentifié.

**Couche 3 : Autorisation**

Spring Security vérifie que l'utilisateur possède les permissions nécessaires pour supprimer un événement.

**Couche 4 : Vérification de propriété**

Le backend vérifie que l'événement appartient bien à l'organisateur connecté, ou que l'utilisateur possède une autorisation administrative appropriée.

**Couche 5 : Validation métier**

Le backend vérifie que la suppression est autorisée selon les règles métier.

**Couche 6 : Journalisation**

L'opération est enregistrée dans les journaux de sécurité pour permettre son suivi.

Même si une première couche est contournée, les autres couches peuvent empêcher l'opération non autorisée.

<span style="color: green;">**Les principales couches de protection :**</span>

| Couche | Mécanismes |
|---|---|
| Réseau | Firewall, filtrage réseau, limitation des accès. |
| Communication | HTTPS, TLS, HSTS. |
| Authentification | Mots de passe robustes, MFA, HTTP Basic sur HTTPS. |
| Autorisation | Rôles, permissions, authorities, contrôle d'accès. |
| Données | Validation, chiffrement, protection contre les injections. |
| Sessions | Cookies sécurisés, expiration, rotation des sessions. |
| Surveillance | Logs, alertes, détection des comportements suspects. |

**Avantages de la Defense in Depth :**

- Réduit les risques de compromission.
- Limite les conséquences d'une attaque.
- Évite de dépendre d'une seule protection.
- Renforce la sécurité globale de l'application.
- Permet de détecter plus facilement les activités suspectes.
