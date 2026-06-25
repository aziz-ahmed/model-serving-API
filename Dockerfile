# Stage 1: Build
FROM maven:3.9.5-eclipse-temurin-21 AS builder
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -q
COPY src ./src
RUN mvn package -DskipTests -q

# Stage 2: Run
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
COPY --from=builder /app/target/ml-serving-engine-1.0.0.jar app.jar
COPY models ./models
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
