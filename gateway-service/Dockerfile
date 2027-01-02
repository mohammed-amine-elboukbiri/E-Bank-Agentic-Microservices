# Image d'execution : le jar est construit avant avec ./mvnw package (voir build-all.cmd / build-all.sh)
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY target/*.jar app.jar
EXPOSE 9999
ENTRYPOINT ["java", "-jar", "app.jar"]
