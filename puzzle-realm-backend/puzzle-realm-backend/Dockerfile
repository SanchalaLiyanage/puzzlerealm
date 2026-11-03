FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-jammy
WORKDIR /app
RUN groupadd --system puzzlerealm && useradd --system --gid puzzlerealm --home-dir /app puzzlerealm
COPY --from=build /workspace/target/puzzle-realm-backend-*.jar /app/app.jar
USER puzzlerealm
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0 -XX:InitialRAMPercentage=25.0"
ENTRYPOINT ["java","-jar","/app/app.jar"]
