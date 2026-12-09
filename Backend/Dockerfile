# syntax=docker/dockerfile:1
FROM eclipse-temurin:21-jdk-noble AS build
WORKDIR /app
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre-noble
RUN groupadd --system --gid 10001 almavota \
    && useradd --system --uid 10001 --gid almavota --no-create-home almavota \
    && mkdir -p /data/uploads /data/adjuntos \
    && chown -R almavota:almavota /data
WORKDIR /app
COPY --from=build /app/target/AlmaVota-0.0.1-SNAPSHOT.jar app.jar
USER almavota
ENV ALMAVOTA_UPLOAD_DIR=/data/uploads \
    ALMAVOTA_ATTACHMENT_DIR=/data/adjuntos
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=60s --retries=10 \
  CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/8080' || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
