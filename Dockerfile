# Build stage: not alpine, because the Kotlin/Wasm build downloads glibc-only Node and Binaryen
FROM eclipse-temurin:25-jdk AS builder
# The Node that Kotlin/Wasm downloads needs libatomic, which the JDK image leaves out
RUN apt-get update && apt-get install -y --no-install-recommends libatomic1 && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY gradlew settings.gradle.kts build.gradle.kts gradle.properties ./
COPY gradle gradle
COPY third-party third-party
COPY ui-shared ui-shared
COPY ui-frontend ui-frontend
COPY app app
RUN ./gradlew --no-daemon :app:bootJar -x test

# Runtime stage
FROM eclipse-temurin:25-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=builder /app/app/build/libs/*.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
