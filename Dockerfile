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

# Listen on all interfaces inside the container so -p 8090:8090 works
ENV HOST=0.0.0.0 \
    PORT=8090
EXPOSE 8090

# Default: website  -> docker run -p 8090:8090 <image>   then open http://localhost:8090
# Console report     -> docker run --rm <image> --report
# Console input      -> docker run --rm -it <image> --interactive
ENTRYPOINT ["java", "-jar", "app.jar"]
