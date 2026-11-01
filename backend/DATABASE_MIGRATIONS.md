# Database Migration & Schema Guard Architecture

## 1. Overview & Core Safety Invariant

To prevent unintended, silent database migrations against the primary database (`pomegranate_db`), automatic migration on default application startup is **disabled by default**.

- **Normal Startup Behavior**: Spring Boot starts with `spring.flyway.enabled: false`. It connects to PostgreSQL and uses Hibernate JPA validation (`spring.jpa.hibernate.ddl-auto: validate`) to strictly verify that the database schema matches the entity definitions without altering or mutating any database structures.
- **Explicit Migration Activation**: Database migrations are decoupled from application startup and require deliberate, conscious execution via designated migration mechanisms.
- **Safety Protections**: Destructive schema wipe (`flyway:clean`) is permanently blocked via `<cleanDisabled>true</cleanDisabled>`.

---

## 2. Spring Boot Profile & Configuration Hierarchy

| Configuration File | Target Environment | Flyway `enabled` | DDL Auto | Notes |
| :--- | :--- | :---: | :---: | :--- |
| `application.yml` | Default / PostgreSQL | `${FLYWAY_ENABLED:false}` | `validate` | Safe default. Never migrates automatically. |
| `application-migrate.yml` | Migration Profile | `true` | `validate` | Deliberate migration profile for explicit runs. |
| `application-dev.yml` | Local Dev (In-Memory H2) | `true` | `none` | In-memory ephemeral DB auto-builds schema. |
| `application-test.yml` | Unit/Integration Tests | `true` | `none` | Ephemeral test memory DB auto-builds schema. |

---

## 3. Explicit Migration Execution Mechanisms

### Mechanism 1: Maven Flyway Plugin (Recommended for CLI & CI/CD)

The backend Maven POM includes `flyway-maven-plugin` configured with PostgreSQL support:

1. **Inspect Migration Status (Read-Only)**:
   ```powershell
   mvn flyway:info
   ```
   *Displays all applied and pending migrations with versions, checksums, and execution timestamps.*

2. **Validate Applied Migrations (Read-Only)**:
   ```powershell
   mvn flyway:validate
   ```
   *Validates checksums of applied migrations against the classpath SQL files without modifying the database.*

3. **Deliberately Apply Pending Migrations**:
   ```powershell
   mvn flyway:migrate
   ```
   *Applies pending migrations up to the latest version in `db/migration`.*

4. **Target a Specific Database or Environment**:
   ```powershell
   mvn flyway:info "-Ddb.name=pomegranate_db" "-Ddb.host=localhost" "-Ddb.port=5432"
   mvn flyway:migrate "-Ddb.name=pomegranate_db"
   ```

---

### Mechanism 2: Spring Boot `migrate` Profile

To run migrations through Spring Boot directly:

- **Via Maven Spring Boot Plugin**:
  ```powershell
  mvn spring-boot:run -Dspring-boot.run.profiles=default,migrate
  ```

- **Via Packaged JAR / Production Runner**:
  ```bash
  java -jar backend.jar --spring.profiles.active=default,migrate
  ```

---

### Mechanism 3: Environment Variable Override

In containerized or production orchestrators (Docker, Kubernetes, systemd):

```bash
# Explicitly enable Flyway for a one-off migration job / init container:
export FLYWAY_ENABLED=true
java -jar backend.jar
```

For standard worker / API containers, leave `FLYWAY_ENABLED` unset or set to `false`.

---

## 4. Production Deployment & Release Best Practices

1. **Step 1 — Pre-Deployment Validation**:
   ```bash
   mvn flyway:validate
   ```
   *Ensures the target database has not drifted and that existing migration checksums match.*

2. **Step 2 — Status Inspection**:
   ```bash
   mvn flyway:info
   ```
   *Confirms the exact list of pending migrations before applying.*

3. **Step 3 — Deliberate Schema Migration**:
   ```bash
   mvn flyway:migrate
   ```
   *Applies pending versioned migrations in a single dedicated migration step.*

4. **Step 4 — Application Service Startup**:
   ```bash
   java -jar backend.jar --spring.profiles.active=default
   ```
   *Starts application instances with Flyway disabled. Instances run Hibernate `validate` to confirm the required schema is present before serving traffic.*
