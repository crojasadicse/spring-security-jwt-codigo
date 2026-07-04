Excelente. Si ya lograste generar un JWT, acabas de terminar la fase de emisión del token. Ahora comenzaremos la segunda mitad del proyecto:

Convertir nuevamente un JWT en un Authentication.

Esta es, en realidad, la parte más importante de un Resource Server.

¿Dónde estamos?

Hasta ahora tenemos este flujo:
```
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
JwtProvider.generateToken()
    ▼
JWT
    ▼
Cliente
```
Ahora construiremos el camino inverso.

Nuevo objetivo

El cliente ahora enviará:

GET /clientes

Authorization: Bearer eyJhbGc...

Nuestro sistema debe responder:
```
Bearer Token
        │
        ▼
JwtProvider
        │
        ▼
Claims
        │
        ▼
Authentication
        │
        ▼
SecurityContextHolder
        │
        ▼
Controller
```
Pero antes del filtro necesitamos aprender a leer el JWT.
Ahora sí: el siguiente paso natural

Con esto ya estamos listos para construir la clase más importante de la parte de autorización:

JwtAuthenticationFilter

Ese filtro hará exactamente esto:
```
Petición HTTP
   │
   ▼
Authorization: Bearer eyJ...
   │
   ▼
extraer token
   │
   ▼
jwtProvider.extractUsername(token)
   │
   ▼
jwtProvider.validateToken(token)
   │
   ▼
crear Authentication
   │
   ▼
SecurityContextHolder
   │
   ▼
Controller protegido
```

Mi recomendación

El siguiente paso ya no es teoría: 

construyamos el ***JwtAuthenticationFilter*** completo, con:
```
- lectura del header Authorization
- extracción del Bearer token
- validación del token con JwtProvider
- carga del usuario con UserDetailsService
- creación del UsernamePasswordAuthenticationToken
- inserción en SecurityContextHolder
- registro del filtro dentro del SecurityFilterChain
```
Si quieres, en el siguiente mensaje te genero todo el código del **JwtAuthenticationFilter** paso a paso, igual que venimos haciendo, explicando qué ocurre en cada línea y cómo se conecta con Spring Security.

---
Perfecto. Empezamos con la pieza clave del flujo JWT en Spring Security:

### **JwtAuthenticationFilter**

Esta clase será la responsable de interceptar cada petición HTTP, buscar el token JWT en el header Authorization, validarlo y, si es correcto, reconstruir el Authentication dentro del contexto de Spring Security.

### **1. ¿Qué problema resuelve el filtro?**

Hasta ahora tu login hace esto:
```
POST /validar
   │
   ▼
AuthenticationManager
   │
   ▼
Authentication autenticado
   │
   ▼
JwtProvider.generateToken()
   │
   ▼
JWT
```
Eso resuelve el login.

Pero luego, cuando el cliente llama a un endpoint protegido:
```
GET /clientes
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```
Spring Security no sabe automáticamente quién es el usuario solo por recibir ese token.

Necesitamos un filtro que haga esto:
```
Petición HTTP
   │
   ▼
Authorization: Bearer eyJ...
   │
   ▼
JwtAuthenticationFilter
   │
   ├─ extrae el token
   ├─ valida el token
   ├─ obtiene el username
   ├─ carga el UserDetails
   ├─ crea Authentication
   └─ lo registra en SecurityContextHolder
   ▼
Controller protegido
```
### **2. ¿Qué tipo de filtro usamos?**

Usaremos:

```
OncePerRequestFilter
```
¿Por qué?

Porque queremos que el filtro se ejecute una sola vez por petición.

No queremos que Spring lo dispare varias veces dentro del mismo request.

### **3. Estructura inicial**

JwtAuthenticationFilter.java
```
package com.demo.security.jwt;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.security.web.filter.OncePerRequestFilter;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtProvider jwtProvider;

    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        filterChain.doFilter(request, response);
    }
}
```
Por ahora no hace nada, solo deja pasar la petición.

### **4. ¿Qué dependencias necesita?**

El filtro necesita dos cosas:

```
a) JwtProvider
```
Para:

extraer el username
validar el token
```
b) UserDetailsService
```
Para:

volver a cargar el usuario real desde la base de datos
reconstruir el UserDetails

### **5. Primer paso real: leer el header Authorization**

Dentro de :
```
doFilterInternal()
```
lo primero será leer el header.
```
String authHeader = request.getHeader("Authorization");
```
¿Qué esperamos recibir?

Algo así:

Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
### **6. Validar si el header existe y empieza con Bearer**

