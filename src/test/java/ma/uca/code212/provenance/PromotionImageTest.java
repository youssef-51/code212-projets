package ma.uca.code212.provenance;

import ma.uca.code212.ServiceSoumissions;
import ma.uca.code212.Statut;
import org.junit.jupiter.api.Test;

import static ma.uca.code212.provenance.ManifesteProvenanceTest.*;
import static org.junit.jupiter.api.Assertions.*;

class PromotionImageTest {
    private final ServiceSoumissions service = new ServiceSoumissions();
    private final ManifesteProvenance manifeste =
        new ManifesteProvenance(SHA, 7, "code212-projets", "222222222222", DIGEST, SBOM, "JAR seul");

    private long versionVerifiee() {
        var s = service.soumettre("code212", "V2", SHA);
        service.enregistrerBuild(s.id(), SHA, 7, true);
        return s.id();
    }

    @Test
    void imageConformeEstAutoriseeEtLeDigestEstConserve() {
        long id = versionVerifiee();
        var s = PromotionImage.promouvoir(service, id, manifeste, DIGEST, SBOM);
        assertEquals(Statut.DEPLOYING, s.statut());
        assertEquals(DIGEST, s.digest());
    }

    @Test
    void imageSubstitueeEstRefuseeEtLaVersionResteVerified() {
        long id = versionVerifiee();
        String autre = "sha256:" + "c".repeat(64);
        assertThrows(ProvenanceRefusee.class, () -> PromotionImage.promouvoir(service, id, manifeste, autre, SBOM));
        var s = service.trouver(id);
        assertEquals(Statut.VERIFIED, s.statut());
        assertNull(s.digest());
    }
}
