FROM node:20-bookworm-slim AS frontend-build
WORKDIR /build/admin-ui
COPY admin-ui/package.json admin-ui/package-lock.json ./
RUN npm ci
COPY admin-ui/ ./
RUN npm run build

FROM maven:3.9.9-eclipse-temurin-8 AS backend-build
WORKDIR /build
ENV MAVEN_OPTS="-Dmaven.wagon.http.retryHandler.count=6 -Dmaven.wagon.http.retryHandler.interval=3000 -Dmaven.wagon.http.retryHandler.requestSentEnabled=true"
COPY docker/maven-settings.xml /opt/maven/docker-settings.xml
COPY postgraduate_mutual_platform/pom.xml postgraduate_mutual_platform/pom.xml
# Retry inside the same RUN layer so partially downloaded dependencies in /root/.m2 are kept across attempts.
RUN for attempt in 1 2 3 4 5; do \
        if mvn -B -s /opt/maven/docker-settings.xml -f postgraduate_mutual_platform/pom.xml -DskipTests dependency:go-offline; then \
            break; \
        fi; \
        if [ "$attempt" -eq 5 ]; then exit 1; fi; \
        echo "Maven go-offline attempt ${attempt} failed (likely transient 429), waiting before retry..."; \
        sleep $((attempt * 20)); \
    done
COPY postgraduate_mutual_platform/ postgraduate_mutual_platform/
COPY --from=frontend-build /build/postgraduate_mutual_platform/src/main/resources/static/backend/ \
    postgraduate_mutual_platform/src/main/resources/static/backend/
RUN for attempt in 1 2 3 4 5; do \
        if mvn -B -s /opt/maven/docker-settings.xml -f postgraduate_mutual_platform/pom.xml -DskipTests package; then \
            break; \
        fi; \
        if [ "$attempt" -eq 5 ]; then exit 1; fi; \
        echo "Maven package attempt ${attempt} failed (likely transient 429), waiting before retry..."; \
        sleep $((attempt * 20)); \
    done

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
