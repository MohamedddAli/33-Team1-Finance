# This is a generic Dockerfile that could be used for any service if configured via ARGs.
# However, each service now has its own Dockerfile in its directory.
# This file is kept for reference or generic builds.
FROM eclipse-temurin:25-jre-alpine
VOLUME /tmp
ARG JAR_FILE
COPY ${JAR_FILE} app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app.jar"]
