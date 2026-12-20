package ma.uca.code212;

import java.util.Objects;
import java.util.regex.Pattern;

/** Une version soumise : projet, etiquette (V1, V2...), commit Git precis et etat courant. */
public record Soumission(long id, String projet, String version, String sha, Statut statut,
                         Integer numeroBuild, String digest, boolean label) {
    private static final Pattern SHA = Pattern.compile("[0-9a-f]{40}");
    private static final Pattern DIGEST = Pattern.compile("sha256:[0-9a-f]{64}");

    public Soumission {
        if (projet == null || projet.isBlank()) throw new IllegalArgumentException("Projet obligatoire");
        if (version == null || version.isBlank()) throw new IllegalArgumentException("Version obligatoire");
        if (sha == null || !SHA.matcher(sha).matches())
            throw new IllegalArgumentException("SHA invalide (40 caracteres hexadecimaux attendus)");
        Objects.requireNonNull(statut, "Statut obligatoire");
        if (digest != null && !DIGEST.matcher(digest).matches())
            throw new IllegalArgumentException("Digest invalide (sha256:<64 hex>)");
    }

    Soumission avec(Statut nouveau, Integer build, String nouveauDigest, boolean nouveauLabel) {
        return new Soumission(id, projet, version, sha, nouveau, build, nouveauDigest, nouveauLabel);
    }
}
