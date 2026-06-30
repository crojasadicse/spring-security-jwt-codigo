Excelente. Vamos a construir el JwtProvider como si estuviéramos desarrollando el núcleo de un Authorization Server. No vamos a copiar código; vamos a entender cada decisión.

¿Qué es JwtProvider?

Hasta ahora, el último componente del flujo es:
Authentication

Ese objeto representa al usuario autenticado.

Ahora necesitamos un componente que transforme ese Authentication en un JWT.

Authentication
        │
        ▼
JwtProvider
        │
        ▼
JWT String

Su responsabilidad será exclusivamente trabajar con JWT.


Responsabilidades del JwtProvider

El JwtProvider no debe conocer:

Base de datos
Repositorios
Controllers
UserDetailsService
AuthenticationManager

Su única responsabilidad será:

JwtProvider

│

├── Generar Token

├── Validar Token

├── Leer Claims

├── Obtener Username

├── Obtener Expiración

└── Verificar Expiración

Observa que todavía implementaremos solamente el primero.




Primer método

Comenzaremos con una única responsabilidad.

public interface JwtProvider {

    String generateToken(Authentication authentication);

}
Aunque podría implementarse directamente como una clase, definir primero el contrato ayuda a mantener una arquitectura desacoplada.

@Service
@RequiredArgsConstructor
public class JwtProviderImpl implements JwtProvider {

    private final JwtProperties properties;

    @Override
    public String generateToken(Authentication authentication) {

        return "";

    }

}

Todavía devuelve vacío.

¿Por qué?

Porque primero vamos a inspeccionar el objeto Authentication.


Lo primero que debemos hacer

Antes de generar un JWT necesitamos responder una pregunta.

¿Qué información contiene realmente el Authentication?

Por eso el primer código del método será únicamente:

@Override
public String generateToken(Authentication authentication) {

    System.out.println(authentication);

    return "";

}
Luego, más específicamente:


System.out.println(authentication.getName());

System.out.println(authentication.getPrincipal());

System.out.println(authentication.getAuthorities());

System.out.println(authentication.isAuthenticated());


Cuando ejecutes el login deberías obtener algo parecido a:

authentication.getName()

admin123

authentication.isAuthenticated()

true

authentication.getAuthorities()

ROLE_ADMIN




Analizando el principal

Ahora queremos descubrir qué tipo de objeto contiene.

Object principal = authentication.getPrincipal();

System.out.println(principal.getClass());


La salida probablemente será:

org.springframework.security.core.userdetails.User


o tu propia implementación de UserDetails.

--------------------------------------
Recuperando el UserDetails

Ahora sí.

UserDetails user =
        (UserDetails) authentication.getPrincipal();


Y podremos obtener

user.getUsername();

user.getAuthorities();

user.getPassword();



Observa algo importante.

El password seguirá siendo el hash almacenado en la base de datos.

Nunca utilizaremos ese password para construir el JWT.


