FROM node:24-alpine AS web
WORKDIR /web
COPY portfolioguard-web/package*.json ./
RUN npm ci
COPY portfolioguard-web/ ./
RUN npm run build
FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /build
COPY portfolioguard-api/pom.xml ./
RUN mvn -B dependency:go-offline
COPY portfolioguard-api/src ./src
COPY --from=web /web/dist ./src/main/resources/static
RUN mvn -B package -DskipTests
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=build --chown=app:app /build/target/portfolioguard-api-0.1.0.jar app.jar
USER app
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=45 -XX:InitialRAMPercentage=15 -XX:MaxMetaspaceSize=128m -XX:ReservedCodeCacheSize=48m -XX:MaxDirectMemorySize=32m -Xss512k -XX:ActiveProcessorCount=2 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]
