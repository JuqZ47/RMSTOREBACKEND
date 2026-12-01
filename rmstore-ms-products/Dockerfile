FROM eclipse-temurin:17-jdk-jammy AS compilacion
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw
COPY src/ src/
# verify ejecuta JUnit y exige la cobertura minima configurada en el POM.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp clean verify

FROM scratch AS reportes
COPY --from=compilacion /workspace/target/site/jacoco/ /jacoco/
COPY --from=compilacion /workspace/target/surefire-reports/ /surefire-reports/

FROM eclipse-temurin:17-jre-jammy AS ejecucion
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --gid 10001 rmstore \
    && useradd --uid 10001 --gid rmstore --no-create-home rmstore
WORKDIR /app
COPY --from=compilacion --chown=10001:10001 /workspace/target/rmstore-ms-products-1.0.0.jar app.jar
USER 10001:10001
ENV SERVER_HOST=0.0.0.0 SERVER_PORT=8081
EXPOSE 8081
HEALTHCHECK --interval=10s --timeout=5s --start-period=60s --retries=6 \
    CMD curl --fail --silent --max-time 4 http://127.0.0.1:8081/api/productos > /dev/null || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
