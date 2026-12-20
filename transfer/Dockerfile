FROM maven:3.9.15-eclipse-temurin-21 AS build
WORKDIR /build

COPY pom.xml .
RUN mvn -N install -DskipTests

COPY transfer/pom.xml transfer/
COPY transfer/src transfer/src

RUN mvn -f transfer/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/transfer/target/*.jar app.jar
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "/app/app.jar"]