La siguiente evolución

En el próximo paso modificaremos este método para incorporar:

Jwts.builder()

.subject(...)

.issuer(...)

.issuedAt(...)

.expiration(...)

.claim("roles", ...)

.signWith(...)

.compact();

Y te explicaré qué significa cada Claim, por qué existe y cómo Spring Security lo utilizará más adelante cuando construyamos el JwtAuthenticationFilter.

Ese es el momento donde empezarás a ver la conexión entre el JWT y la reconstrucción del Authentication en cada petición protegida.


---------------------------------------------------


### **Paso 1. Agregar el Issuer**

¿Qué es el Issuer?

Es el emisor del token.

En otras palabras:

¿Quién creó este JWT?

Por ejemplo:

security-filters

o

auth-service

o

keycloak
Código
.issuer(properties.issuer())

Ahora el Builder queda

return Jwts.builder()

        .subject(user.getUsername())

        .issuer(properties.issuer())

        .signWith(getSigningKey())

        .compact();

----------------------------------------------------------------
### **Paso 2. Agregar la fecha de emisión**

Todo JWT debe indicar cuándo fue generado.

Date issuedAt = new Date();

Luego

.issuedAt(issuedAt)

Queda

return Jwts.builder()

        .subject(user.getUsername())

        .issuer(properties.issuer())

        .issuedAt(new Date())

        .signWith(getSigningKey())

        .compact();

-----------------------------------------------------------
### **Paso 3. Agregar expiración**

Ahora debemos indicar cuándo dejará de ser válido.

Tenemos

jwt:
  expiration: 3600000

que significa

3600000 ms

↓

1 hora
Código
Date now = new Date();

Date expiration =
        new Date(
                now.getTime() + properties.expiration());

Luego

.expiration(expiration)

El método queda

Date now = new Date();

Date expiration =
        new Date(
                now.getTime()
                        + properties.expiration());

return Jwts.builder()

        .subject(user.getUsername())

        .issuer(properties.issuer())

        .issuedAt(now)

        .expiration(expiration)

        .signWith(getSigningKey())

        .compact();

```Payload
{
    "sub":"admin",
    "iss":"security-filters",
    "iat":1751360000,
    "exp":1751363600
}
```

--------------------------------------------------

### **Paso 4. Agregar Roles**

Hasta ahora el JWT no sabe qué permisos tiene el usuario.

Pero el Authentication sí.

authentication.getAuthorities()

Por ejemplo

ROLE_ADMIN

ROLE_USER

Debemos convertirlos a una lista.

List<String> roles =
        authentication
                .getAuthorities()

                .stream()

                .map(GrantedAuthority::getAuthority)

                .toList();

Obtendremos
```
[
 ROLE_ADMIN,
 ROLE_USER
]
``` 

--------------------------------------


### **Paso 5. Crear un Claim**

JJWT permite agregar Claims personalizados.

.claim("roles", roles)

Ahora el Builder queda

return Jwts.builder()

        .subject(user.getUsername())

        .issuer(properties.issuer())

        .issuedAt(now)

        .expiration(expiration)

        .claim("roles", roles)

        .signWith(getSigningKey())

        .compact();
Payload

Ahora sí.

```
{
    "sub":"admin",
    "iss":"security-filters",
    "iat":1751360000,
    "exp":1751363600,
    "roles":[
        "ROLE_ADMIN",
        "ROLE_USER"
    ]
}
```

¿Qué hace claim()?

Internamente hace

Payload
↓
Agregar
↓
roles
↓

[
 ROLE_ADMIN
]

Puedes agregar cualquier información.
```
Por ejemplo

.claim("empresa","MCSV")

o

.claim("country","PE")

o

.claim("department","TI")
```

----


### **JWT completo**

Nuestro método ya queda bastante profesional.

@Override
public String generateToken(
        Authentication authentication) {

    UserDetails user =
            (UserDetails) authentication.getPrincipal();

    Date now = new Date();

    Date expiration =
            new Date(
                    now.getTime()
                            + properties.expiration());

    List<String> roles =
            authentication.getAuthorities()

                    .stream()

                    .map(GrantedAuthority::getAuthority)

                    .toList();

    return Jwts.builder()

            .subject(user.getUsername())

            .issuer(properties.issuer())

            .issuedAt(now)

            .expiration(expiration)

            .claim("roles", roles)

            .signWith(getSigningKey())

            .compact();

}