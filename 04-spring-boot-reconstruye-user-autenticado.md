Excelente. Ya terminamos la mitad del camino.

Hasta ahora sabemos crear un JWT.

Ahora aprenderemos el proceso inverso:

¿Cómo toma Spring Security un JWT y reconstruye el usuario autenticado?

Antes de construir el filtro, debemos aprender a leer el token.

¿Dónde estamos?

Ya tenemos esto:

Authentication
        │
        ▼
JwtProvider.generateToken()
        │
        ▼
JWT

Ahora construiremos esto:
```
JWT
        │
        ▼
JwtProvider
        │
        ▼
Claims
        │
        ▼
Username
```
Roles

Expiration

Issuer


----
¿Por qué?

Porque más adelante el JwtAuthenticationFilter hará exactamente esto.

```
Authorization Header
        │
Bearer eyJ...
        ▼
extractUsername()
        ▼
validateToken()
        ▼
Nuevo Authentication
        ▼
SecurityContextHolder
```

Observa que el filtro no sabe leer JWT.

Quien sabe hacerlo es el JwtProvider.

----

### **Evolución del JwtProvider**

Actualmente tienes:
```
public interface JwtProvider {

    String generateToken(Authentication authentication);

}
```

Ahora agregaremos:
```
public interface JwtProvider {

    String generateToken(Authentication authentication);

    String extractUsername(String token);

    Claims extractClaims(String token);

    Date extractExpiration(String token);

    boolean isExpired(String token);

    boolean validateToken(String token);

}
```


Observa que estamos construyendo un servicio completo.

----
### **El corazón del JwtProvider**

Todo gira alrededor de un único método.

extractClaims()

¿Por qué?

Porque todos los demás métodos utilizan los Claims.

La arquitectura será:
```
JWT
↓
extractClaims()
↓
Claims
↓
Username
↓
Expiration
↓
Roles
``` 
----

### **¿Qué son los Claims?**

Cuando generamos el JWT obtuvimos algo parecido a esto.
```
{
   "sub":"admin",
   "iss":"security-filters",
   "iat":1751360000,
   "exp":1751363600,
   "roles":[
      "ROLE_ADMIN"
   ]
}
```
Todo eso son Claims.

Podemos imaginarlos como un Map.
```
Claims
↓
sub
↓
admin
──────────────
iss
↓
security-filters
──────────────
roles
↓
ROLE_ADMIN
```
----


### **Primer método**

Aquí aparece otra clase importante.
```
Jwts.parser()
```
Mientras
```
Jwts.builder()
```
construye,
```
Jwts.parser()
```
lee.

----

### **Implementación**
```
@Override
public Claims extractClaims(String token) {

    return Jwts.parser()

            .verifyWith(getSigningKey())

            .build()

            .parseSignedClaims(token)

            .getPayload();

}
```


----

¿Qué hace cada línea?
```
1. Jwts.parser()
```
Crea el lector.

---
```
2.verifyWith(getSigningKey())
```
Le dice:

"La firma debe validarse utilizando esta SecretKey."

Si la firma no coincide...

Lanza una excepción.

---
```
3.build()
```
Construye el parser.

---
```
4.parseSignedClaims(token)
```
Hace tres cosas automáticamente.
```
JWT
↓
Validar Firma
↓
Validar formato
↓
Leer Payload
```
---
```
5.getPayload()
```
Devuelve los Claims.
--- 

Arquitectura
```
JWT
↓
Parser
↓
Firma válida
↓
Claims
```
----
Probarlo

Haz una prueba.

```
Claims claims = extractClaims(token);
System.out.println(claims);
```
Obtendrás algo parecido a
```
{sub=admin,
 iss=security-filters,
 exp=...
 iat=...
 roles=[ROLE_ADMIN]}
```
----
### **Segundo método**

Ahora obtener el username es muy sencillo.
```
@Override
public String extractUsername(String token) {

    return extractClaims(token)

            .getSubject();

}
```
Observa que ya no usamos parser otra vez.

Todo reutiliza

extractClaims()

### **Tercer método**
```
@Override
public Date extractExpiration(String token) {
    return extractClaims(token)
            .getExpiration();
}
```
---
### **Cuarto método**
```
@Override
public boolean isExpired(String token) {
    return extractExpiration(token)
            .before(new Date());

}
```

Muy elegante.

---

### **Quinto método**

Ahora validar un JWT ya es muy fácil.

```
@Override
public boolean validateToken(String token) {
    return !isExpired(token);
}
```
Más adelante lo mejoraremos.

Arquitectura completa
```
                        JWT
                         │
                         ▼
                 extractClaims()
                         │
          ┌──────────────┼───────────────┐
          ▼              ▼               ▼
 extractUsername()  extractExpiration()  Roles
          │              │
          ▼              ▼
validateToken()   isExpired()
          │
          ▼
```

JwtAuthenticationFilter

Lo más importante de esta etapa

Fíjate que todavía no existe el JwtAuthenticationFilter.

Sin embargo, ya construimos toda la lógica que necesitará:

Leer el JWT.

Verificar la firma.

Obtener el usuario (sub).

Obtener la fecha de expiración.

Detectar si el token está vencido.

Eso significa que el filtro no tendrá que implementar lógica criptográfica; simplemente llamará a estos métodos.

La siguiente etapa

La siguiente clase que construiremos será, probablemente, la más interesante de todo el proyecto:

JwtAuthenticationFilter

Porque allí verás cómo Spring Security toma un simple Bearer eyJhb..., utiliza el JwtProvider para leer el token, reconstruye un nuevo Authentication y finalmente lo coloca en el SecurityContextHolder, haciendo que cualquier @Controller crea que el usuario ya está autenticado. Ahí se completa el ciclo entre generar un JWT y volver a convertirlo en un objeto Authentication.
