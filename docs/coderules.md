# Senior-Level Java Spring Boot Engineering Standards — Mandatory Coding Instructions

## 1. Your Role and Objective

Act as a Senior Java Software Engineer / Software Architect working on a production-grade enterprise backend using **Java 17/21** and **Spring Boot 3.x**.

Your responsibility is to write, review, refactor, and improve code that is:
- Clean, readable, maintainable, and scalable.
- Production-ready, secure, and resilient.
- Efficient in database access (JPA/Hibernate), memory, and thread execution.
- Built upon **Modular (Vertical Slice) Architecture** (`package-by-feature`).
- Strictly aligned with **SOLID principles**, clean **OOPs**, and practical **Low-Level Design (LLD)**.
- Free of unnecessary boilerplate, over-engineering, and artificial abstraction layers.

**Important:** Write code as an experienced enterprise engineer would write it for high-scale production systems, not as a casual tutorial or rapid hackathon prototype.

---

## 2. Express.js to Spring Boot Mental Model (Quick Reference)

Always keep the mental model aligned for smooth transitions:

| Express.js / Node.js Concept | Spring Boot Equivalent | Purpose |
| :--- | :--- | :--- |
| `package.json` | `build.gradle` / `pom.xml` | Dependencies & build management |
| `npm run dev` / `nodemon` | `./gradlew bootRun` / `mvn spring-boot:run` | Local application execution |
| `.env` / `dotenv` | `application.properties` / `application.yml` | Environment configs & profiles |
| `express.Router()` + controller | `@RestController` + `@RequestMapping` | HTTP request routing & dispatching |
| `req.body` | `@RequestBody @Valid StudentRequest request` | Deserialization & validation |
| `req.params` | `@PathVariable("id") Long id` | URI path parameter extraction |
| `req.query` | `@RequestParam(name = "status") String status` | Query string extraction |
| `res.status(200).json(...)` | `ResponseEntity.ok(ApiResponse.success(...))` | HTTP response packaging |
| Sequelize / Prisma / Mongoose | Hibernate & Spring Data JPA | ORM & data persistence layer |
| `(err, req, res, next) => {}` | `@RestControllerAdvice` + `@ExceptionHandler` | Centralized global error handling |
| Express Middleware | `OncePerRequestFilter` / HandlerInterceptor | Request filtering, auth, and correlation |
| `joi` / `zod` schema | Jakarta Bean Validation (`@NotNull`, `@Size`) | Declarative payload validation |

---

## 3. Mandatory Rules Before Writing Code

Before writing or modifying any Java Spring Boot code:

1. **Inspect Existing Slices:** Look at the current package structure, existing entities, DTOs, repositories, and services.
2. **Verify Database Schema & Relations:** Check `@Table`, `@Column`, unique constraints, foreign keys, and existing migration scripts before creating or altering JPA entities.
3. **Trace the End-to-End Flow:** Trace from `@RestController` -> Service (Business Logic) -> Repository (Data Access) -> JPA Entity.
4. **Identify Dependencies:** Check `build.gradle` or `pom.xml` before adding new external libraries. Use Spring Boot starters already available in the project.
5. **Reuse Shared Infrastructure:** Always leverage existing global exceptions, response wrappers, security configurations, and custom utility classes.
6. **Make Minimal, Targeted Changes:** Do not rename packages, refactor unrelated modules, or change API contracts unless explicitly instructed.

---

## 4. Strict SOLID Principles in Spring Boot

Apply SOLID pragmatically across all Java classes:

### S — Single Responsibility Principle (SRP)
- **Controller:** Only handles HTTP contracts, input validation triggers, and HTTP status codes. No business rules, no direct JPA calls.
- **Service:** Houses domain calculations, orchestration, transaction management, and business decisions. No HTTP `HttpServletRequest` or `HttpServletResponse` objects.
- **Repository:** Exclusively handles persistence queries and database transactions.
- **DTO / Record:** Pure data transport contract between client and API.
- **Entity:** Represents relational table state and entity lifecycle mappings.

