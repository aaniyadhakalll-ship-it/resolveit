# Builds the backend into a small container image for deployment (e.g. Render, Railway, Fly.io).
#
# Stage 1 uses a full Maven + JDK image to compile. Stage 2 copies only the finished .jar into a
# slim Java runtime image, so the deployed image has no build tools in it.
# Tests are skipped here because CI (GitHub Actions) runs them before anything is deployed.

FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
# Run as a normal user, not root: a basic container security practice.
RUN useradd --system --uid 1001 resolveit
COPY --from=build /app/target/resolveit-backend-1.0.0.jar app.jar
USER resolveit
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
