# Image du JAR construit par "mvn clean verify". Le service ecoute sur 127.0.0.1 dans le conteneur
# par defaut : voir README (chantier 03) pour l'adapter si besoin d'un acces exterieur.
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/code212-projets-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar", "8080"]
