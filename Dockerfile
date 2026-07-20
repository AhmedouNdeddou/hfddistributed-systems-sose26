FROM eclipse-temurin:17-jdk-alpine
WORKDIR /app
COPY target/connected-cars-1.0-SNAPSHOT.jar app.jar
EXPOSE 5005/udp
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]