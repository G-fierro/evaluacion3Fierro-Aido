# ---------- Etapa 1: compilación ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q package -DskipTests

# ---------- Etapa 2: imagen final ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S user && adduser -S -G user user

COPY --from=build --chown=user:user /app/target/*.jar app.jar

ENV APP_ENV=production
EXPOSE 3001

USER user

ENTRYPOINT ["java", "-jar", "app.jar"]