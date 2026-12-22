# 🎬 Node.js (Express + MySQL) to Java Spring Boot Architecture Guide

*Ek Complete 1-to-1 Architecture Mapping Guide: Node.js Domain/Vertical Slice se Production-Ready Spring Boot 3.x tak.*

---

## 📌 1. Architecture Side-by-Side Comparison

Aapka jo Node.js ka modular / domain-driven folder structure hai, woh **Vertical Slice Architecture** ka best example hai. Spring Boot me isko idiomatic Java conventions (`package-by-feature`) ke sath exactly 1-to-1 convert kiya jata hai.

### 🌳 Node.js (Express) Structure vs Spring Boot Structure

```text
======================= NODE.JS (EXPRESS) =======================    ==================== JAVA SPRING BOOT 3.x ====================
Backend/                                                             spring-app/
├── src/                                                             ├── src/
│   ├── config/                                                      │   ├── main/
│   │   ├── db.js          (Sequelize DB pool)                       │   │   ├── java/com/example/app/
│   │   ├── redis.js       (ioredis client)                          │   │   │   ├── config/                       (Global Configs)
│   │   └── env.js         (dotenv parser)                           │   │   │   │   ├── RedisConfig.java          (@Configuration Redis)
│   │                                                                │   │   │   │   ├── SecurityConfig.java       (Spring Security filter chain)
│   ├── modules/           (Domain-driven features)                  │   │   │   │   └── AppProperties.java        (@ConfigurationProperties)
│   │   ├── cities/                                                  │   │   │   │
│   │   ├── cinemas/                                                 │   │   │   ├── common/                       (Cross-cutting utilities)
│   │   ├── movies/                                                  │   │   │   │   ├── exception/
│   │   ├── shows/                                                   │   │   │   │   │   ├── GlobalExceptionHandler.java (@ControllerAdvice)
│   │   ├── bookings/                                                │   │   │   │   │   ├── ResourceNotFoundException.java
│   │   ├── payments/                                                │   │   │   │   │   └── BusinessException.java
│   │   └── users/                                                   │   │   │   │   ├── filter/
│   │       └── [module]/                                            │   │   │   │   │   ├── JwtAuthFilter.java        (OncePerRequestFilter)
│   │           ├── routes.js      (Express routes)                  │   │   │   │   │   └── RequestLoggingFilter.java
│   │           ├── controller.js  (req, res parsing)                │   │   │   │   └── response/
│   │           ├── service.js     (Business logic)                  │   │   │   │       └── ApiResponse.java          (Generic response wrapper)
│   │           ├── repository.js  (Sequelize queries)               │   │   │   │
│   │           ├── model.js       (Sequelize schema)                │   │   │   ├── modules/                      (VERTICAL SLICE PACKAGES)
│   │           ├── formatter.js   (Output DTO mapping)              │   │   │   │   ├── city/
│   │           └── validation.js  (Joi/Zod schemas)                 │   │   │   │   ├── cinema/
│   │                                                                │   │   │   │   ├── movie/
│   │   ├── middlewares/   (auth, errorHandler, validate)            │   │   │   │   ├── show/
│   │   ├── utils/         (logger, helpers, custom errors)          │   │   │   │   ├── payment/
│   │   └── app.js         (Express middleware setup)                │   │   │   │   ├── user/
│   │                                                                │   │   │   │   └── booking/                  (Har module ke andar:)
├── db/                                                              │   │   │   │       ├── BookingController.java    (routes.js + controller.js)
│   ├── migrations/        (Sequelize migrations)                    │   │   │   │       ├── BookingService.java       (Interface contract)
│   └── seeds/             (Sample seed data)                        │   │   │   │       ├── BookingServiceImpl.java   (service.js logic + @Transactional)
│                                                                    │   │   │   │       ├── BookingRepository.java    (repository.js - JpaRepository)
├── server.js              (App listen & DB connect)                 │   │   │   │       ├── Booking.java              (model.js - JPA Entity)
├── .env.example           (Env template)                            │   │   │   │       ├── BookingCreateRequest.java (validation.js - Record)
└── package.json           (Scripts & packages)                      │   │   │   │       └── BookingResponse.java      (formatter.js - Record)
                                                                     │   │   │   │
                                                                     │   │   │   └── AppApplication.java           (server.js + app.js - Main entry)
                                                                     │   │   │
                                                                     │   │   └── resources/
                                                                     │   │       ├── application.yml               (config/env.js + .env)
                                                                     │   │       ├── application-dev.yml
                                                                     │   │       ├── application-prod.yml
                                                                     │   │       └── db/migration/                 (db/migrations/ - Flyway SQL)
                                                                     │   │           ├── V1__init_schema.sql
                                                                     │   │           └── V2__seed_initial_data.sql
                                                                     │   └── test/                                 (Unit & Integration tests)
                                                                     ├── build.gradle                              (package.json equivalent)
                                                                     └── settings.gradle
```

---

## 📌 2. Detailed 1-to-1 File Mapping (Kon Kahan Fit Hota Hai?)

