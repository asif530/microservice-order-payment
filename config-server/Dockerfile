# Build context: project root (Order-Service/)
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app

# Copy parent pom + module pom for dependency resolution (layer cache)
COPY pom.xml ./pom.xml
COPY config-server/pom.xml ./config-server/pom.xml

# Resolve dependencies before copying source (improves Docker layer caching)
RUN mvn -pl config-server -am dependency:go-offline -q

# Copy source and build
COPY config-server/src ./config-server/src
RUN mvn -pl config-server -am package -DskipTests -q

# ── Runtime stage ─────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Non-root user for security
RUN addgroup -S appgroup && adduser -S appuser -G appgroup
USER appuser

COPY --from=builder /app/config-server/target/*.jar app.jar

EXPOSE 8888

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
