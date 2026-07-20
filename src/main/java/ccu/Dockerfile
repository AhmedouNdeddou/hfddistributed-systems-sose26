FROM eclipse-temurin:17-jdk-alpine
WORKDIR /app
COPY target/connected-cars-1.0-SNAPSHOT.jar app.jar
EXPOSE 8080
EXPOSE 5005/udp
CMD ["java", "-cp", "app.jar", "ccu.CCUReceiver"]