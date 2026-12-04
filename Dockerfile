FROM node:22-alpine AS frontend-build
WORKDIR /workspace/frontend
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ ./
COPY src/main/resources/templates/ui /workspace/src/main/resources/templates/ui
RUN npm run build

FROM maven:3.9-eclipse-temurin-17 AS application-build
WORKDIR /workspace
COPY pom.xml .
COPY src ./src
COPY --from=frontend-build /workspace/src/main/resources/static/app ./src/main/resources/static/app
RUN mvn -q -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=application-build /workspace/target/*.jar /app/app.jar
EXPOSE 10000
CMD ["sh", "-c", "java -Dserver.port=${PORT:-10000} -jar /app/app.jar"]
