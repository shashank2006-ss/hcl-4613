FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
ARG MODULE_DIR
WORKDIR /build

COPY ${MODULE_DIR}/pom.xml ./pom.xml
RUN mvn -B -q dependency:go-offline

COPY ${MODULE_DIR}/src ./src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=builder /build/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
