# Image de l'application, construite sur le serveur par deploy/deploy.sh (voir deploy/README.md).
# Les tests ne tournent pas ici (testcontainers) : la CI les execute avant de declencher le deploiement.

FROM maven:3-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline
COPY src src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests -Djacoco.skip=true

FROM eclipse-temurin:17-jre
LABEL info.tomacla.biketeam.image=app
# Pas de TZ : la JVM doit rester en UTC, les colonnes timestamp de la base etant sans fuseau.
WORKDIR /app
COPY --from=build /src/target/biketeam.jar /app/biketeam.jar
EXPOSE 8080
# JAVA_OPTS (memoire...) vient de l'environnement ; les arguments du conteneur sont passes a Spring Boot.
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/biketeam.jar \"$@\"", "--"]
CMD ["--server.port=8080"]
