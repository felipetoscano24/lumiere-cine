FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# El plan gratis tiene 512 MB
CMD ["java", "-XX:MaxRAMPercentage=65", "-Xss512k", "-jar", "app.jar"]
