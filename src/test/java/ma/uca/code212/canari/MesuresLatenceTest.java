package ma.uca.code212.canari;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Les percentiles sont calcules par rang le plus proche, sur des durees en nanosecondes. */
class MesuresLatenceTest {
    @Test
    void p50EtP95SurCentValeurs() {
        List<Long> durees = new ArrayList<>();
        for (int ms = 100; ms >= 1; ms--) durees.add(ms * 1_000_000L); // volontairement dans le desordre
        var mesures = MesuresLatence.depuis("candidate", durees, 2);
        assertEquals(100, mesures.requetes());
        assertEquals(2, mesures.erreurs());
        assertEquals(50.0, mesures.p50Ms(), 0.001);
        assertEquals(95.0, mesures.p95Ms(), 0.001);
        assertEquals(100.0, mesures.maxMs(), 0.001);
    }

    @Test
    void aucuneRequeteDonneDesMesuresNulles() {
        var mesures = MesuresLatence.depuis("stable", List.of(), 0);
        assertEquals(0, mesures.requetes());
        assertEquals(0.0, mesures.p95Ms(), 0.0);
    }
}
