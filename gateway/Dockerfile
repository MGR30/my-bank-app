FROM maven:3.9.15-eclipse-temurin-21 AS build
WORKDIR /build

COPY pom.xml .
RUN mvn -N install -DskipTests

COPY gateway/pom.xml gateway/
COPY gateway/src gateway/src

RUN mvn -f gateway/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/gateway/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]