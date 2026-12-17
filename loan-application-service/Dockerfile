# Two stages: build the JAR with Maven, then copy only the JAR into a small Java runtime image.
# Build context = this folder (loan-application-service). Tests are skipped here: they need a MySQL
# test database and are run separately with "mvn test".

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# The cache mount keeps downloaded libraries between builds, so rebuilds are fast.
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
# Don't run as root inside the container.
RUN groupadd --system app && useradd --system --gid app app
COPY --from=build /app/target/*.jar app.jar
USER app
EXPOSE 8082
# Use up to 75% of the container's memory limit for the Java heap.
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
