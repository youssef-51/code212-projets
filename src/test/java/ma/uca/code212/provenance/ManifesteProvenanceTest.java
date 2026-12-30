package ma.uca.code212.provenance;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ManifesteProvenanceTest {
    static final String SHA = "2".repeat(40);
    static final String DIGEST = "sha256:" + "a".repeat(64);
    static final String SBOM = "b".repeat(64);

    @Test
    void leManifesteSeRelitIdentique() {
        var m = new ManifesteProvenance(SHA, 7, "code212-projets", "222222222222", DIGEST, SBOM, "JAR seul");
        assertEquals(m, ManifesteProvenance.depuisJson(m.versJson()));
    }

    @Test
    void unDigestMalFormeEstRefuse() {
        assertThrows(IllegalArgumentException.class,
            () -> new ManifesteProvenance(SHA, 7, "code212-projets", "t", "sha256:abc", SBOM, "JAR seul"));
    }

    @Test
    void unManifesteIncompletEstRefuse() {
        assertThrows(IllegalArgumentException.class, () -> ManifesteProvenance.depuisJson("{\"commit\": \"" + SHA + "\"}"));
    }
}
