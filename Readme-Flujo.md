# Flujo de Trabajo Realizado - security-filters

## 1. Objetivo general
Documentar y validar el flujo de autenticacion en Spring Security con usuario/clave desde base de datos, incluyendo endpoints de prueba y ajustes de configuracion.

## 2. Cambios aplicados en el proyecto

### 2.1 Endpoints y pruebas HTTP
Se actualizo el archivo `api.http` con los endpoints reales de los controllers:

- GET /health
- POST /validar

Referencias:
- `src/main/java/com/think/security_filters/controller/HealthController.java`
- `src/main/java/com/think/security_filters/controller/ValidarController.java`

### 2.2 Stack del proyecto (alineado al skill base, sin modificar el skill)
Se ajusto `pom.xml` para incluir dependencias del Technology Stack que se estaba usando en el proyecto:

- spring-boot-starter-actuator
- spring-boot-starter-security
- spring-boot-starter-web
- spring-boot-starter-data-jpa
- spring-boot-starter-validation
- postgresql
- lombok
- spring-boot-starter-test
- mockito-core

Versiones vigentes en proyecto:
- Java 21
- Spring Boot 4.1.0

## 3. Flujo de autenticacion implementado

### 3.1 Configuracion de seguridad
En `src/main/java/com/think/security_filters/config/SecurityConfig.java` se definio:

- SecurityFilterChain
- PasswordEncoder con BCrypt
- AuthenticationProvider tipo DaoAuthenticationProvider
- AuthenticationManager obtenido desde AuthenticationConfiguration

