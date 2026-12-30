package ma.uca.code212.build;

import ma.uca.code212.ServiceSoumissions;
import ma.uca.code212.Statut;
import org.junit.jupiter.api.Test;

import static ma.uca.code212.Demo.SHA_V1;
import static ma.uca.code212.Demo.SHA_V2;
import static org.junit.jupiter.api.Assertions.*;

/** Test METIER, a cote du test de contrat : un resultat dont le SHA differe de la soumission est refuse. */
class SuiviBuildTest {
    private final ServiceSoumissions soumissions = new ServiceSoumissions();

    @Test
    void refuseUnResultatDontLeShaDiffereDeLaSoumission() {
        var v2 = soumissions.soumettre("code212", "V2", SHA_V2);
        SourceResultatBuild autreCommit = n -> new BuildResult(SHA_V1, n, true);   // SHA de V1, pas de V2
        var suivi = new SuiviBuild(autreCommit, soumissions);
        assertThrows(IllegalArgumentException.class, () -> suivi.appliquer(v2.id(), 2));
        assertEquals(Statut.VERIFYING, soumissions.trouver(v2.id()).statut());   // rien n'a change
    }

    @Test
    void accepteUnResultatDuBonCommit() {
        var v2 = soumissions.soumettre("code212", "V2", SHA_V2);
        var suivi = new SuiviBuild(n -> new BuildResult(SHA_V2, n, true), soumissions);
        assertEquals(Statut.VERIFIED, suivi.appliquer(v2.id(), 2).statut());
    }

    @Test
    void refuseUnResultatSansCommit() {
        var v2 = soumissions.soumettre("code212", "V2", SHA_V2);
        var suivi = new SuiviBuild(n -> new BuildResult(null, n, true), soumissions);
        assertThrows(IllegalArgumentException.class, () -> suivi.appliquer(v2.id(), 2));
    }
}
