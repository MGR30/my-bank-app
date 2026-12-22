FROM maven:3.9.12-eclipse-temurin-21 AS build
WORKDIR /build

COPY pom.xml .
RUN mvn -N install -DskipTests

COPY cash/pom.xml cash/
COPY cash/src cash/src

RUN mvn -f cash/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/cash/target/*.jar app.jar
EXPOSE 8084
ENTRYPOINT ["java", "-jar", "/app/app.jar"]