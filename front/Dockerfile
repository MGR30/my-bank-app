FROM maven:3.9.15-eclipse-temurin-21 AS build
WORKDIR /build

COPY pom.xml .
RUN mvn -N install -DskipTests

COPY front/pom.xml front/
COPY front/src front/src

RUN mvn -f front/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /build/front/target/*.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "/app/app.jar"]