No todas las peticiones traerán JWT.

Por ejemplo:
```
/login
/swagger
/actuator
/public
```
Entonces primero validamos:
```
if (authHeader == null || !authHeader.startsWith("Bearer ")) {
    filterChain.doFilter(request, response);
    return;
}
```
¿Qué hace esto?

Si no existe token, no rompe la petición.

Simplemente deja continuar el flujo.

Esto es importante porque no todas las rutas requieren autenticación.

### **7. Extraer el token**

Si el header sí existe, entonces quitamos el prefijo "Bearer ".
```
String token = authHeader.substring(7);
```
¿Por qué 7?

Porque "Bearer " tiene 7 caracteres:
```
B e a r e r [espacio]
1 2 3 4 5 6 7
```
### **8. Obtener el username desde el token**

Ahora usamos el JwtProvider.
```
String username = jwtProvider.extractUsername(token);
```
Recuerda que esto internamente hace:
```
token
  │
  ▼
extractClaims()
  │
  ▼
getSubject()
```
y el sub del token era el username.

### **9. Verificar si ya existe autenticación en el contexto**

Antes de autenticar, debemos revisar si Spring Security ya tiene un usuario cargado.
```
if (username != null
        && SecurityContextHolder.getContext().getAuthentication() == null) {
}
```
¿Por qué esta validación?

Porque si el usuario ya está autenticado en el contexto, no queremos reconstruirlo otra vez.

Es una protección importante para no sobreescribir autenticaciones ya existentes.

### **10. Cargar el usuario desde UserDetailsService**

Si el token trae username y el contexto aún está vacío, ahora cargamos el usuario.
```
UserDetails userDetails =
        userDetailsService.loadUserByUsername(username);
```
¿Por qué volver a cargarlo desde BD?

Porque el token solo trae datos mínimos como:
```
username
roles
issuer
expiration
```
Pero para reconstruir un Authentication completo, normalmente Spring vuelve a apoyarse en UserDetails.

### **11. Validar el token**

Ahora sí:
```
if (jwtProvider.validateToken(token)) {

}
```
Si el token:
```
tiene firma válida
no está vencido
tiene el issuer correcto
```
entonces podemos autenticar al usuario.

### **12. Crear el Authentication**

Aquí ocurre la magia.
```
UsernamePasswordAuthenticationToken authentication =
        new UsernamePasswordAuthenticationToken(
                userDetails,
                null,
                userDetails.getAuthorities()
        );
```
¿Qué significa este constructor?

Estamos creando un nuevo objeto Authentication para Spring Security.

Pero esta vez no a partir de username/password, sino a partir de un JWT ya validado.
```
Parámetros
principal
userDetails
credentials
null
```
Porque ya no estamos validando contraseña.

authorities
```
userDetails.getAuthorities()
```
Para que Spring sepa qué roles tiene el usuario.

### **13. Asociar detalles del request**
```
authentication.setDetails(
        new WebAuthenticationDetailsSource().buildDetails(request)
);
```
Esto agrega información del request al Authentication, por ejemplo:
```
IP
Session ID
detalles del request
```
No es obligatorio, pero es buena práctica.

### **14. Guardar el Authentication en el contexto**

Ahora sí le decimos a Spring Security:

“Este usuario ya está autenticado para esta petición”.
```
SecurityContextHolder.getContext()
        .setAuthentication(authentication);
```
A partir de este momento, cualquier controller protegido puede hacer cosas como:
```
Authentication authentication
```
o
```
@AuthenticationPrincipal
```
y Spring ya sabrá quién es el usuario.

### **15. Dejar continuar la petición**

Al final del filtro:

filterChain.doFilter(request, response);

Esto permite que la petición siga hacia el siguiente filtro o hacia el controller.

### **16. Código completo del filtro**

Te lo dejo completo y limpio:
```
package com.demo.security.jwt;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.security.web.filter.OncePerRequestFilter;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtProvider jwtProvider;
    private final UserDetailsService userDetailsService;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);

        String username = jwtProvider.extractUsername(token);

        if (username != null
                && SecurityContextHolder.getContext().getAuthentication() == null) {

            UserDetails userDetails =
                    userDetailsService.loadUserByUsername(username);

            if (jwtProvider.validateToken(token)) {

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                userDetails,
                                null,
                                userDetails.getAuthorities()
                        );

                authentication.setDetails(
                        new WebAuthenticationDetailsSource()
                                .buildDetails(request)
                );

                SecurityContextHolder.getContext()
                        .setAuthentication(authentication);
            }
        }

        filterChain.doFilter(request, response);
    }
}
```
### **17. Flujo completo del filtro**
```
Petición HTTP
   │
   ▼
leer Authorization
   │
   ├─ si no existe → continuar
   │
   ▼
quitar "Bearer "
   │
   ▼
extraer username desde JWT
   │
   ▼
si el contexto no tiene Authentication
   │
   ▼
cargar UserDetails
   │
   ▼
validar token
   │
   ▼
crear UsernamePasswordAuthenticationToken
   │
   ▼
guardar en SecurityContextHolder
   │
   ▼
continuar request
```
### **18. Lo que falta todavía**