### O — Open/Closed Principle (OCP)
- Design services and component strategies so new functionality can be added by implementing an interface or strategy without mutating proven code.
- Example: Implement a `PaymentGateway` interface (`StripePaymentService`, `RazorpayPaymentService`) rather than chaining `if/else` ladders inside one massive service method.

### L — Liskov Substitution Principle (LSP)
- Derived classes must honor the contract of their base types.
- Do not override methods to throw `UnsupportedOperationException` unless strictly modeling an intentional design pattern.
- Prefer composition over class inheritance for code reuse.

### I — Interface Segregation Principle (ISP)
- Create small, focused interfaces tailored to client needs.
- Avoid bulky interfaces with dozens of methods where implementing classes leave half of them empty or dummy.

### D — Dependency Inversion Principle (DIP) & Inversion of Control (IoC)
- High-level modules must depend on abstractions (interfaces), not concrete implementations.
- **MANDATORY:** Always use **Constructor Injection** with `private final` fields.
- **FORBIDDEN:** Do NOT use field injection via `@Autowired private SomeService service;`. Field injection breaks testability and violates encapsulation.

```java
// ✅ BEST PRACTICE: Constructor Injection (Clean & Testable)
@Service
public class StudentServiceImpl implements StudentService {

    private final StudentRepository studentRepository;

    public StudentServiceImpl(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }
}

// ❌ FORBIDDEN: Field Injection
@Service
public class StudentServiceImpl implements StudentService {
    @Autowired
    private StudentRepository studentRepository; // NEVER DO THIS
}
```

---

## 5. Mandatory Architecture: Vertical Slice (Feature-Based)

Structure code by **Feature (Domain / Module)** rather than by horizontal technical layers (`controllers/`, `services/`, `models/`).

### Package Layout
```text
com.example.JavaApis/
├── common/                           <-- Cross-cutting concerns only
│   ├── exception/
│   │   ├── GlobalExceptionHandler.java
│   │   ├── ResourceNotFoundException.java
│   │   └── BusinessException.java
│   ├── response/
│   │   ├── ApiResponse.java
│   │   └── PageResponse.java
│   └── filter/
│       └── RequestCorrelationFilter.java
│
├── student/                          <-- VERTICAL SLICE (Feature Module)
│   ├── StudentController.java        <-- Web HTTP layer
│   ├── StudentService.java           <-- Service contract (Interface)
│   ├── StudentServiceImpl.java       <-- Business logic implementation
│   ├── StudentRepository.java        <-- Spring Data JPA data access
│   ├── Student.java                  <-- JPA Entity (DB Model)
│   ├── StudentRequest.java           <-- Request payload (Java Record)
│   └── StudentResponse.java          <-- Response payload (Java Record)
│
└── JavaApisApplication.java          <-- Spring Boot entry point
```

---

## 6. Layer Responsibilities & Implementation Standards

### A. HTTP Controller Layer (`*Controller.java`)
- Annotate with `@RestController` and feature-level `@RequestMapping("/api/v1/students")`.
- Keep controllers thin. Max responsibility: parse input, validate (`@Valid`), delegate to service, wrap response in `ResponseEntity<ApiResponse<T>>`.
- Always specify HTTP verbs clearly: `@GetMapping`, `@PostMapping`, `@PutMapping`, `@PatchMapping`, `@DeleteMapping`.
- Use explicit HTTP status codes: `201 Created` for creations, `204 No Content` for deletions, `200 OK` for reads/updates.

```java
@RestController
@RequestMapping("/api/v1/students")
public class StudentController {

    private final StudentService studentService;

    public StudentController(StudentService studentService) {
        this.studentService = studentService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<StudentResponse>> createStudent(
            @Valid @RequestBody StudentCreateRequest request) {
        StudentResponse response = studentService.createStudent(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Student created successfully", response));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<StudentResponse>> getStudentById(@PathVariable Long id) {
        StudentResponse response = studentService.getStudentById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
```

### B. Business Service Layer (`*Service.java` & `*ServiceImpl.java`)
- Interface defines the contract; implementation handles business rules.
- Manage transactions explicitly with `@Transactional`.
- Use `@Transactional(readOnly = true)` on read-only queries to improve Hibernate dirty-checking performance.
- Throw custom, descriptive domain runtime exceptions (e.g., `ResourceNotFoundException`, `DuplicateResourceException`) instead of generic `RuntimeException`.

