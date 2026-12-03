FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -ntp package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN groupadd --system isaac && useradd --system --gid isaac isaac
COPY --from=build /app/target/*.jar /app/app.jar
USER isaac
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app/app.jar"]
