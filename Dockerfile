FROM maven:3.9.11-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
COPY proto proto
COPY common common
COPY gateway-service gateway-service
COPY user-service user-service
COPY group-service group-service
COPY org-service org-service
ARG MODULE
RUN mvn -pl ${MODULE} -am -DskipTests package

FROM eclipse-temurin:17-jre
ARG MODULE
WORKDIR /app
COPY --from=build /src/${MODULE}/target/${MODULE}-0.1.0-SNAPSHOT.jar /app/app.jar
EXPOSE 18080 18081 18082 18083 19091
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
