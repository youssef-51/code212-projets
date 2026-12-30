package ma.uca.code212.provenance;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RegistreClientTest {
    private static final String DIGEST = "sha256:" + "a".repeat(64);

    @Test
    void litLeDigestDuTagDansLeRegistre() throws Exception {
        try (var registre = new RegistreFactice()) {
            registre.publier("code212-projets", "abc123", DIGEST);
            assertEquals(DIGEST, new RegistreClient(registre.base()).digestDuTag("code212-projets", "abc123"));
            assertTrue(registre.dernierAccept.contains("application/vnd.oci.image.manifest.v1+json"));
        }
    }

    @Test
    void imageAbsenteEstRefusee() throws Exception {
        try (var registre = new RegistreFactice()) {
            assertThrows(ProvenanceRefusee.class,
                () -> new RegistreClient(registre.base()).digestDuTag("code212-projets", "inconnu"));
        }
    }
}
