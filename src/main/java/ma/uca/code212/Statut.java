package ma.uca.code212;

import java.util.Set;

/** Etats d'une soumission et transitions autorisees. */
public enum Statut {
    VERIFYING, TO_FIX, VERIFIED, DEPLOYING, READY, DEPLOY_FAILED;

    public Set<Statut> suivants() {
        return switch (this) {
            case VERIFYING -> Set.of(TO_FIX, VERIFIED);
            case VERIFIED -> Set.of(DEPLOYING);
            case DEPLOYING -> Set.of(READY, DEPLOY_FAILED);
            default -> Set.of();
        };
    }

    public boolean peutPasserA(Statut cible) {
        return suivants().contains(cible);
    }
}
