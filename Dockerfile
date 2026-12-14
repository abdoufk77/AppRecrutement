# ---- Étape 1 : compiler avec Maven ----
FROM maven:3.9-eclipse-temurin-17 AS build
ARG SERVICE
WORKDIR /workspace
COPY . .
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -pl ${SERVICE} -am clean package -DskipTests

# ---- Étape 2 : image finale légère ----
FROM eclipse-temurin:17-jre-alpine
ARG SERVICE
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /workspace/${SERVICE}/target/*.jar app.jar
USER app
ENTRYPOINT ["java", "-jar", "app.jar"]