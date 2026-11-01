# =============================================================================
# Stage 1: Build JAR using Maven
# =============================================================================
FROM maven:3.9.6-eclipse-temurin-21-alpine AS builder

WORKDIR /build

# Copy POM and download dependencies to optimize layer caching
COPY pom.xml .
RUN mvn dependency:resolve -B

# Copy source code and build production artifact
COPY src ./src
RUN mvn clean package -DskipTests -B

# =============================================================================
# Stage 2: Lightweight Production JRE Image
# =============================================================================
FROM eclipse-temurin:21-jre-alpine

LABEL maintainer="PomeShield Team"
LABEL description="PomeShield Production Spring Boot Backend Service"

# Create unprivileged application user
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

# Create storage and log directories with proper permissions
RUN mkdir -p /app/storage/uploads /app/logs && chown -R appuser:appgroup /app

# Copy executable jar from builder stage
COPY --from=builder --chown=appuser:appgroup /build/target/backend-1.0.0.jar /app/app.jar

USER appuser

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD wget -q -O - http://localhost:8080/actuator/health > /dev/null || exit 1

ENTRYPOINT ["java", \
  "-XX:+UseG1GC", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "/app/app.jar"]
