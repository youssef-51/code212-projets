package ma.uca.code212.build;

/** Port : d'ou la plateforme lit le resultat d'un build (la voie de production peut rester simulee). */
public interface SourceResultatBuild {
    BuildResult recuperer(int buildNumber);
}
