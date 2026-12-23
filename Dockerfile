# ---------- build stage: compile and package the jar ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---------- run stage: small image with only the JRE and the jar ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --create-home sms && mkdir -p /app/uploads /app/backups && chown -R sms /app
USER sms
COPY --from=build /app/target/student-management-system-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
