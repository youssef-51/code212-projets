package ma.uca.code212.gitops;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ManifesteDeploiementTest {
    private static final String ANCIENNE = "localhost:5000/code212-projets@sha256:" + "a".repeat(64);
    private static final String NOUVELLE = "localhost:5000/code212-projets@sha256:" + "b".repeat(64);
    private static final String YAML = "spec:\n  containers:\n    - name: app\n      image: " + ANCIENNE + "\n      ports: []\n";

    @Test
    void litLImageDeclaree() {
        assertEquals(ANCIENNE, ManifesteDeploiement.lireImage(YAML));
    }

    @Test
    void remplaceSeulementLaLigneImage() {
        String resultat = ManifesteDeploiement.remplacerImage(YAML, NOUVELLE);
        assertEquals(YAML.replace(ANCIENNE, NOUVELLE), resultat);
        assertEquals(NOUVELLE, ManifesteDeploiement.lireImage(resultat));
    }

    @Test
    void uneImageParTagEstRefusee() {
        assertThrows(IllegalArgumentException.class,
            () -> ManifesteDeploiement.remplacerImage(YAML, "localhost:5000/code212-projets:latest"));
    }

    @Test
    void unManifesteSansImageEstRefuse() {
        assertThrows(IllegalArgumentException.class, () -> ManifesteDeploiement.lireImage("spec: {}\n"));
    }
}
