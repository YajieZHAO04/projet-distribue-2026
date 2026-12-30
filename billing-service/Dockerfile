FROM gradle:9.9.2-jdk21-noble AS builder
WORKDIR /app
COPY build.gradle settings.gradle ./
COPY src ./src
RUN gradle clean bootJar -x test --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app

RUN groupadd --gid 10001 appgroup \
    && useradd --uid 10001 --gid appgroup --shell /usr/sbin/nologin --create-home appuser \
    && mkdir -p /data/receipts \
    && chown -R appuser:appgroup /app /data/receipts

COPY --from=builder --chown=appuser:appgroup /app/build/libs/*.jar app.jar

USER 10001
VOLUME ["/data/receipts"]
EXPOSE 8081 9090

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
