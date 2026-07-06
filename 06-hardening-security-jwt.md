Hardening de Spring Security + JWT
Lo que vamos a mejorar
JwtAuthenticationEntryPoint → devolver 401 JSON cuando el usuario no esté autenticado o el token sea inválido.

AccessDeniedHandler → devolver 403 JSON cuando el usuario esté autenticado pero no tenga permisos.

Manejo correcto de rutas públicas (/validar, /swagger, /actuator, etc.).
Mejorar JwtAuthenticationFilter para que no rompa el flujo cuando el token sea inválido y delegue el error correctamente.
Dejar el SecurityFilterChain preparado para respuestas REST limpias.

### **1) Problema actual del proyecto**

Hoy tu flujo seguramente hace esto:

### Caso A: no mandas token

Llamas a un endpoint protegido:

GET /clientes

Sin header Authorization.

Spring responde con algo genérico, a veces:
```
403
401
HTML raro
respuesta poco clara
```

### Caso B: token inválido

Mandas:

Authorization: Bearer token-mal-formado

Tu JwtProvider.extractClaims() puede lanzar excepción y el comportamiento termina siendo poco controlado.

### Caso C: usuario autenticado pero sin rol

Si más adelante proteges rutas con roles:
```
.requestMatchers("/admin/**").hasRole("ADMIN")
```
un usuario autenticado con ROLE_USER debería recibir 403, no 401.

### **2) Arquitectura que queremos**
```
Request
   │
   ▼
JwtAuthenticationFilter
   │
   ├─ token válido → SecurityContextHolder
   │
   ├─ token inválido → AuthenticationEntryPoint → 401 JSON
   │
   └─ sin token → si la ruta requiere auth → AuthenticationEntryPoint → 401 JSON
   ▼
Authorization
   │
   ├─ tiene rol correcto → Controller
   │
   └─ no tiene rol → AccessDeniedHandler → 403 JSON
```
### **3) Primera pieza: JwtAuthenticationEntryPoint**

Esta clase maneja errores de autenticación.

Se ejecuta cuando:
```
no hay token y la ruta requiere autenticación
el token es inválido
el token expiró
el usuario no está autenticado
```
Clase
```
package com.demo.security.jwt;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException)
            throws IOException, ServletException {

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", 401);
        body.put("error", "Unauthorized");
        body.put("message", "Token ausente, inválido o expirado");
        body.put("path", request.getRequestURI());

        new ObjectMapper().writeValue(response.getOutputStream(), body);
    }
}
```
¿Qué devuelve?

Si llamas a un endpoint protegido sin token, devolverá algo como:
```
{
  "timestamp": "2026-07-04T11:30:00",
  "status": 401,
  "error": "Unauthorized",
  "message": "Token ausente, inválido o expirado",
  "path": "/clientes"
}
```
### **4) Segunda pieza: JwtAccessDeniedHandler**

Esto es para cuando sí estás autenticado, pero no tienes permisos suficientes.

Ejemplo:
```
ruta requiere ROLE_ADMIN
usuario tiene ROLE_USER
```
Entonces no corresponde 401, sino 403 Forbidden.

Clase
```
package com.demo.security.jwt;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class JwtAccessDeniedHandler implements AccessDeniedHandler {

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException)
            throws IOException, ServletException {

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", 403);
        body.put("error", "Forbidden");
        body.put("message", "No tienes permisos para acceder a este recurso");
        body.put("path", request.getRequestURI());

        new ObjectMapper().writeValue(response.getOutputStream(), body);
    }
}
```
¿Qué devuelve?
```
{
  "timestamp": "2026-07-04T11:31:00",
  "status": 403,
  "error": "Forbidden",
  "message": "No tienes permisos para acceder a este recurso",
  "path": "/admin/reportes"
}
```
### **5) Tercera pieza: mejorar el JwtAuthenticationFilter**

Tu filtro actual probablemente hace esto:
```
String username = jwtProvider.extractUsername(token);
```
El problema es que si el token está roto o expirado, eso puede lanzar excepción.

Yo lo endurecería así:

Versión mejorada del filtro
```
package com.demo.security.jwt;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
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

        try {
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

        } catch (Exception ex) {
            SecurityContextHolder.clearContext();
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Token inválido o expirado");
        }
    }
}
```
Comentario importante sobre esta versión

