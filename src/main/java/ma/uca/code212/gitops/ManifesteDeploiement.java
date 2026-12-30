package ma.uca.code212.gitops;

import java.util.regex.Pattern;

/** Lecture et modification de la ligne "image:" du manifeste de deploiement. Seul un digest est accepte. */
public final class ManifesteDeploiement {
    private static final Pattern LIGNE_IMAGE = Pattern.compile("(?m)^(\\s*image:\\s*)(\\S+)[ \\t]*$");
    private static final Pattern IMAGE_PAR_DIGEST = Pattern.compile("[A-Za-z0-9._:/-]+@sha256:[0-9a-f]{64}");

    private ManifesteDeploiement() {}

    public static String lireImage(String yaml) {
        var m = LIGNE_IMAGE.matcher(yaml);
        if (!m.find()) throw new IllegalArgumentException("Aucune ligne image: dans le manifeste");
        String image = m.group(2);
        if (m.find()) throw new IllegalArgumentException("Plusieurs lignes image: dans le manifeste");
        return image;
    }

    public static String remplacerImage(String yaml, String image) {
        if (!IMAGE_PAR_DIGEST.matcher(image).matches())
            throw new IllegalArgumentException("L'image doit etre declaree par digest : " + image);
        lireImage(yaml);
        return LIGNE_IMAGE.matcher(yaml).replaceFirst(m -> java.util.regex.Matcher.quoteReplacement(m.group(1) + image));
    }

    public static boolean estParDigest(String image) {
        return IMAGE_PAR_DIGEST.matcher(image).matches();
    }
}
