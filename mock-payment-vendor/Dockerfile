# Build context: project root (Order-Service/)
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app

COPY pom.xml ./pom.xml
COPY mock-payment-vendor/pom.xml ./mock-payment-vendor/pom.xml

RUN mvn -pl mock-payment-vendor -am dependency:go-offline -q

COPY mock-payment-vendor/src ./mock-payment-vendor/src
RUN mvn -pl mock-payment-vendor -am package -DskipTests -q

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup
USER appuser

COPY --from=builder /app/mock-payment-vendor/target/*.jar app.jar

EXPOSE 8099

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
