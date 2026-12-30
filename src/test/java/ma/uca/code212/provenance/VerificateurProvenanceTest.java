package ma.uca.code212.provenance;

import org.junit.jupiter.api.Test;

import static ma.uca.code212.provenance.ManifesteProvenanceTest.*;
import static org.junit.jupiter.api.Assertions.*;

class VerificateurProvenanceTest {
    private final ManifesteProvenance manifeste =
        new ManifesteProvenance(SHA, 7, "code212-projets", "222222222222", DIGEST, SBOM, "JAR seul");

    @Test
    void imageIdentiqueAuBuildValideEstAcceptee() {
        assertDoesNotThrow(() -> VerificateurProvenance.verifier(manifeste, SHA, DIGEST, SBOM));
    }

    @Test
    void imageDifferenteEstRefusee() {
        String autre = "sha256:" + "c".repeat(64);
        var e = assertThrows(ProvenanceRefusee.class, () -> VerificateurProvenance.verifier(manifeste, SHA, autre, SBOM));
        assertTrue(e.getMessage().contains("different du digest attendu"));
    }

    @Test
    void manifesteDunAutreCommitEstRefuse() {
        assertThrows(ProvenanceRefusee.class, () -> VerificateurProvenance.verifier(manifeste, "3".repeat(40), DIGEST, SBOM));
    }

    @Test
    void sbomModifieEstRefuse() {
        assertThrows(ProvenanceRefusee.class, () -> VerificateurProvenance.verifier(manifeste, SHA, DIGEST, "d".repeat(64)));
    }
}