### 1. `server.js` + `app.js` ➔ `AppApplication.java`
*   **Node.js:** `server.js` me `app.listen(3000)` karte ho aur `app.js` me Express instance banakar global middlewares (`express.json()`, `cors()`) attach karte ho.
*   **Spring Boot:** Spring Boot me embedded Apache Tomcat server in-built hota hai. Ek single class entry point hoti hai:
    ```java
    package com.example.app;

    import org.springframework.boot.SpringApplication;
    import org.springframework.boot.autoconfigure.SpringBootApplication;

    @SpringBootApplication // Configures Auto-Configuration, Component Scanning, and Property Loading
    public class AppApplication {
        public static void main(String[] args) {
            SpringApplication.run(AppApplication.class, args);
        }
    }
    ```

---

### 2. Har Feature Module ke Andar ki Files ka 1-to-1 Mapping

Jaise aapke paas `modules/movies/` ya `modules/bookings/` hai, Spring Boot me woh package ban jata hai: `com.example.app.modules.booking`.

#### (A) `routes.js` + `controller.js` ➔ `*Controller.java`
Express me aap routes alag file me likhte ho aur controller alag file me. Spring Boot me `@RestController` aur `@RequestMapping` dono milkar Controller + Routing ka kaam karte hain:

```java
// modules/booking/BookingController.java
package com.example.app.modules.booking;

import com.example.app.common.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/bookings") // Node: router.use('/api/v1/bookings', ...)
public class BookingController {

    private final BookingService bookingService;

    // Constructor Injection (IoC / Dependency Injection)
    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    // Node: router.post('/', validate(createBookingSchema), bookingController.createBooking)
    @PostMapping
    public ResponseEntity<ApiResponse<BookingResponse>> createBooking(
            @Valid @RequestBody BookingCreateRequest request) {
        
        BookingResponse response = bookingService.createBooking(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Booking created successfully", response));
    }

    // Node: router.get('/:id', bookingController.getBookingById)
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<BookingResponse>> getBookingById(@PathVariable Long id) {
        BookingResponse response = bookingService.getBookingById(id);
        return ResponseEntity.ok(ApiResponse.success(response));
    }
}
```

#### (B) `service.js` ➔ `*Service.java` & `*ServiceImpl.java`
*   Node.js me aap `booking.service.js` me business rules aur transactions likhte ho.
*   Spring Boot me **Interface-driven design (SOLID ka Dependency Inversion Principle)** follow kiya jata hai.
*   Transactions ke liye Sequelize ke `sequelize.transaction()` ke badle `@Transactional` annotation lagta hai:

```java
// modules/booking/BookingService.java (Interface)
public interface BookingService {
    BookingResponse createBooking(BookingCreateRequest request);
    BookingResponse getBookingById(Long id);
}

// modules/booking/BookingServiceImpl.java (Implementation)
@Service
@Transactional // Puri method atomic transaction me run hogi (ACID)
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;

    public BookingServiceImpl(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    @Override
    public BookingResponse createBooking(BookingCreateRequest request) {
        // Business logic, seat locking check, price calculation...
        Booking booking = new Booking(request.showId(), request.userId(), request.seatNumber());
        Booking saved = bookingRepository.save(booking);
        return BookingResponse.fromEntity(saved);
    }

    @Override
    @Transactional(readOnly = true) // Read performance optimization
    public BookingResponse getBookingById(Long id) {
        return bookingRepository.findById(id)
                .map(BookingResponse::fromEntity)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with ID: " + id));
    }
}
```

#### (C) `repository.js` ➔ `*Repository.java` (Spring Data JPA)
*   Node.js Sequelize me: `Booking.findAll({ where: { userId } })`
*   Spring Boot me: Bas ek Interface banate hain! Spring Data JPA method name dekh kar automatically SQL generate kar deta hai:

```java
// modules/booking/BookingRepository.java
package com.example.app.modules.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    // Spring generates: SELECT * FROM bookings WHERE user_id = ?
    List<Booking> findByUserId(Long userId);

    // Spring generates: SELECT COUNT(*) > 0 FROM bookings WHERE show_id = ? AND seat_number = ?
    boolean existsByShowIdAndSeatNumber(Long showId, String seatNumber);
}
```

#### (D) `model.js` ➔ `*Entity.java` / `*.java` (JPA Entity)
Sequelize model definition ke badle Java me `@Entity` aur `@Table` use hota hai:

```java
// modules/booking/Booking.java
package com.example.app.modules.booking;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "show_id", nullable = false)
    private Long showId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "seat_number", nullable = false, length = 10)
    private String seatNumber;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Booking() {} // JPA default constructor

    public Booking(Long showId, Long userId, String seatNumber) {
        this.showId = showId;
        this.userId = userId;
        this.seatNumber = seatNumber;
    }

    // Getters & Setters (Encapsulation)
    public Long getId() { return id; }
    public Long getShowId() { return showId; }
    public Long getUserId() { return userId; }
    public String getSeatNumber() { return seatNumber; }
}
```

