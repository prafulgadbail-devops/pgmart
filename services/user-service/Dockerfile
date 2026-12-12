# ---------- STAGE 1: BUILD JAVA APPLICATION ----------
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline

COPY src ./src

RUN mvn clean package -DskipTests


# ---------- STAGE 2: RUN JAVA APPLICATION ----------
FROM eclipse-temurin:21-jre-alpine AS run

# Install the latest Alpine security fixes
RUN apk upgrade --no-cache

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "app.jar"]