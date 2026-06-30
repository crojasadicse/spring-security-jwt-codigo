| Paso  | Clase                                        | Estado                          |
| ----- | -------------------------------------------- | ------------------------------- |
| ✅ 1   | `SecurityConfig`                            | Terminado                       |
| ✅ 2   | `UserDetailsService`                        | Terminado                       |
| ✅ 3   | `AuthenticationManager`                     | Terminado                       |
| ✅ 4   | `DaoAuthenticationProvider`                 | Terminado                       |
| 🔜 5  | `JwtProperties`                              | Leer configuración del JWT      |
| 🔜 6  | `JwtProvider`                                | Generar el Access Token         |
| 🔜 7  | Modificar `ValidarController`                | Retornar el JWT                 |
| 🔜 8  | `JwtAuthenticationFilter`                    | Validar el JWT en cada petición |
| 🔜 9  | Registrar el filtro en `SecurityFilterChain` | Proteger los recursos           |
| 🔜 10 | Probar un endpoint protegido                 | Flujo completo funcionando      |



En application.yml

jwt:
  secret: 6b9b6efbe1dff6b53c48cfe9d4b31e2e2f1d4e3a8f0b5c9d7e1a2b3c4d5e6f7
  expiration: 3600000
  issuer: security-filters

Observa que el secret tiene más de 64 caracteres porque HS256 necesita una clave suficientemente larga.


JwtProvider

│

├── generateToken()

├── validateToken()

├── extractUsername()

├── extractClaims()

├── isExpired()

└── extractExpiration()



Una sugerencia adicional

Como el objetivo es entender Spring Security internamente y no solo usar una librería, empezaría con HMAC (HS256) utilizando un secret compartido. Es mucho más fácil de comprender y te permitirá enfocarte en cómo se construye, firma y valida un JWT.

Una vez que el flujo funcione completamente, el siguiente paso sería migrar a RSA (RS256). Verás que casi todo el código del JwtProvider permanece igual; lo único que cambia es el mecanismo de firma y validación. Ese será un excelente puente para entender posteriormente cómo funcionan OAuth2, OpenID Connect y herramientas como Keycloak.