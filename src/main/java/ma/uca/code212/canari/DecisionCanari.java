package ma.uca.code212.canari;

import java.util.Locale;

/**
 * Regle de decision du deploiement progressif : la metrique est le p95 de latence de la candidate.
 * Elle est rejetee au-dessus du seuil ; sous le nombre minimal de requetes, on ne conclut pas.
 */
public final class DecisionCanari {
    public enum Verdict { ACCEPTE, REJETE, NON_CONCLUANT }

    public record Regle(double seuilP95Ms, int minRequetes) {}

    public record Decision(Verdict verdict, String motif) {}

    private DecisionCanari() {}

    public static Decision decider(MesuresLatence candidate, Regle regle) {
        if (candidate.requetes() < regle.minRequetes()) {
            return new Decision(Verdict.NON_CONCLUANT, String.format(Locale.ROOT,
                "%d requetes observees pour la candidate, minimum %d", candidate.requetes(), regle.minRequetes()));
        }
        if (candidate.p95Ms() > regle.seuilP95Ms()) {
            return new Decision(Verdict.REJETE, String.format(Locale.ROOT,
                "p95 candidate %.1f ms > seuil %.1f ms", candidate.p95Ms(), regle.seuilP95Ms()));
        }
        return new Decision(Verdict.ACCEPTE, String.format(Locale.ROOT,
            "p95 candidate %.1f ms <= seuil %.1f ms", candidate.p95Ms(), regle.seuilP95Ms()));
    }
}
