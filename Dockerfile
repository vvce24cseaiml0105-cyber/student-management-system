# ---------- Stage 1: build the jar with Maven ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

# Download dependencies first so Docker can cache this layer
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src ./src
# Tests already ran in the CircleCI build-and-test job before this image is built
RUN mvn -B -q package -DskipTests

# ---------- Stage 2: small runtime image ----------
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /build/target/engineering-result-system.jar app.jar

# Default: print the sample result report.
# Interactive: docker run -it <image> --interactive
ENTRYPOINT ["java", "-jar", "app.jar"]
