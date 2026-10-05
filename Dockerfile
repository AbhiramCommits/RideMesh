FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S ridemesh && adduser -S ridemesh -G ridemesh
USER ridemesh
WORKDIR /app
COPY target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
