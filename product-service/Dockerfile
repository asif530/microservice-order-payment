# Build context: project root (Order-Service/)
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /app

COPY pom.xml ./pom.xml
COPY product-service/pom.xml ./product-service/pom.xml
COPY config-server/pom.xml ./config-server/pom.xml
COPY eureka-server/pom.xml ./eureka-server/pom.xml
COPY mock-payment-vendor/pom.xml ./mock-payment-vendor/pom.xml
COPY payment-service/pom.xml ./payment-service/pom.xml

RUN mvn -pl product-service -am dependency:go-offline -q

COPY product-service/src ./product-service/src
RUN mvn -pl product-service -am package -DskipTests -q

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S appgroup && adduser -S appuser -G appgroup
USER appuser

COPY --from=builder /app/product-service/target/*.jar app.jar

EXPOSE 8086

ENTRYPOINT ["java", \
  "-XX:+UseContainerSupport", \
  "-XX:MaxRAMPercentage=75.0", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-jar", "app.jar"]