Aunque ya construimos el filtro, todavía no se ejecutará si no lo registramos dentro del SecurityFilterChain.

Ese es el siguiente paso y es muy importante porque ahí definiremos:
```
qué rutas son públicas (/validar)
qué rutas requieren JWT
en qué lugar del chain se ejecuta JwtAuthenticationFilter
Siguiente paso recomendado
```
Ahora te propongo seguir con el registro del filtro en SecurityConfig, es decir:
```
inyectar JwtAuthenticationFilter
declarar rutas públicas y protegidas
desactivar sesión (STATELESS)
registrar el filtro antes de UsernamePasswordAuthenticationFilter
```
Si quieres, en el siguiente mensaje te genero el SecurityConfig completo con JWT, integrando todo lo que ya construimos:
```
AuthenticationManager
DaoAuthenticationProvider
PasswordEncoder
JwtAuthenticationFilter
endpoints públicos y protegidos
```


### **continamos ........**


### **1. ¿Qué hace el SecurityFilterChain en este escenario?**

Es el bean que define:
```
qué rutas son públicas
qué rutas requieren autenticación
qué tipo de autenticación usa la aplicación
en qué orden se ejecutan los filtros
dónde insertar nuestro JwtAuthenticationFilter
```
Podemos verlo así:
```
Petición HTTP
   │
   ▼
DelegatingFilterProxy
   │
   ▼
FilterChainProxy
   │
   ▼
SecurityFilterChain
   │
   ├─ JwtAuthenticationFilter
   ├─ UsernamePasswordAuthenticationFilter
   ├─ AuthorizationFilter
   └─ ...
   ▼
Controller
```
### **2. Lo primero: la aplicación ya no usará sesión**

Con JWT, el servidor no guarda sesión.

Cada request debe traer su token.

Por eso debemos configurar:
```
.sessionManagement(session ->
        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
```
¿Qué significa STATELESS?

Significa:

no crear HttpSession
no guardar autenticación en sesión de servidor
cada request se autentica con su propio JWT

Es el comportamiento correcto para APIs REST con JWT.

### **3. ¿Qué rutas serán públicas?**

Tu endpoint de login, por ejemplo:

/validar

debe quedar accesible sin token.

Entonces:
```
.authorizeHttpRequests(auth -> auth
        .requestMatchers("/validar").permitAll()
        .anyRequest().authenticated()
)
```
¿Qué significa esto?
/validar

No requiere JWT.

anyRequest().authenticated()

Todo lo demás sí requiere autenticación.

### **4. ¿Dónde registramos el JwtAuthenticationFilter?**

Aquí está la parte más importante.
```
.addFilterBefore(jwtAuthenticationFilter,
        UsernamePasswordAuthenticationFilter.class)
```
¿Por qué “antes de UsernamePasswordAuthenticationFilter”?

Porque queremos que el JWT se procese antes de que Spring llegue al filtro clásico de username/password.

Flujo deseado:
```
Request con Authorization: Bearer xxx
   │
   ▼
JwtAuthenticationFilter
   │
   ▼
si token válido → setAuthentication(...)
   │
   ▼
Spring Security ya ve al usuario autenticado
```
Si el JWT ya autenticó al usuario, Spring no necesita hacer login por formulario ni procesar credenciales otra vez.

### **5. ¿Qué más necesita el chain?**

Tu DaoAuthenticationProvider, porque lo usarás en el login cuando llames a:
```
authenticationManager.authenticate(...)
```
Entonces el chain también debe conocer el provider:

```
.authenticationProvider(authenticationProvider)
```
### **6. Código completo del SecurityConfig**

Te lo dejo ya armado para JWT.

SecurityConfig.java
```
package com.demo.security.config;

import com.demo.security.jwt.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final AuthenticationProvider authenticationProvider;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        return http
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/validar").permitAll()
                        .anyRequest().authenticated()
                )

                .authenticationProvider(authenticationProvider)

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                )

                .build();
    }
}
```
### **7. Analicemos cada bloque del chain**

