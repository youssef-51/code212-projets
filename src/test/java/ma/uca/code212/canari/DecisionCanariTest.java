package ma.uca.code212.canari;

import ma.uca.code212.canari.DecisionCanari.Regle;
import ma.uca.code212.canari.DecisionCanari.Verdict;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Regle : p95 de la candidate <= seuil, avec un nombre minimal de requetes. */
class DecisionCanariTest {
    private static final Regle REGLE = new Regle(150.0, 100);

    private static MesuresLatence mesures(int requetes, double p95) {
        return new MesuresLatence("candidate", requetes, 0, p95 / 2, p95, p95);
    }

    @Test
    void candidateSousLeSeuilEstAcceptee() {
        assertEquals(Verdict.ACCEPTE, DecisionCanari.decider(mesures(300, 12.0), REGLE).verdict());
    }

    @Test
    void candidatePileSurLeSeuilEstAcceptee() {
        assertEquals(Verdict.ACCEPTE, DecisionCanari.decider(mesures(300, 150.0), REGLE).verdict());
    }

    @Test
    void candidateAuDessusDuSeuilEstRejetee() {
        var decision = DecisionCanari.decider(mesures(300, 402.5), REGLE);
        assertEquals(Verdict.REJETE, decision.verdict());
        assertTrue(decision.motif().contains("402.5"));
    }

    @Test
    void pasAssezDeRequetesNeConclutPas() {
        // Meme une candidate tres lente ne declenche pas de rejet sur un echantillon trop petit.
        assertEquals(Verdict.NON_CONCLUANT, DecisionCanari.decider(mesures(40, 900.0), REGLE).verdict());
    }
}
