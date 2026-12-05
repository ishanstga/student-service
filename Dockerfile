# ---------- Stage 1: build ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

# Copy only the pom first so dependency downloads are cached between builds
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# Copy the source and build the jar
COPY src ./src
RUN mvn -B -q clean package -DskipTests

# ---------- Stage 2: runtime ----------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Create an unprivileged system user and group
RUN addgroup -S spring && adduser -S spring -G spring

# Copy only the built jar from the build stage, owned by the unprivileged user
COPY --from=build --chown=spring:spring /build/target/app.jar app.jar

# Drop root privileges for everything that runs from here on
USER spring

EXPOSE 8080

# Keep the JVM memory small enough for a 1 GiB t3.micro
ENV JAVA_OPTS="-Xms128m -Xmx384m"

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