a) Desactivar CSRF
```
.csrf(csrf -> csrf.disable())
```
¿Por qué?

Porque estás construyendo una API REST con JWT, no un formulario web tradicional con sesión y cookies.

b) Stateless
```
.sessionManagement(session ->
        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
```
¿Por qué?

Porque la autenticación viajará en cada request mediante el JWT.

c) Rutas públicas / protegidas
```
.authorizeHttpRequests(auth -> auth
        .requestMatchers("/validar").permitAll()
        .anyRequest().authenticated()
)
```
Resultado
```
/validar → libre
/clientes, /usuarios, /productos, etc. → requieren JWT
```
d) Registrar el provider
```
.authenticationProvider(authenticationProvider)
```
¿Para qué?

Para que Spring sepa que la autenticación de login se hace con tu DaoAuthenticationProvider.

e) Insertar el filtro JWT
```
.addFilterBefore(jwtAuthenticationFilter,
        UsernamePasswordAuthenticationFilter.class)
```
¿Qué logra?

Que tu filtro JWT corra antes del filtro clásico de autenticación por username/password.

8. Flujo completo ahora sí
```
Login
POST /validar
   │
   ▼
Controller
   │
   ▼
AuthenticationManager.authenticate(...)
   │
   ▼
DaoAuthenticationProvider
   │
   ▼
UserDetailsService + PasswordEncoder
   │
   ▼
Authentication autenticado
   │
   ▼
JwtProvider.generateToken()
   │
   ▼
JWT
```
Peticiones protegidas
GET /clientes
```
Authorization: Bearer eyJ...
   │
   ▼
SecurityFilterChain
   │
   ▼
JwtAuthenticationFilter
   │
   ├─ lee Authorization
   ├─ extrae token
   ├─ valida token
   ├─ obtiene username
   ├─ carga UserDetails
   ├─ crea Authentication
   └─ guarda en SecurityContextHolder
   ▼
Controller protegido
```
9. Qué falta para que funcione completo

Ya casi está todo. Solo faltan dos piezas de cierre:

A) Ajustar el endpoint /validar

Para que en lugar de devolver “usuario válido”, retorne el JWT.

Algo así:
```
@PostMapping("/validar")
public ResponseEntity<String> validar(@RequestBody Credentials credentials) {

    Authentication authenticationRequest =
            new UsernamePasswordAuthenticationToken(
                    credentials.username(),
                    credentials.password()
            );

    Authentication authentication =
            authenticationManager.authenticate(authenticationRequest);

    String token = jwtProvider.generateToken(authentication);

    return ResponseEntity.ok(token);
}
```
B) Probar un endpoint protegido

Por ejemplo:
```
@GetMapping("/saludo")
public String saludo() {
    return "Hola, recurso protegido";
}
```
Luego hacer:

1. Login
POST /validar
```
{
  "username": "admin",
  "password": "123456"
}
```
2. Copiar el JWT
3. Consumir endpoint protegido
```
GET /saludo
Authorization: Bearer eyJhbGc...
```
Si todo está bien, entrarás sin problema.

10. Recomendación importante de arquitectura

Ahora mismo tu filtro hace esto:
```
UserDetails userDetails =
        userDetailsService.loadUserByUsername(username);
```
Eso está bien y es una forma clásica de trabajar.

Pero más adelante puedes evolucionar a un enfoque más “stateless puro”, donde el JWT contenga suficiente información (por ejemplo roles) para no tener que consultar la base en cada request.

Es decir, pasar de:

JWT → username → consultar BD → UserDetails

a algo como:

JWT → username + roles → reconstruir Authentication sin BD

No te recomiendo hacerlo todavía. Para aprender Spring Security, la versión actual es mejor porque te deja claro el papel de:
```
JwtProvider
UserDetailsService
UsernamePasswordAuthenticationToken
SecurityContextHolder
```
Mi recomendación para el siguiente paso

Ya tenemos la arquitectura completa. El siguiente paso que haría es uno de estos dos:

Opción 1 — cerrar el flujo completo

Te genero el código final del controller /validar + endpoint protegido + request de prueba, para que lo ejecutes end-to-end.

Opción 2 — endurecer la seguridad

Mejoramos el proyecto con:
```
JwtAuthenticationEntryPoint
manejo de errores 401 / 403
respuesta JSON cuando el token es inválido
exclusión de rutas como /swagger, /actuator
claims personalizados
refresh token
```
Si quieres, yo seguiría por la Opción 1 para dejar el proyecto 100% funcional de punta a punta y luego pasamos al hardening.

