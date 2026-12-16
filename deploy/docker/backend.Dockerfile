# syntax=docker/dockerfile:1
FROM --platform=$BUILDPLATFORM gradle:9.5.1-jdk21 AS build
WORKDIR /home/gradle/project
COPY --chown=gradle:gradle backend/settings.gradle backend/build.gradle ./
COPY --chown=gradle:gradle backend/src ./src
COPY --chown=gradle:gradle deploy/docker/Healthcheck.java ./Healthcheck.java
RUN --mount=type=cache,target=/home/gradle/.gradle,uid=1000,gid=1000 \
    gradle --no-daemon -Dorg.gradle.jvmargs="-Xmx768m -XX:MaxMetaspaceSize=384m" bootJar && \
    javac --release 21 -d /home/gradle/health Healthcheck.java

FROM eclipse-temurin:21-jre-jammy AS runtime
RUN groupadd --gid 10001 tunit && useradd --uid 10001 --gid tunit --no-create-home tunit
WORKDIR /app
COPY --from=build /home/gradle/project/build/libs/tunit-backend-0.1.0-SNAPSHOT.jar /app/tunit.jar
COPY --from=build /home/gradle/health /app/health
COPY backend/catalog /app/catalog
COPY --chmod=755 deploy/docker/backend-entrypoint.sh /app/entrypoint.sh
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["/app/entrypoint.sh"]
CMD ["serve"]
