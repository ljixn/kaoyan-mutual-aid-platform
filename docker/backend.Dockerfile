FROM node:20-bookworm-slim AS frontend-build
WORKDIR /build/admin-ui
COPY admin-ui/package.json admin-ui/package-lock.json ./
RUN npm ci
COPY admin-ui/ ./
RUN npm run build

FROM maven:3.9.9-eclipse-temurin-8 AS backend-build
WORKDIR /build
ENV MAVEN_OPTS="-Dmaven.wagon.http.retryHandler.count=5 -Dmaven.wagon.http.retryHandler.interval=2000"
COPY postgraduate_mutual_platform/pom.xml postgraduate_mutual_platform/pom.xml
RUN mvn -B -f postgraduate_mutual_platform/pom.xml -DskipTests dependency:go-offline
COPY postgraduate_mutual_platform/ postgraduate_mutual_platform/
COPY --from=frontend-build /build/postgraduate_mutual_platform/src/main/resources/static/backend/ \
    postgraduate_mutual_platform/src/main/resources/static/backend/
RUN mvn -B -f postgraduate_mutual_platform/pom.xml -DskipTests package

FROM eclipse-temurin:8-jre
WORKDIR /app
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
RUN groupadd --system app && useradd --system --gid app --home-dir /app app \
    && mkdir -p /data/uploads && chown -R app:app /app /data/uploads
COPY --from=backend-build --chown=app:app /build/postgraduate_mutual_platform/target/Help_Postgraduate-0.0.1-SNAPSHOT.jar /app/app.jar
USER app
EXPOSE 8080
VOLUME ["/data/uploads"]
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
