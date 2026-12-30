package ma.uca.code212.provenance;

import ma.uca.code212.ServiceSoumissions;
import ma.uca.code212.Soumission;

/** Autorise l'image d'une soumission VERIFIED seulement si sa provenance est confirmee. */
public final class PromotionImage {
    private PromotionImage() {}

    /** En cas de refus, la soumission garde son statut et n'a toujours aucun digest. */
    public static Soumission promouvoir(ServiceSoumissions service, long id, ManifesteProvenance manifeste,
                                        String digestRegistre, String sbomSha256Observe) {
        var soumission = service.trouver(id);
        VerificateurProvenance.verifier(manifeste, soumission.sha(), digestRegistre, sbomSha256Observe);
        return service.autoriserImage(id, digestRegistre);
    }
}
