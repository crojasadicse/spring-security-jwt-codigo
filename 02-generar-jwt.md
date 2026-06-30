# 02-generar-el-jwt.md

# Generación del JWT

## Objetivo

Hasta este punto del proyecto ya se implementó correctamente el proceso de autenticación utilizando Spring Security.

El flujo construido permite:

* Validar el usuario contra la base de datos.
* Comparar la contraseña utilizando BCrypt.
* Obtener un objeto `Authentication` autenticado.

A partir de este momento comienza una nueva etapa del proyecto:

**Generar un JWT (JSON Web Token) a partir del usuario autenticado.**

---

# Estado actual del proyecto

Actualmente el flujo termina en el siguiente punto:

```text
Cliente

    │

POST /validar

    ▼

UsernamePasswordAuthenticationToken

    ▼

AuthenticationManager

    ▼

DaoAuthenticationProvider

    ▼

UserDetailsService

    ▼

BCryptPasswordEncoder

    ▼

Authentication
(authenticated = true)
```

En este punto Spring Security finaliza el proceso de autenticación.

Todo lo que sigue ya corresponde a la lógica del Auth Service.

---

# ¿Qué necesitamos construir?

El siguiente componente del proyecto será el **JwtProvider**.

Su responsabilidad consiste en transformar un objeto `Authentication` en un JWT firmado.

```text
Authentication

        │

        ▼

JwtProvider

        │

        ▼

JWT
```

Este JWT será enviado al cliente y será utilizado posteriormente para acceder a los recursos protegidos.

---

# Responsabilidad del JwtProvider

El JwtProvider será el componente encargado de trabajar exclusivamente con JWT.

No tendrá conocimiento de:

* Base de datos
* Repositorios
* UserDetailsService
* AuthenticationManager
* Controllers

Su única responsabilidad será administrar el ciclo de vida del token.

Inicialmente implementará los siguientes métodos:

```text
JwtProvider

│

├── generateToken(Authentication)

├── validateToken(String)

├── extractUsername(String)

├── extractClaims(String)

├── extractExpiration(String)

└── isExpired(String)
```

En esta etapa solamente se implementará el primer método.

---

# ¿Por qué recibe un Authentication?

El Authentication ya contiene toda la información del usuario autenticado.

Después del proceso de autenticación realizado por Spring Security, este objeto contiene:

```text
principal

↓

UserDetails

↓

username

roles

authorities

authenticated = true
```

Por esta razón no es necesario volver a consultar la base de datos.

Toda la información requerida para construir el JWT ya se encuentra disponible.

---

# Primer paso: Analizar el Authentication

Antes de generar el JWT es importante conocer exactamente qué información contiene el objeto Authentication.

Dentro del JwtProvider se recomienda realizar inicialmente la siguiente inspección.

```java
System.out.println(authentication.getName());

System.out.println(authentication.getPrincipal());

System.out.println(authentication.getAuthorities());

System.out.println(authentication.isAuthenticated());
```

El resultado esperado será similar a:

```text
authentication.getName()

admin

authentication.isAuthenticated()

true

authentication.getAuthorities()

ROLE_ADMIN
```

---

# Recuperando el UserDetails

El principal del Authentication corresponde al usuario autenticado.

```java
UserDetails user =
        (UserDetails) authentication.getPrincipal();
```

Desde este objeto es posible obtener:

```java
user.getUsername();

user.getAuthorities();

user.getPassword();
```

Es importante destacar que el password almacenado corresponde al hash de BCrypt y **no será incluido dentro del JWT**.

---

# Información que contendrá el JWT

Inicialmente el token será construido con la menor cantidad posible de información.

El Payload contendrá únicamente:

```json
{
  "sub":"admin123"
}
```

Posteriormente se agregarán nuevos Claims como:

* issuer
* expiration
* issuedAt
* roles

Esto permitirá comprender gradualmente la estructura del token.

---

# Estructura del JWT

Todo JWT está compuesto por tres partes.

```text
Header

Payload

Signature
```

La librería JJWT generará automáticamente el Header.

Inicialmente tendrá una estructura similar a:

```json
{
  "alg":"HS256",
  "typ":"JWT"
}
```

---

# Configuración requerida

Antes de generar el token se debe definir la configuración del JWT.

En el archivo `application.yml` se registrarán las siguientes propiedades.

```yaml
jwt:
  secret: 1234567890123456789012345678901234567890123456789012345678901234
  expiration: 3600000
  issuer: security-filters
```

Estas propiedades serán utilizadas posteriormente por el JwtProvider.

---

# Flujo de generación del JWT

El flujo que se construirá será el siguiente.

```text
Cliente

    │

POST /validar

    ▼

AuthenticationManager

    ▼

DaoAuthenticationProvider

    ▼

Authentication

    │

    │ generateToken(authentication)

    ▼

JwtProvider

    ▼

JWT

    ▼

Controller

    ▼

Cliente
```

---

# Roadmap del JwtProvider

La implementación será realizada de manera incremental.

## Paso 1

Implementar:

```java
generateToken(Authentication authentication)
```

Objetivo:

Generar el primer JWT válido.

---

## Paso 2

Modificar el Controller.

En lugar de retornar un mensaje de autenticación correcta, retornará el JWT generado.

---

## Paso 3

Copiar el JWT obtenido.

Analizar su contenido utilizando herramientas como jwt.io.

Verificar:

* Header
* Payload
* Signature

---

## Paso 4

Agregar nuevos Claims.

El JWT evolucionará hasta contener:

```json
{
    "sub":"admin123",
    "roles":[
        "ROLE_ADMIN"
    ],
    "iss":"security-filters",
    "iat":"fecha emisión",
    "exp":"fecha expiración"
}
```

---

## Paso 5

Implementar la lectura del token.

Se incorporarán los siguientes métodos.

```java
extractUsername()

extractClaims()

extractExpiration()

isExpired()

validateToken()
```

---

## Paso 6

Crear el JwtAuthenticationFilter.

Este componente será responsable de validar el JWT recibido en cada petición HTTP.

---

# Arquitectura objetivo

```text
                    LOGIN

Cliente

    │

POST /validar

    ▼

AuthenticationManager

    ▼

DaoAuthenticationProvider

    ▼

Authentication

    ▼

JwtProvider

    ▼

JWT

    ▼

Cliente

══════════════════════════════════════════════

PETICIONES POSTERIORES

Cliente

Authorization: Bearer JWT

    ▼

JwtAuthenticationFilter

    ▼

JwtProvider

    ▼

Authentication

    ▼

SecurityContextHolder

    ▼

Controller
```

---

# Estado del proyecto

Al finalizar esta etapa se espera contar con:

* Authentication completamente funcional.
* JwtProvider implementado.
* Primer JWT generado correctamente.
* Controller retornando el Access Token.
* Comprensión completa de la estructura Header, Payload y Signature.

La siguiente etapa consistirá en validar dicho JWT mediante un `JwtAuthenticationFilter`, reconstruyendo el objeto `Authentication` para proteger los recursos de la aplicación sin necesidad de volver a consultar usuario y contraseña.
