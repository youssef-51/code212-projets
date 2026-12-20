# Code 212 Projets - socle

Plateforme de suivi des versions soumises au Centre Code 212 (projet de classe 02).
Le socle reprend la structure technique du projet 1 (Maven, Java 17, JUnit 5, serveur HTTP local, Jenkinsfile)
mais son domaine est propre : les soumissions de versions. Ce n'est pas le ZIP de l'enonce : a preciser dans le rapport.

## Contenu
- `Statut`, `Soumission`, `ServiceSoumissions` : workflow VERIFYING / TO_FIX / VERIFIED / DEPLOYING / READY / DEPLOY_FAILED
- `Demo` : V1 (build echoue), V2 (READY + Product Label), V3 (DEPLOY_FAILED)
- routes `/health` et `/soumissions`
- `store/` + `db/migration` : chantier 01 (PostgreSQL, Flyway, Testcontainers)
- `Dockerfile` (chantiers 03 a 05)
- `data/evenements.csv` et `scripts/delai_livraison.py` : chantier 06

## Commandes
```sh
mvn -B clean verify            # tests unitaires + tests PostgreSQL (Docker requis)
mvn -B clean verify -DskipITs  # sans Docker : ignore uniquement les tests *IT
java -jar target/code212-projets-1.0.0.jar 8080
python scripts/delai_livraison.py data/evenements.csv
```
