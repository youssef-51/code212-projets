package ma.uca.code212.build;

import ma.uca.code212.ServiceSoumissions;
import ma.uca.code212.Soumission;

/** Lit le resultat d'un build puis met a jour la soumission. Un SHA different de celui de la soumission est refuse. */
public final class SuiviBuild {
    private final SourceResultatBuild source;
    private final ServiceSoumissions soumissions;

    public SuiviBuild(SourceResultatBuild source, ServiceSoumissions soumissions) {
        this.source = source;
        this.soumissions = soumissions;
    }

    public Soumission appliquer(long idSoumission, int numeroBuild) {
        BuildResult r = source.recuperer(numeroBuild);
        return soumissions.enregistrerBuild(idSoumission, r.commit(), r.buildNumber(), r.passed());
    }
}