#### (E) `validation.js` ➔ `*Request.java` (Java 17/21 Records + Bean Validation)
Node.js me Joi/Zod se schema validate karte ho (`Joi.object({ showId: Joi.number().required() })`). Spring Boot me hum **Java Records** ke upar Jakarta annotations lagate hain:

```java
// modules/booking/BookingCreateRequest.java
package com.example.app.modules.booking;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record BookingCreateRequest(
    @NotNull(message = "Show ID is mandatory")
    Long showId,

    @NotNull(message = "User ID is mandatory")
    Long userId,

    @NotBlank(message = "Seat number is mandatory")
    String seatNumber
) {}
```

#### (F) `formatter.js` ➔ `*Response.java` (Java Records DTO)
Node.js me `formatter.js` database record ko clean JSON me convert karta hai. Java me hum immutable Record DTO banate hain with static factory mapping:

```java
// modules/booking/BookingResponse.java
package com.example.app.modules.booking;

public record BookingResponse(
    Long id,
    Long showId,
    Long userId,
    String seatNumber
) {
    public static BookingResponse fromEntity(Booking booking) {
        return new BookingResponse(
            booking.getId(),
            booking.getShowId(),
            booking.getUserId(),
            booking.getSeatNumber()
        );
    }
}
```

---

### 3. Middlewares & Configs ka 1-to-1 Mapping

| Node.js Directory / File | Spring Boot Equivalent | Description |
| :--- | :--- | :--- |
| `src/config/db.js` | `src/main/resources/application.yml` | Spring Boot automatically HikariCP pool banata hai MySQL ke liye. Manual connection script nahi likhna padta. |
| `src/config/redis.js` | `com.example.app.config.RedisConfig.java` | `@Configuration` class jisme `RedisTemplate<String, Object>` bean configure hoti hai. |
| `src/config/env.js` | `@ConfigurationProperties` / `application.yml` | Typesafe environment variables injection. |
| `src/middlewares/auth.js` | `JwtAuthFilter.java` (`OncePerRequestFilter`) | Incoming request se Bearer token parse karke `SecurityContext` me set karta hai. |
| `src/middlewares/errorHandler.js` | `GlobalExceptionHandler.java` (`@RestControllerAdvice`) | Har uncaught exception ko catch karke uniform 400, 404, 500 JSON response deta hai. |
| `src/middlewares/rateLimiter.js` | Bucket4j / Redis Rate Limiter Filter | Endpoints par IP/User wise throttling lagane ke liye. |
| `src/utils/` | `com.example.app.common.util` | Helper classes (e.g. `DateTimeUtil.java`, `SecurityUtils.java`). |
| `db/migrations/` | `src/main/resources/db/migration/` | **Flyway** migration tool! (e.g., `V1__init_schema.sql`). |
| `package.json` | `build.gradle` (ya `pom.xml`) | Scripts, dependencies, plugins, and build lifecycle. |

---

## 📌 3. Request Lifecycle Flow: Node.js vs Spring Boot

```mermaid
sequenceDiagram
    autonumber
    actor Client
    participant Controller as @RestController (Express routes + controller)
    participant Validation as Jakarta Validation (Joi/Zod)
    participant Service as @Service (service.js business logic)
    participant Repository as @Repository (Sequelize repository.js)
    participant DB as MySQL Database

    Client->>Controller: HTTP POST /api/v1/bookings (JSON payload)
    Controller->>Validation: Validate @Valid BookingCreateRequest
    alt Validation fails
        Validation-->>Client: 400 Bad Request (via GlobalExceptionHandler)
    else Validation passes
        Controller->>Service: bookingService.createBooking(request)
        Note over Service: @Transactional boundary begins
        Service->>Repository: Check existsByShowIdAndSeatNumber()
        Repository->>DB: SELECT COUNT(*) ...
        DB-->>Repository: Result
        Service->>Repository: Save new Booking Entity
        Repository->>DB: INSERT INTO bookings ...
        DB-->>Repository: Saved Entity with ID
        Note over Service: @Transactional commits
        Service-->>Controller: BookingResponse DTO
        Controller-->>Client: 201 Created (ApiResponse<BookingResponse>)
    end
```

---

## 📌 4. Key Rules to Remember

1. **No `@Autowired` on Fields:** Hamesha constructor injection use karein (Lombok `@RequiredArgsConstructor` ya plain Java constructor).
2. **Records for DTOs:** Incoming payloads (`Request`) aur outgoing JSON (`Response`) ke liye Java 17/21 `record` use karein.
3. **No Entities to Frontend:** JPA Entity ko kabhi direct Controller se return mat karo! Hamesha DTO (`Response` record) me map karo.
4. **Transactions at Service Layer:** Controller me kabhi transactions na lagayein, hamesha Service methods par `@Transactional` lagayein.
5. **Database Migrations:** Schema changes ke liye Flyway (`src/main/resources/db/migration/V1__...sql`) use karein, jo Sequelize migrations ka exact alternative hai.

