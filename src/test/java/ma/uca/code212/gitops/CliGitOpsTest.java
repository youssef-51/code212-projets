package ma.uca.code212.gitops;

import ma.uca.code212.provenance.ManifesteProvenance;
import ma.uca.code212.provenance.RegistreFactice;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** La modification GitOps ne declare jamais qu'un digest : celui du registre ou celui du manifeste verifie. */
class CliGitOpsTest {
    private static final String ZERO = "localhost:5000/code212-projets@sha256:" + "0".repeat(64);
    private static final String DIGEST = "sha256:" + "a".repeat(64);
    private static final String SHA = "2".repeat(40);

    private static Path manifeste() throws Exception {
        return Files.writeString(Files.createTempFile("deployment", ".yaml"), "      image: " + ZERO + "\n");
    }

    private static int lancer(String... args) throws Exception {
        return CliGitOps.executer(args, new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8));
    }

    @Test
    void fixerTagDeclareLeDigestLuDansLeRegistre() throws Exception {
        Path yaml = manifeste();
        try (var registre = new RegistreFactice()) {
            registre.publier("code212-projets", "222222222222", DIGEST);
            assertEquals(0, lancer("fixer-tag", yaml.toString(), "localhost:5000", "code212-projets", "222222222222", registre.base()));
        }
        assertEquals("localhost:5000/code212-projets@" + DIGEST, ManifesteDeploiement.lireImage(Files.readString(yaml)));
    }

    @Test
    void fixerDeclareLeDigestDuManifesteDeProvenance() throws Exception {
        Path yaml = manifeste();
        var provenance = new ManifesteProvenance(SHA, 7, "code212-projets", "222222222222", DIGEST, "b".repeat(64), "JAR seul");
        Path json = Files.writeString(Files.createTempFile("provenance", ".json"), provenance.versJson());
        assertEquals(0, lancer("fixer", yaml.toString(), "localhost:5000", json.toString()));
        assertEquals("localhost:5000/code212-projets@" + DIGEST, ManifesteDeploiement.lireImage(Files.readString(yaml)));
    }
}
