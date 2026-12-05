# Chapitre 7 — UserDetails, providers et encodeurs de mots de passe

---

## 7.1. `UserDetails` et `UserDetailsService`

### `UserDetails`

Contrat que Spring Security utilise pour représenter un utilisateur :

| Méthode | Rôle |
|---|---|
| `getUsername()` | Identifiant de connexion (ex. `client`, ou l'e-mail). |
| `getPassword()` | **Hash** du mot de passe (jamais en clair). |
| `getAuthorities()` | Collection de `GrantedAuthority` (`ROLE_CLIENT`...). |
| `isEnabled()` | Compte actif ? |
| `isAccountNonLocked()` | Compte non verrouillé ? |
| `isAccountNonExpired()` | Compte non expiré ? |
| `isCredentialsNonExpired()` | Mot de passe non expiré ? |

### `UserDetailsService`

```java
public interface UserDetailsService {
    UserDetails loadUserByUsername(String username) throws UsernameNotFoundException;
}
```

Implémentations fournies : `InMemoryUserDetailsManager` (tests/POC), `JdbcUserDetailsManager`. Pour EventPro en base de données, on écrit la sienne.

### Version en mémoire (Jour 4)

```java
@Bean
@Profile("dev")
UserDetailsService users(DevUsersProperties props, PasswordEncoder encoder) {
    return new InMemoryUserDetailsManager(props.users().stream()
        .map(u -> User.withUsername(u.username())
            .password(encoder.encode(u.password()))
            .roles(u.role()).build())
        .toList());
}
```

### Version base de données (étape suivante)

```java
public class AppUserPrincipal implements UserDetails {
    private final com.eventpro.entity.User user;
    public AppUserPrincipal(com.eventpro.entity.User user) { this.user = user; }

    public Long getId() { return user.getId(); }
    @Override public String getUsername() { return user.getEmail(); }
    @Override public String getPassword() { return user.getMotDePasse(); }
    @Override public boolean isEnabled()  { return user.isActif(); }
    @Override public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole()));
    }
}

@Service
@RequiredArgsConstructor
public class AppUserDetailsService implements UserDetailsService {
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) {
        return userRepository.findByEmailIgnoreCase(email)
            .map(AppUserPrincipal::new)
            .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
    }
}
```

Règles :

- L'entité JPA **n'implémente pas** `UserDetails` : on utilise un adaptateur.
- Un seul bean `UserDetailsService` actif.
- Le rôle en base est un `enum` mappé par `@Enumerated(EnumType.STRING)`.

---

## 7.2. `AuthenticationProvider` et `DaoAuthenticationProvider`

`DaoAuthenticationProvider` est créé **automatiquement** par Spring Boot dès qu'il existe un bean `UserDetailsService` et un bean `PasswordEncoder`. Il :

1. appelle `loadUserByUsername`,
2. vérifie les états du compte (`enabled`, `locked`...),
3. compare le mot de passe avec `PasswordEncoder.matches(...)`,
4. retourne une `Authentication` authentifiée avec les authorities.

Provider personnalisé (rarement nécessaire) :

```java
@Component
class ApiKeyAuthenticationProvider implements AuthenticationProvider {
    public Authentication authenticate(Authentication a) { /* ... */ }
    public boolean supports(Class<?> type) { return ApiKeyAuthenticationToken.class.isAssignableFrom(type); }
}
```

---

## 7.3. `PasswordEncoder` et BCrypt

```java
public interface PasswordEncoder {
    String encode(CharSequence rawPassword);
    boolean matches(CharSequence rawPassword, String encodedPassword);
    default boolean upgradeEncoding(String encodedPassword) { return false; }
}
```

On **ne déchiffre jamais** un mot de passe : on hache à l'enregistrement, puis on re-hache la saisie et on compare (`matches`).

### BCrypt

```java
PasswordEncoder encoder = new BCryptPasswordEncoder();       // coût 10 par défaut
String hash = encoder.encode("Client@123");
// $2a$10$N9qo8uLOickgx2ZMRZoMye... (60 caractères)
encoder.matches("Client@123", hash);   // true
```

Structure d'un hash BCrypt :

```
$2a$10$ N9qo8uLOickgx2ZMRZoMye IjZAgcfl7p92ldGxad68LJZdL17lhWy
 │  │   └── sel (22 car.)      └── hash (31 car.)
 │  └── facteur de coût (2^10 itérations)
 └── version de l'algorithme
```

### Salage

Un **sel** (*salt*) est une valeur aléatoire ajoutée au mot de passe avant le hachage. BCrypt le génère à chaque appel et le stocke **dans le hash**.

- Deux utilisateurs avec le même mot de passe ont des hashs **différents**.
- Les *rainbow tables* (tables précalculées) deviennent inutilisables.
- Aucune colonne de sel séparée n'est nécessaire.

### Facteur de coût

Le coût `n` (`new BCryptPasswordEncoder(12)`) impose **2ⁿ** itérations : +1 de coût = temps ×2. Cela ralentit volontairement un attaquant (et le serveur). Valeur courante : **10 à 12** (viser environ 100 à 300 ms par hachage sur votre matériel). À réévaluer avec le temps.

### Comparatif des algorithmes

| Algorithme | Type | Vitesse | Sel | Résistance GPU | Usage pour mots de passe |
|---|---|---|---|---|---|
| **MD5** | Hachage générique (128 bits) | Très rapide | Non | Aucune (milliards/s) ; collisions connues | **Interdit** |
| **SHA-256** | Hachage générique | Très rapide | Non (à ajouter manuellement) | Faible | **Inadapté** seul |
| **BCrypt** | Hachage adaptatif | Lent, réglable | Intégré | Moyenne (faible mémoire) | Bon, standard historique |
| **Argon2id** | Hachage adaptatif, *memory-hard* | Lent, réglable (CPU + mémoire + parallélisme) | Intégré | **Forte** | **Recommandé** (OWASP, vainqueur PHC 2015) |

Autres encodeurs Spring : `SCryptPasswordEncoder`, `Pbkdf2PasswordEncoder`. Ne **jamais** utiliser `NoOpPasswordEncoder` (déprécié) en dehors d'un test jetable.

Argon2 dans Spring :

```java
// dépendance : org.bouncycastle:bcprov-jdk18on
PasswordEncoder encoder = Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
```

---

## 7.4. `DelegatingPasswordEncoder`

Problème : comment migrer d'un algorithme à un autre sans casser les comptes existants ?

Solution : préfixer chaque hash par l'identifiant de l'algorithme.

```
{bcrypt}$2a$10$...
{argon2@SpringSecurity_v5_8}$argon2id$...
{pbkdf2@SpringSecurity_v5_8}...
```

```java
@Bean
PasswordEncoder passwordEncoder() {
    return PasswordEncoderFactories.createDelegatingPasswordEncoder();  // encode avec bcrypt par défaut
}
```

- `encode()` utilise l'algorithme par défaut et ajoute le préfixe.
- `matches()` lit le préfixe et délègue au bon encodeur.
- `upgradeEncoding()` permet de re-hacher à la connexion si l'algorithme est dépassé.
- Un hash **sans préfixe** provoque `There is no PasswordEncoder mapped for the id "null"`.

> Pour EventPro, le brief demande un `BCryptPasswordEncoder` direct. `DelegatingPasswordEncoder` est la bonne évolution pour une application qui doit durer ; dans ce cas, les hashs en base doivent commencer par `{bcrypt}`.

---

## 7.5. Bonnes pratiques de stockage des mots de passe

1. Ne **jamais** stocker en clair ni de façon réversible (pas de chiffrement, pas de Base64).
2. Utiliser un algorithme **adaptatif** (Argon2id, BCrypt, SCrypt) ; jamais MD5/SHA-* seuls.
3. Laisser l'encodeur gérer le sel ; ne pas inventer le sien.
4. Régler le coût pour ~100–300 ms et le réviser régulièrement.
5. Hacher à **un seul endroit** (service d'inscription et de changement de mot de passe).
6. Politique de mots de passe : longueur minimale (≥ 8, idéalement 12), vérifier contre les mots de passe compromis, ne pas imposer de rotation arbitraire.
7. Ne jamais journaliser les mots de passe ni le header `Authorization`.
8. Ne jamais renvoyer le hash dans une API (DTO sans `motDePasse`, `@ToString.Exclude` avec Lombok).
9. Message d'erreur **générique** à la connexion (« identifiants invalides »).
10. Limiter les tentatives (rate limiting, verrouillage temporaire).
11. Pas de mots de passe de test dans le code de production : profil `dev` uniquement, hors dépôt si possible.
12. Prévoir la migration vers un meilleur algorithme (`DelegatingPasswordEncoder`).

---

## Sources

- Spring Security — *Password Storage* : https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html
- OWASP — *Password Storage Cheat Sheet* : https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html
- Provos & Mazières, *A Future-Adaptable Password Scheme* (BCrypt, 1999)
- RFC 9106 (Argon2)