Reglas de acceso actuales:
- /health permitido sin autenticacion
- /validar/** permitido sin autenticacion
- Cualquier otra ruta requiere autenticacion

Nota:
- httpBasic esta deshabilitado; la autenticacion en /validar se dispara manualmente desde controller usando AuthenticationManager.

### 3.2 Servicio de usuarios desde base de datos
En `src/main/java/com/think/security_filters/service/impl/DatabaseUserDetailsService.java`:

- Se busca usuario por username
- Se cargan roles desde tabla relacionada
- Se construye UserDetails con username, password (hash de BD) y roles

Correccion importante realizada:
- Se elimino la comparacion incorrecta de password que re-encodeaba el raw password antes de matches.
- Se dejo el enfoque correcto para Spring Security: comparacion raw vs hash a traves de AuthenticationProvider + PasswordEncoder.

### 3.3 Endpoint de validacion manual
En `src/main/java/com/think/security_filters/controller/ValidarController.java`:

- Se recibe Credentials (username/password)
- Se crea UsernamePasswordAuthenticationToken
- Se autentica con authenticationManager.authenticate(...)
- Si autentica, se setea en SecurityContextHolder

Adicional:
- Se imprimen providers registrados para diagnostico.

## 4. Error detectado y solucionado

### 4.1 Error con Authentication en controller
Problema:
- Se reportaba error sobre Authentication.

Causa:
- Faltaba el import de Authentication.

Solucion:
- Import agregado:
  - org.springframework.security.core.Authentication

## 5. Endpoint de prueba

### 5.1 Health
Request:
- GET http://localhost:8080/health

Resultado esperado:
- 200 OK con texto "OK"

### 5.2 Validar credenciales
Request:
- POST http://localhost:8080/validar
- Body JSON:
  {
    "username": "admin123",
    "password": "admin123"
  }

Resultado esperado:
- Si credenciales validas: autenticacion exitosa en AuthenticationManager
- Si invalidas: excepcion de autenticacion (por provider)

## 6. Aprendizajes clave

1. Con BCrypt, nunca se compara hash-vs-hash generado de nuevo.
2. La forma correcta es passwordEncoder.matches(rawPassword, encodedPassword), normalmente delegada al DaoAuthenticationProvider.
3. Que exista dependencia en pom no evita errores de compilacion por imports faltantes.
4. Mantener autenticacion en AuthenticationManager reduce logica sensible en controllers.

## 7. Estado actual

- Endpoints documentados en `api.http`
- Flujo de autenticacion funcionalmente encaminado con AuthenticationManager
- Seguridad configurada con DaoAuthenticationProvider + BCrypt
- Base para evolucionar a JWT o sesiones segun necesidad


# 8. Flujo interno de Spring Security

Hasta este punto el proyecto implementa correctamente el flujo de autenticación utilizando Spring Security, `AuthenticationManager`, `DaoAuthenticationProvider` y `UserDetailsService`.

El proceso implementado corresponde al mecanismo estándar utilizado por Spring Security para autenticación basada en usuario y contraseña.

## 8.1 Creación del Authentication inicial

El controlador recibe las credenciales enviadas por el cliente.

```java
Authentication authenticationRequest =
        new UsernamePasswordAuthenticationToken(
                credentials.username(),
                credentials.password());
```

En este momento **el usuario aún no está autenticado**.

El objeto únicamente encapsula las credenciales recibidas.

Estado del objeto:

```
principal      = username
credentials    = password
authorities    = []
authenticated  = false
```

Este objeto es solamente una solicitud de autenticación.

---

## 8.2 Inicio del proceso de autenticación

El siguiente paso consiste en delegar la autenticación al `AuthenticationManager`.

```java
Authentication authentication =
        authenticationManager.authenticate(
                authenticationRequest);
```

A partir de este momento Spring Security toma el control del proceso.

El controlador ya no participa en la validación de usuarios ni de contraseñas.

---

## 8.3 Rol del AuthenticationManager

El `AuthenticationManager` actúa como coordinador.

Su responsabilidad consiste en localizar un `AuthenticationProvider` capaz de autenticar el tipo de `Authentication` recibido.

En este proyecto existe un único provider registrado:

```java
@Bean
AuthenticationProvider authenticationProvider(
        UserDetailsService userDetailsService,
        PasswordEncoder passwordEncoder) {

    DaoAuthenticationProvider provider =
            new DaoAuthenticationProvider(userDetailsService);

    provider.setPasswordEncoder(passwordEncoder);

    return provider;
}
```

Este Bean se crea únicamente durante el arranque de Spring Boot.

No se crea durante cada autenticación.

---

## 8.4 Rol del DaoAuthenticationProvider

El `DaoAuthenticationProvider` es el componente encargado de realizar la autenticación.

Internamente ejecuta las siguientes acciones:

1. Obtiene el username desde el Authentication recibido.
2. Invoca al UserDetailsService.
3. Recupera el usuario desde la base de datos.
4. Compara la contraseña utilizando PasswordEncoder.
5. Si la autenticación es correcta genera un nuevo Authentication autenticado.

El controlador nunca invoca directamente el PasswordEncoder.

Toda esta responsabilidad pertenece al AuthenticationProvider.

---

## 8.5 Ejecución del UserDetailsService

El AuthenticationProvider ejecuta automáticamente:

```java
userDetailsService.loadUserByUsername(username);
```

Este método consulta la base de datos y construye un objeto `UserDetails` que contiene:

* username
* password encriptado
* roles
* authorities
* estado de la cuenta

Es importante notar que el controlador **no debe llamar nuevamente a este método**, ya que Spring Security lo hace internamente.

---

## 8.6 Validación de la contraseña

Una vez obtenido el usuario, el AuthenticationProvider utiliza el PasswordEncoder configurado.

Conceptualmente realiza una operación similar a:

```java
passwordEncoder.matches(
        rawPassword,
        encodedPassword);
```

Donde:

* rawPassword corresponde al password recibido desde el cliente.
* encodedPassword corresponde al hash almacenado en la base de datos.

Nunca se compara hash contra hash.

---

## 8.7 Creación del Authentication autenticado

Si la validación es correcta, Spring Security crea automáticamente un nuevo objeto Authentication.

Este nuevo objeto contiene:

```
principal      = UserDetails
credentials    = null
authorities    = Roles del usuario
authenticated  = true
```

Es importante destacar que **este objeto no es el mismo que fue enviado inicialmente al AuthenticationManager**.

El Authentication inicial representa una solicitud de autenticación.

El Authentication retornado representa un usuario autenticado.

---

## 8.8 Retorno al Controller

Finalmente el Authentication autenticado es devuelto al controlador.

```java
Authentication authentication =
        authenticationManager.authenticate(authenticationRequest);
```

A partir de este momento el controlador puede:

* generar un JWT;
* almacenar la autenticación en el SecurityContext;
* retornar información del usuario autenticado;
* iniciar una sesión (si la aplicación utiliza sesiones).

En el estado actual del proyecto la autenticación ya se encuentra validada correctamente mediante Spring Security.

La siguiente etapa consistirá en reemplazar este flujo por un mecanismo basado en JWT, donde el Authentication autenticado será utilizado para generar el token que posteriormente será enviado al cliente.

---

# 9. Arquitectura del flujo implementado

```
Cliente

    │

POST /validar

    │

    ▼

ValidarController

    │

    ▼

UsernamePasswordAuthenticationToken
(authenticated = false)

    │

    ▼

AuthenticationManager

    │

    ▼

DaoAuthenticationProvider

    │

    ├───────────────┐

    ▼               ▼

UserDetailsService   BCryptPasswordEncoder

    │               │

    ▼               │

Base de Datos       │

    │               │

    └───────────────┘

            │

            ▼

Nuevo Authentication
(authenticated = true)

            │

            ▼

AuthenticationManager

            │

            ▼

Controller
```

## Estado actual

El flujo de autenticación implementado funciona correctamente y sigue la arquitectura estándar definida por Spring Security.

Actualmente el proyecto ya cuenta con:

* SecurityFilterChain configurado.
* AuthenticationManager funcional.
* DaoAuthenticationProvider registrado como Bean.
* BCryptPasswordEncoder configurado.
* UserDetailsService conectado a base de datos.
* Autenticación de usuario mediante AuthenticationManager.
* Construcción automática del Authentication autenticado.

La siguiente evolución del proyecto será incorporar un proveedor de JWT para emitir un token firmado utilizando el Authentication autenticado retornado por Spring Security.
