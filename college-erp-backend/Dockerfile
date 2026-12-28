# ==============================================================================
# Multi-Stage Secure Dockerfile for College ERP Backend (Spring Boot 3 + Java 21)
# Implements Principle of Least Privilege, Non-Root execution & Multi-stage caching
# ==============================================================================

# ------------------------------------------------------------------------------
# Stage 1: Build & Dependency Resolution
# ------------------------------------------------------------------------------
FROM eclipse-temurin:21-jdk-jammy AS builder

WORKDIR /build

# Copy Maven wrapper and POM first for efficient Docker layer caching
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
# The checked-in wrapper may use Windows CRLF line endings; normalize it for Linux.
RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

# Copy application source code
COPY src/ ./src/

# Package executable JAR (skip tests during container build - tested in CI)
RUN ./mvnw clean package -DskipTests -B

# ------------------------------------------------------------------------------
# Stage 2: Hardened Production Runtime (JRE Only)
# ------------------------------------------------------------------------------
FROM eclipse-temurin:21-jre-jammy AS runner

# Create dedicated non-root application user and group (Least Privilege)
RUN groupadd --gid 10001 spring && \
    useradd --uid 10001 --gid spring --shell /bin/false --no-create-home spring

WORKDIR /app

# Install curl or wget for container health checks if needed
RUN apt-get update && \
    apt-get install -y --no-install-recommends wget curl && \
    rm -rf /var/lib/apt/lists/*

# Copy packaged JAR from builder stage
COPY --from=builder --chown=spring:spring /build/target/*.jar app.jar

# Switch to unprivileged non-root user
USER spring:spring

# Expose HTTP port
EXPOSE 8080

# Configure container-aware JVM memory options and random number generator
ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -XX:+UseG1GC -Djava.security.egd=file:/dev/./urandom -Dspring.profiles.active=prod"

# Healthcheck monitoring container status via Spring Boot Actuator
HEALTHCHECK --interval=30s --timeout=5s --start-period=30s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]

