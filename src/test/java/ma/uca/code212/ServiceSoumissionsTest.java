package ma.uca.code212;

import org.junit.jupiter.api.Test;

import static ma.uca.code212.Demo.*;
import static org.junit.jupiter.api.Assertions.*;

class ServiceSoumissionsTest {
    private final ServiceSoumissions service = new ServiceSoumissions();

    @Test
    void nouvelleSoumissionEstEnVerifying() {
        assertEquals(Statut.VERIFYING, service.soumettre("code212", "V1", SHA_V1).statut());
    }

    @Test
    void buildEchoueDonneToFixEtBuildReussiDonneVerified() {
        var v1 = service.soumettre("code212", "V1", SHA_V1);
        var v2 = service.soumettre("code212", "V2", SHA_V2);
        assertEquals(Statut.TO_FIX, service.enregistrerBuild(v1.id(), SHA_V1, 1, false).statut());
        assertEquals(Statut.VERIFIED, service.enregistrerBuild(v2.id(), SHA_V2, 2, true).statut());
    }

    @Test
    void buildAssocieAUnAutreShaEstRefuse() {
        var v2 = service.soumettre("code212", "V2", SHA_V2);
        assertThrows(IllegalArgumentException.class, () -> service.enregistrerBuild(v2.id(), SHA_V1, 2, true));
        assertEquals(Statut.VERIFYING, service.trouver(v2.id()).statut());
    }

    @Test
    void labelRefuseTantQueLaVersionNEstPasReady() {
        var v2 = service.soumettre("code212", "V2", SHA_V2);
        service.enregistrerBuild(v2.id(), SHA_V2, 2, true);
        assertThrows(IllegalStateException.class, () -> service.attribuerLabel(v2.id()));
    }

    @Test
    void parcoursCompletV1V2V3() {
        var finale = Demo.executer().lister();
        assertEquals(Statut.TO_FIX, finale.get(0).statut());
        assertEquals(Statut.READY, finale.get(1).statut());
        assertTrue(finale.get(1).label());
        assertEquals(DIGEST_V2, finale.get(1).digest());
        assertEquals(Statut.DEPLOY_FAILED, finale.get(2).statut());
        assertFalse(finale.get(2).label());
    }
}