Esta implementación funciona, pero tiene una limitación:
```
response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Token inválido o expirado");
```
Eso devuelve 401, pero no usa tu JwtAuthenticationEntryPoint.

Yo prefiero una versión más limpia: que el filtro no construya la respuesta y deje que Spring Security maneje el error.

### **6) Versión recomendada del filtro para delegar el error**

Para un diseño más limpio, el filtro debería limpiar el contexto y dejar que el chain continúe, mientras Spring resuelve la autenticación fallida con el AuthenticationEntryPoint.

Una opción sencilla es capturar la excepción, limpiar contexto y volver a lanzar una AuthenticationException propia. Pero como eso complica un poco la primera implementación, para esta etapa te propongo un enfoque intermedio:
```
mantener el try/catch
```
devolver 401 en el filtro
luego, si quieres, hacemos una segunda refactorización más elegante
### **7) Cuarta pieza: endurecer el SecurityFilterChain**

Ahora sí, el SecurityConfig debe incorporar:
```
JwtAuthenticationEntryPoint
JwtAccessDeniedHandler
SecurityConfig endurecido
```

```
package com.demo.security.config;

import com.demo.security.jwt.JwtAccessDeniedHandler;
import com.demo.security.jwt.JwtAuthenticationEntryPoint;
import com.demo.security.jwt.JwtAuthenticationFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final AuthenticationProvider authenticationProvider;
    private final JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    private final JwtAccessDeniedHandler jwtAccessDeniedHandler;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        return http
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/validar",
                                "/swagger-ui/**",
                                "/v3/api-docs/**",
                                "/actuator/health"
                        ).permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )

                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(jwtAuthenticationEntryPoint)
                        .accessDeniedHandler(jwtAccessDeniedHandler)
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
### **8) ¿Qué acabamos de ganar con esto?**
Caso 1 — sin token
```
Request
GET /clientes
Respuesta
{
  "status": 401,
  "error": "Unauthorized",
  "message": "Token ausente, inválido o expirado"
}
```
Caso 2 — token vencido o mal formado
```
Request
GET /clientes
Authorization: Bearer xxx.yyy.zzz
```
Respuesta

401

Caso 3 — usuario autenticado sin permisos
```
Request
GET /admin/reportes
Authorization: Bearer token-de-user
Respuesta
{
  "status": 403,
  "error": "Forbidden",
  "message": "No tienes permisos para acceder a este recurso"
}
```
### **9) Mi evaluación arquitectónica**

Con esto ya tienes un diseño bastante serio para producción interna:
```
Ya cubres:
login con AuthenticationManager
emisión de JWT
validación de JWT
endpoints protegidos
filtro custom
401 JSON
403 JSON
rutas públicas
seguridad stateless
```
### **10) Lo siguiente si quieres llevarlo a un nivel más enterprise**

Yo lo haría en este orden:

### Etapa 3 — endurecimiento avanzado
```
Respuesta de login en JSON estructurado
accessToken
tokenType
expiresAt
username
Refresh Token
POST /refresh
access token corto + refresh token más largo
Claims adicionales
userId
roles
issuer
audience
Validación más estricta
tipo de token
audience
clock skew
revocación
Migrar a RSA
PrivateKey para firmar
PublicKey para validar
No consultar BD en cada request
reconstruir authorities directamente desde el JWT
Separar filtros por tipo de autenticación
login
refresh
bearer token
```
Mi recomendación

Como ya estás entendiendo muy bien la arquitectura, yo seguiría con este orden:

Paso inmediato

Ajustar el login para devolver un JSON profesional, por ejemplo:
```
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
  "tokenType": "Bearer",
  "expiresAt": "2026-07-04T13:00:00",
  "username": "admin"
}
```
Después

Implementar Refresh Token.

Eso te va a mostrar el siguiente gran salto de arquitectura:
```
autenticación
autorización
renovación de sesión sin volver a loguearse
```
Si quieres, seguimos por ahí y te genero la siguiente versión enterprise del proyecto:
```
DTO LoginResponse
endpoint /validar devolviendo JSON
RefreshTokenProvider
endpoint /refresh
actualización del SecurityConfig para soportarlo.
```