# syntax=docker/dockerfile:1

# Build stage: Maven (wrapper) on Temurin 21 JDK.
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -q -B dependency:go-offline
COPY src src
# Tests run in CI and locally (./mvnw test); the image build only packages the jar.
RUN ./mvnw -q -B -DskipTests package && cp target/hospital-management-*.jar app.jar

# Runtime stage: JRE only, non-root user.
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system app && useradd --system --gid app --no-create-home app
COPY --from=build --chown=app:app /workspace/app.jar app.jar
USER app
# Pick the profile at run time, e.g. -e SPRING_PROFILES_ACTIVE=dev. Secrets come from the environment.
# JAVA_OPTS is sized for a 1 GB VM (Fly.io): heap = 75% of the container memory.
ENV SPRING_PROFILES_ACTIVE=prod \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+UseSerialGC -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
