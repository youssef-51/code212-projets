# Image du JAR construit par "mvn clean verify". Le service ecoute sur le port 8080 dans le conteneur.
# Chantier 03 : deux arguments de construction. COMMIT_SHA lie l'image au commit (etiquette OCI) ;
# VARIANTE ne sert qu'a fabriquer une image differente pour le cas refuse.
FROM eclipse-temurin:17-jre
ARG COMMIT_SHA=inconnu
ARG VARIANTE=normale
LABEL org.opencontainers.image.revision=$COMMIT_SHA
LABEL ma.uca.code212.variante=$VARIANTE
WORKDIR /app
COPY target/code212-projets-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar", "8080"]
