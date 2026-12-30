package ma.uca.code212;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** DELAI_REPONSE_MS ne ralentit jamais le service par accident : absent ou invalide, le delai est nul. */
class ApplicationDelaiTest {
    @Test
    void valeurValide() {
        assertEquals(400, Application.delaiReponseMs("400"));
        assertEquals(400, Application.delaiReponseMs(" 400 "));
    }

    @Test
    void valeurAbsenteNegativeOuIllisibleVautZero() {
        assertEquals(0, Application.delaiReponseMs(null));
        assertEquals(0, Application.delaiReponseMs(""));
        assertEquals(0, Application.delaiReponseMs("-5"));
        assertEquals(0, Application.delaiReponseMs("lent"));
    }
}
