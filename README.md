# Spring Boot Custom Multi-Auth (Local JPA + LDAP)

Spring Boot 3 demo that authenticates users from **two sources** based on email domain:

- `@company.com` → **LDAP** (bind authentication)
- anything else → **local JPA database** (BCrypt password check)

Based on the [UserDetailsService pattern from Dan Vega's Spring Security JPA tutorial](https://github.com/danvega/jpa-security), extended with a `DomainRoutingAuthenticationProvider` that routes by username suffix.

## How it works

```
Login request
  │
  ▼
DomainRoutingAuthenticationProvider
  │
  ├── username ends with @company.com
  │     → strip domain → LdapAuthenticationProvider (BindAuthenticator)
  │
  └── anything else
        → DaoAuthenticationProvider (LocalUserDetailsService + BCrypt)
```

### Local auth (Dan Vega pattern, Boot 3)

- `LocalUser` — JPA entity
- `SecurityUser implements UserDetails` — wraps `LocalUser`, maps roles to authorities
- `LocalUserDetailsService implements UserDetailsService` — looks up users via `UserRepository`
- `DaoAuthenticationProvider` — wires the service + `BCryptPasswordEncoder`

### LDAP auth

- `BindAuthenticator` + `FilterBasedLdapUserSearch` — searches `ou=people` for `(uid={0})`, then binds with the user's password
- `LdapAuthenticationProvider` wraps the authenticator
- `AuthoritiesMapper` grants `ROLE_USER` to every LDAP user (replace with `LdapAuthoritiesPopulator` for group-based roles in production)

## Quick start

```bash
mvn spring-boot:run
```

### Test both paths

```bash
# Local (seeded at startup)
curl -u bob:localpass             http://localhost:8080/api/me
curl -u admin:adminpass           http://localhost:8080/api/me

# LDAP (embedded server, seeded from ldap-users.ldif)
curl -u john@company.com:ldappass http://localhost:8080/api/me
curl -u jane@company.com:ldappass http://localhost:8080/api/me

# Wrong passwords → 401
curl -u bob:wrong                 http://localhost:8080/api/me
curl -u john@company.com:wrong    http://localhost:8080/api/me
```

## Configuration

```yaml
spring:
  ldap:
    embedded:              # demo only — remove for production
      base-dn: dc=company,dc=com
      port: 8389
      ldif: classpath:ldap-users.ldif
    base: dc=company,dc=com # context source base for search

app:
  ldap-domain: "@company.com"   # usernames ending with this go to LDAP
```

### Switching to a real LDAP server

Comment out the `spring.ldap.embedded` block and uncomment:

```yaml
spring:
  ldap:
    urls: ldap://your-ldap-host:389
    base: dc=company,dc=com
    username: cn=admin,dc=company,dc=com
    password: your-bind-password
```

Remove the `unboundid-ldapsdk` dependency from `pom.xml`.

## Project structure

```
src/main/java/com/example/auth/
├── MultiAuthApplication.java              # entry point + seeds local users
├── config/
│   ├── DomainRoutingAuthenticationProvider.java  # routes by email domain
│   └── SecurityConfig.java                 # wires both providers
├── controller/
│   └── DemoController.java                # GET /api/me
└── local/
    ├── LocalUser.java                      # JPA entity
    ├── LocalUserRepository.java            # Spring Data JPA repo
    ├── LocalUserDetailsService.java        # UserDetailsService impl
    └── SecurityUser.java                   # UserDetails impl
```
