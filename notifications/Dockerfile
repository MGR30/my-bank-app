FROM maven:3.9.12-eclipse-temurin-21 AS build
WORKDIR /build

COPY pom.xml .
RUN mvn -N install -DskipTests

COPY notifications/pom.xml notifications/
COPY notifications/src notifications/src

RUN mvn -f notifications/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/notifications/target/*.jar app.jar
EXPOSE 8086
ENTRYPOINT ["java", "-jar", "/app/app.jar"]