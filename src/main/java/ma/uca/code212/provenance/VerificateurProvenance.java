package ma.uca.code212.provenance;

/** Controle avant promotion : l'image du registre est-elle bien celle du build valide ? */
public final class VerificateurProvenance {
    private VerificateurProvenance() {}

    /**
     * @param manifeste        provenance etablie par le job de confiance au moment du build
     * @param commitAttendu    commit de la soumission
     * @param digestRegistre   digest actuellement lu dans le registre pour le tag
     * @param sbomSha256Observe empreinte du SBOM present dans l'espace de travail
     */
    public static void verifier(ManifesteProvenance manifeste, String commitAttendu,
                                String digestRegistre, String sbomSha256Observe) {
        if (!manifeste.commit().equals(commitAttendu))
            throw new ProvenanceRefusee("Le manifeste concerne le commit " + manifeste.commit()
                + " et non " + commitAttendu);
        if (digestRegistre == null || !digestRegistre.equals(manifeste.digest()))
            throw new ProvenanceRefusee("Digest du registre " + digestRegistre
                + " different du digest attendu " + manifeste.digest());
        if (!manifeste.sbomSha256().equals(sbomSha256Observe))
            throw new ProvenanceRefusee("Le SBOM ne correspond plus a l'empreinte du manifeste");
    }
}
