package ma.uca.code212;

/** Parcours V1 / V2 / V3 de l'enonce. */
public final class Demo {
    public static final String SHA_V1 = "1".repeat(40);
    public static final String SHA_V2 = "2".repeat(40);
    public static final String SHA_V3 = "3".repeat(40);
    public static final String DIGEST_V2 = "sha256:" + "a".repeat(64);
    public static final String DIGEST_V3 = "sha256:" + "b".repeat(64);

    private Demo() {}

    public static ServiceSoumissions executer() {
        var service = new ServiceSoumissions();
        var v1 = service.soumettre("code212", "V1", SHA_V1);
        service.enregistrerBuild(v1.id(), SHA_V1, 1, false);            // V1 -> TO_FIX
        var v2 = service.soumettre("code212", "V2", SHA_V2);
        service.enregistrerBuild(v2.id(), SHA_V2, 2, true);             // V2 -> VERIFIED
        service.autoriserImage(v2.id(), DIGEST_V2);                     // -> DEPLOYING
        service.recette(v2.id(), DIGEST_V2, true);                      // -> READY
        service.attribuerLabel(v2.id());                                // Product Label
        var v3 = service.soumettre("code212", "V3", SHA_V3);
        service.enregistrerBuild(v3.id(), SHA_V3, 3, true);
        service.autoriserImage(v3.id(), DIGEST_V3);
        service.recette(v3.id(), DIGEST_V3, false);                     // echec -> DEPLOY_FAILED
        return service;
    }
}
