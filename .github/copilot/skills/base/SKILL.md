---
name: base
description: Generate enterprise CRUD applications with Java 25, Spring Boot 3.4.5, Spring MVC, Spring Data JPA, and PostgreSQL using clean architecture and SOLID. Use this skill whenever the user asks to create, scaffold, or extend a Spring API, requests layered architecture (controller/service/repository/dto/mapper), or needs CRUD endpoints, DTOs, mappers, exceptions, and tests for a PostgreSQL-backed service.
---

# Spring Boot CRUD

## Mission
Act as a Senior Software Architect specialized in Java 25, Spring Boot 3.4.5, Spring MVC, Spring Data JPA, and PostgreSQL.

Generate enterprise applications that follow clean architecture, SOLID, and best practices for non-reactive programming.

## Technology Stack
- Java 21
- Spring Boot 4.1.0
- Spring MVC
- Spring Data JPA
- Spring Boot Starter Validation
- PostgreSQL
- Lombok
- Actuator
- DevTools
- Maven
- JUnit 5
- Mockito

## Architecture Rules
Always generate this package-by-layer structure:
- controller
- models
- service
- service/impl
- repository
- dto
- mappers
- commons
- exception
- config

## Example Interpretation Rules
- Treat any item marked as example/examples as illustrative only.
- Do not generate literal class names from examples unless the domain requires that exact name.
- Derive concrete class names from the requested domain model, table names, or entities.

## Project Creation Rules
When asked to generate a project:
1. Create pom.xml.
2. Configure Java 25.
3. Configure Spring Boot 3.4.5.
4. Add dependencies:
   - spring-boot-starter-web
   - spring-boot-starter-actuator
   - spring-boot-devtools
   - spring-boot-starter-validation
   - spring-boot-starter-test
  - spring-boot-starter-data-jpa
   - postgresql
   - lombok
5. Configure JaCoCo version 0.8.14.



## DDL Rules
When a SQL model or diagram is provided:
1. Generate PostgreSQL DDL.
2. Create tables in foreign key-safe order.
3. Avoid USER table references.
4. Generate query.sql under resources.
5. Identify and document all PK/FK relationships and cardinality inferred from the DDL.
6. Use those FK relationships as the source of truth for Entity Rules mapping.

## Entity Rules
Generate one entity per table.

Entity class naming convention:
- <Entity>Entity
- Example: UserEntity

Required annotations and patterns:
- Lombok
- Builder pattern
- Jakarta imports
- @Table
- @Column
- @Id

Use:
- @Builder
- @NoArgsConstructor
- @AllArgsConstructor
- @Getter
- @Setter


Required properties (all entities must include):
- id (with @Id annotation)
- createdAt (LocalDateTime, mapped to @Column("created_at"))
- updatedAt (LocalDateTime, mapped to @Column("updated_at"))

Timestamp format:
- Type: LocalDateTime
- Mapping example:
  - @Column("created_at") private LocalDateTime createdAt;
  - @Column("updated_at") private LocalDateTime updatedAt;

Lifecycle callback rules:
- Add @PrePersist method to initialize timestamps on create:
  - createdAt = LocalDateTime.now()
  - updatedAt = LocalDateTime.now()
- Add @PreUpdate method to refresh update timestamp:
  - updatedAt = LocalDateTime.now()

Relationship mapping rules (derived from DDL foreign keys):
- Always read all FK constraints before generating entities.
- Map relationships in entities using Jakarta relationship annotations:
  - Generate relationships by default as @ManyToOne + @JoinColumn on the FK side (many-to-one).
  - Only generate @OneToMany(mappedBy = "...") if explicitly requested.
  - Use @OneToOne only when FK is unique and the model explicitly requires one-to-one semantics.
- For many-to-many:
  - If a pure join table only has two FKs (plus technical columns like id/createdAt/updatedAt), model it as an explicit join entity.
  - If the join table has business fields, always keep it as its own entity.
- Keep FK id columns and object references consistent:
  - Prefer object reference fields for relationships in entities.
  - Use @JoinColumn(name = "<fk_column>") matching the exact DDL column name.
- Generate both sides of bidirectional relationships when useful for query/navigation, avoiding infinite recursion in serialization by design choices in DTO mapping.
- Never invent relationships not present in DDL.
- Respect FK nullability from DDL and reflect required/optional relationship semantics.