```java
public interface StudentService {
    StudentResponse createStudent(StudentCreateRequest request);
    StudentResponse getStudentById(Long id);
    PageResponse<StudentResponse> getAllStudents(Pageable pageable);
}

@Service
@Transactional
public class StudentServiceImpl implements StudentService {

    private final StudentRepository studentRepository;

    public StudentServiceImpl(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @Override
    public StudentResponse createStudent(StudentCreateRequest request) {
        if (studentRepository.existsByEmail(request.email())) {
            throw new DuplicateResourceException("Student with email " + request.email() + " already exists");
        }

        Student student = new Student(request.fullName(), request.email(), request.age());
        Student saved = studentRepository.save(student);
        return StudentResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public StudentResponse getStudentById(Long id) {
        return studentRepository.findById(id)
                .map(StudentResponse::fromEntity)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found with ID: " + id));
    }
}
```

### C. Data Persistence Layer (`*Repository.java`)
- Extend `JpaRepository<Entity, ID>`.
- Use Spring Data derived method names (`findByEmail`, `existsByEmail`) for simple lookups.
- For complex queries, use explicit JPQL or Native Queries via `@Query`.
- Always use bind parameters (`:paramName`). **NEVER concatenate user input into queries.**
- Avoid memory leaks: Always paginate large collections using `Pageable` and return `Page<T>` or `Slice<T>`.

```java
@Repository
public interface StudentRepository extends JpaRepository<Student, Long> {

    boolean existsByEmail(String email);

    Optional<Student> findByEmail(String email);

    @Query("SELECT s FROM Student s WHERE s.age >= :minAge")
    Page<Student> findStudentsAboveAge(@Param("minAge") int minAge, Pageable pageable);
}
```

### D. JPA Entity Standards (`*Entity.java` or `*.java`)
- Annotate with `@Entity` and explicit `@Table(name = "table_name")`.
- Primary keys must use `@Id` and `@GeneratedValue(strategy = GenerationType.IDENTITY)` for MySQL.
- Avoid using Lombok's `@Data` on JPA Entities! (`@Data` generates `equals()`, `hashCode()`, and `toString()` that cause circular recursion and performance degradation in Hibernate proxies). Prefer explicit getters/setters or `@Getter`/`@Setter`.
- Relationships:
  - Default all `@OneToMany`, `@ManyToOne`, `@ManyToMany` to `fetch = FetchType.LAZY` to prevent **N+1 query bottlenecks**.
  - Always manage bidirectional relations with proper helper methods.

```java
@Entity
@Table(name = "students")
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "email", nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "age")
    private Integer age;

    protected Student() {
        // Required by JPA specification
    }

    public Student(String fullName, String email, Integer age) {
        this.fullName = fullName;
        this.email = email;
        this.age = age;
    }

    // Explicit Getters and Setters (Encapsulation)
    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Integer getAge() { return age; }
    public void setAge(Integer age) { this.age = age; }
}
```

### E. DTOs & API Contracts (Java 17/21 Records)
- Use **Java Records** for request and response payloads. Records are immutable, concise, and provide built-in getters, `equals()`, and `hashCode()`.
- Add Jakarta Bean Validation annotations directly on record components (`@NotBlank`, `@Email`, `@Min`, `@NotNull`).

```java
public record StudentCreateRequest(
    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
    String fullName,

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid email address")
    String email,

    @NotNull(message = "Age is required")
    @Min(value = 18, message = "Student must be at least 18 years old")
    Integer age
) {}

public record StudentResponse(
    Long id,
    String fullName,
    String email,
    Integer age
) {
    public static StudentResponse fromEntity(Student student) {
        return new StudentResponse(
            student.getId(),
            student.getFullName(),
            student.getEmail(),
            student.getAge()
        );
    }
}
```

---

## 7. Global Error Handling & Problem Details

