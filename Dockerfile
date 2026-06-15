FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /workspace

COPY pom.xml .
COPY src ./src

RUN mvn -DskipTests package

FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /workspace/target/yu-ai-agent-0.0.1-SNAPSHOT.jar app.jar
COPY --from=build /workspace/src/main/resources/fonts ./src/main/resources/fonts

EXPOSE 8123

ENTRYPOINT ["java", "-jar", "app.jar"]