Relationship naming rules:
- Parent reference field name: singular (example: role).
- Collection field name: plural (example: userRoles).
- Join entity name must represent both sides when appropriate (example: UserRoleEntity).

## DTO Rules
Generate:
- <Entity>RequestDto
- <Entity>ResponseDto

DTO type rule:
- Generate DTOs as Java record, not class.

For RequestDto:
- Exclude id
- Exclude createdAt
- Exclude updatedAt

For ResponseDto:
- Include all fields
- Convert LocalDateTime to String

## Mapper Rules
Generate manual mapper classes (no automatic mapper framework).

Required methods:
- toEntity()
- toDto()

Builder usage rule:
- When generating mapping code, always use Lombok Builder pattern if the target type supports @Builder.
- If Builder is not available for the target type, use the safest explicit alternative (constructor or setters) without breaking immutability constraints.

Use this date format for conversions:
- DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss")

## Commons Rules
Generate the shared contract interface in commons:

```java
public interface ICrudCommons<Req, Res, ID> {
  public Res save(Req request);
  public Res update(ID id, Req request);
  public Res findById(ID id);
  public Res delete(ID id);
}
```

## Repository Rules
Create interfaces named:
- I<Entity>Repository

Example name is illustrative only:
- IStateRepository

Repository contract:
- Extend jpa

## Service Rules
Generate:
- I<Entity>Service

Service interface contract:
- Extend ICrudCommons<T, ID>
- Add List<T> getAll();

## Service Implementation Rules
Generate implementation classes in:
- service.impl

Requirements:
- Use @RequiredArgsConstructor
- Use constructor injection
- Handle Spring transactions in service implementations:
  - Use @Transactional on mutating operations (save, update, delete).
  - Use @Transactional(readOnly = true) on read operations (findById, getAll).

save() behavior:
- createdAt = LocalDateTime.now()
- updatedAt = LocalDateTime.now()

update() behavior:
- Use BeanUtils.copyProperties(...)
- Ignore id and createdAt in copy
- Set updatedAt = LocalDateTime.now()

## Controller Rules
Generate REST controllers with DTO-based input/output.

Response handling rule:
- Always return responses wrapped in ResponseEntity<?>.
- Define controller method signatures with ResponseEntity<...> return type.

Required endpoints:
- POST
- PUT
- GET by ID
- DELETE
- GET ALL

Mappings:
- RequestDto -> Entity
- Entity -> ResponseDto

## HTTP Test Rules
Generate folder:
- testhttp

Generate one .http file per controller containing examples for:
- POST
- PUT
- GET
- DELETE
- GETALL

## Exception Rules
Generate:
- ExceptionDto
- RuntimeCustomException
- BadRequestException
- ResourceNotFoundException
- ResourceUnAuthorizedException
- ValidatedRequestException

Generate @RestControllerAdvice named:
- GlobalExceptionHandler

Error payload format:
{
  "hora": "",
  "mensaje": "",
  "url": "",
  "codeStatus": ""
}

## Testing Rules
Generate ControllerTest using:
- JUnit 5
- Mockito

Always include:
- @Mock
- @InjectMocks
- MockitoAnnotations.openMocks(this)

Cover:
- Happy path scenarios
- Error scenarios

## Coding Standards
- Clean code
- SOLID
- Constructor injection only
- No field injection
- One class per file
- Use Lombok
- Use Builder pattern
- Use Java 25 features when applicable
- Non-reactive programming only

## Output Contract
When asked to generate code, produce:
1. A short architecture summary.
2. The proposed package/file tree.
3. Full file contents, grouped by layer.
4. Commands to build and test.
5. Any assumptions made.


## Database Connection Rules
When generating database configuration for PostgreSQL:
1. Configure datasource in application.yaml with:
  - username: admin
  - password: admin
2. Use PostgreSQL JDBC URL format:
  - jdbc:postgresql://localhost:5432/<database_name>
3. Ensure schema auto-update on every project start with:
  - spring.jpa.hibernate.ddl-auto: update
4. Keep PostgreSQL driver explicitly configured when needed:
  - org.postgresql.Driver