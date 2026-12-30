package ma.uca.code212.provenance;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Rejoue ce que fait le Jenkinsfile : publier, etablir le manifeste, verifier (cas accepte puis refuse). */
class CliProvenanceTest {
    private static final String SHA = "2".repeat(40);
    private static final String DIGEST = "sha256:" + "a".repeat(64);

    private static String lancer(int attendu, String... args) throws Exception {
        var tampon = new ByteArrayOutputStream();
        int code = CliProvenance.executer(args, new PrintStream(tampon, true, StandardCharsets.UTF_8));
        assertEquals(attendu, code, tampon.toString(StandardCharsets.UTF_8));
        return tampon.toString(StandardCharsets.UTF_8).trim();
    }

    @Test
    void casAccepteEnsuiteCasRefuseSiLImageEstRemplacee() throws Exception {
        Path dossier = Files.createTempDirectory("provenance");
        Path bom = Files.writeString(dossier.resolve("bom.json"), "{\"bomFormat\":\"CycloneDX\"}");
        Path manifeste = dossier.resolve("provenance.json");
        try (var registre = new RegistreFactice()) {
            registre.publier("code212-projets", "222222222222", DIGEST);

            assertEquals(DIGEST, lancer(0, "digest", registre.base(), "code212-projets", "222222222222"));
            lancer(0, "manifeste", manifeste.toString(), SHA, "7", "code212-projets", "222222222222", DIGEST, bom.toString());

            assertTrue(lancer(0, "verifier", manifeste.toString(), registre.base(), SHA, bom.toString())
                .startsWith("ACCEPTE"));

            registre.publier("code212-projets", "222222222222", "sha256:" + "c".repeat(64));
            assertTrue(lancer(1, "verifier", manifeste.toString(), registre.base(), SHA, bom.toString())
                .startsWith("REFUSE"));
        }
    }
}
