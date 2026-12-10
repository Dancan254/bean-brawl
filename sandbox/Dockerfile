# Throwaway sandbox for model-written code: compiled and tested here, never on the host JVM
FROM eclipse-temurin:25-jdk-alpine

ARG JUNIT_VERSION=6.1.3
ARG SPRING_VERSION=7.1.0
ARG MAVEN_CENTRAL=https://repo1.maven.org/maven2

RUN mkdir -p /opt/sandbox/lib && cd /opt/sandbox/lib \
 && wget -q "$MAVEN_CENTRAL/org/junit/platform/junit-platform-console-standalone/$JUNIT_VERSION/junit-platform-console-standalone-$JUNIT_VERSION.jar" \
 && for artifact in spring-core spring-beans spring-context spring-tx; do \
      wget -q "$MAVEN_CENTRAL/org/springframework/$artifact/$SPRING_VERSION/$artifact-$SPRING_VERSION.jar"; \
    done \
 && wget -q "$MAVEN_CENTRAL/org/jspecify/jspecify/1.0.0/jspecify-1.0.0.jar"

COPY run-tests.sh /opt/sandbox/run-tests.sh
RUN chmod 555 /opt/sandbox/run-tests.sh \
 && addgroup -S sandbox && adduser -S sandbox -G sandbox

USER sandbox
ENTRYPOINT ["/opt/sandbox/run-tests.sh"]
