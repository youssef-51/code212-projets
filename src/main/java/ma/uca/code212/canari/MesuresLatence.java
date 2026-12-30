package ma.uca.code212.canari;

import java.util.List;
import java.util.Locale;

/** Mesures de latence d'une version observee : nombre de requetes, erreurs, mediane, p95 et maximum. */
public record MesuresLatence(String nom, int requetes, int erreurs, double p50Ms, double p95Ms, double maxMs) {

    /** Les durees sont en nanosecondes ; un percentile est le rang le plus proche (methode "nearest rank"). */
    public static MesuresLatence depuis(String nom, List<Long> dureesNanos, int erreurs) {
        double[] ms = dureesNanos.stream().mapToDouble(n -> n / 1_000_000.0).sorted().toArray();
        if (ms.length == 0) return new MesuresLatence(nom, 0, erreurs, 0, 0, 0);
        return new MesuresLatence(nom, ms.length, erreurs, rang(ms, 50), rang(ms, 95), ms[ms.length - 1]);
    }

    static double rang(double[] tries, int pourcent) {
        int indice = (int) Math.ceil(pourcent / 100.0 * tries.length) - 1;
        return tries[Math.max(0, Math.min(indice, tries.length - 1))];
    }

    public String resume() {
        return String.format(Locale.ROOT, "requetes=%d erreurs=%d p50=%.1f ms p95=%.1f ms max=%.1f ms",
            requetes, erreurs, p50Ms, p95Ms, maxMs);
    }
}