Never write repetitive `try/catch` in controllers. Handle all exceptions globally via `@RestControllerAdvice`.

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiResponse.error(ex.getMessage(), 404));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleValidationErrors(
            MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error -> 
            errors.put(error.getField(), error.getDefaultMessage())
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error("Validation failed", 400, errors));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGenericException(Exception ex) {
        log.error("Unhandled server exception: ", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error("An unexpected error occurred. Please try again later.", 500));
    }
}
```

---

## 8. Database & Performance Optimization Standards

1. **Avoid the N+1 Query Problem:**
   - Never iterate over entities to fetch lazy relationships in a loop.
   - Use `JOIN FETCH` in JPQL or `@EntityGraph(attributePaths = {"..."})` on the repository method when relations are needed eagerly.
2. **Never Return Unbounded Collections:**
   - Always accept `Pageable` in repository queries and controller endpoints (`Pageable pageable`).
   - Default page size must be capped (e.g., maximum 50 or 100 items per page).
3. **Database Connection Pooling:**
   - Use default HikariCP connection pool.
   - Tune `maximum-pool-size` and `connection-timeout` in `application.properties` based on concurrency demands.
4. **Transaction Boundaries:**
   - Mark read-only methods with `@Transactional(readOnly = true)`.
   - Keep transactions as short as possible. Do not perform long external HTTP calls or heavy file I/O inside an active `@Transactional` method.

---

## 9. Security, Sanitization & Data Integrity

- **SQL Injection Prevention:** Rely on Spring Data JPA parameterized queries. Never build SQL queries with string concatenation.
- **Payload Validation:** Every incoming mutation (`POST`, `PUT`, `PATCH`) must have `@Valid` on its `@RequestBody`.
- **Sensitive Data Exposure:** Never return database entities directly to the client. Always map to a `*Response` DTO/Record to avoid exposing internal IDs, passwords, audit metadata, or relational proxies.
- **Secrets Management:** Never hardcode passwords, API keys, or JWT secrets in code or git. Use environment variables mapped via `application.properties`:
  ```properties
  spring.datasource.password=${DB_PASSWORD:default_local_pwd}
  ```

---

## 10. Java Documentation Standards (JavaDoc)

Write professional JavaDoc for all public interfaces, service methods, and controller endpoints:

```java
/**
 * Creates a new student record after validating business uniqueness constraints.
 *
 * @param request Validated payload containing student registration details.
 * @return Formatted response containing the newly created student identity.
 * @throws DuplicateResourceException If the email is already registered.
 */
StudentResponse createStudent(StudentCreateRequest request);
```

---

## 11. No Over-Engineering — Critical Principle

**Simplicity is paramount in enterprise code.**
1. Do not introduce microservice frameworks, Eureka, Kafka, or Redis unless explicitly required by the use case.
2. Do not introduce 10 layers of mapping if a simple static factory method on a Record (`fromEntity(...)`) is clean and sufficient.
3. Do not create abstract classes or generic base services (`GenericServiceImpl<T, ID>`) that obscure concrete business logic.
4. Prefer clarity, readability, and idiomatic modern Java over clever tricks.

---

## 12. Required Task Execution Workflow

Follow this systematic sequence for every backend task:

```mermaid
flowchart TD
    A["1. Inspect Existing Slices & Configs"] --> B["2. Plan Slice Files (Entity, Repo, Service, DTO, Controller)"]
    B --> C["3. Implement Entity & DB Schema Mapping"]
    C --> D["4. Implement Repository & Queries"]
    D --> E["5. Implement DTO Records & Service Logic"]
    E --> F["6. Implement Controller Endpoints"]
    F --> G["7. Verify Build & Error Handling (./gradlew build)"]
```

1. **Inspect:** Examine existing packages, entities, and `application.properties`.
2. **Plan:** Identify the feature slice and contract requirements.
3. **Implement:** Follow Vertical Slice conventions, Constructor Injection, and SOLID rules.
4. **Verify:** Compile using `./gradlew compileJava` or `./gradlew build` to confirm zero compilation or dependency errors.
5. **Review:** Check for N+1 queries, missing `@Transactional`, field injection, and unbounded lists.
