package ma.uca.code212.provenance;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Manifeste de provenance etabli par le job de confiance apres la publication de l'image :
 * il lie le commit, le numero de build, le digest publie et l'empreinte du SBOM.
 * Fichier JSON plat (valeurs textuelles), lisible sans bibliotheque.
 */
public record ManifesteProvenance(String commit, int build, String depot, String tag, String digest,
                                  String sbomSha256, String perimetreSbom) {
    private static final Pattern SHA = Pattern.compile("[0-9a-f]{40}");
    private static final Pattern DIGEST = Pattern.compile("sha256:[0-9a-f]{64}");
    private static final Pattern HASH = Pattern.compile("[0-9a-f]{64}");
    private static final Pattern CLE_VALEUR = Pattern.compile("\"([A-Za-z0-9]+)\"\\s*:\\s*\"([^\"]*)\"");

    public ManifesteProvenance {
        if (commit == null || !SHA.matcher(commit).matches())
            throw new IllegalArgumentException("Commit invalide (40 caracteres hexadecimaux attendus)");
        if (build <= 0) throw new IllegalArgumentException("Numero de build invalide");
        if (depot == null || depot.isBlank() || tag == null || tag.isBlank())
            throw new IllegalArgumentException("Depot et tag obligatoires");
        if (digest == null || !DIGEST.matcher(digest).matches())
            throw new IllegalArgumentException("Digest invalide (sha256:<64 hex>)");
        if (sbomSha256 == null || !HASH.matcher(sbomSha256).matches())
            throw new IllegalArgumentException("Empreinte SBOM invalide (64 caracteres hexadecimaux)");
        if (perimetreSbom == null || perimetreSbom.isBlank() || perimetreSbom.contains("\""))
            throw new IllegalArgumentException("Perimetre du SBOM obligatoire (sans guillemet)");
    }

    public String versJson() {
        var champs = new LinkedHashMap<String, String>();
        champs.put("commit", commit);
        champs.put("build", Integer.toString(build));
        champs.put("depot", depot);
        champs.put("tag", tag);
        champs.put("digest", digest);
        champs.put("sbomSha256", sbomSha256);
        champs.put("perimetreSbom", perimetreSbom);
        var sb = new StringBuilder("{\n");
        var it = champs.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            sb.append("  \"").append(e.getKey()).append("\": \"").append(e.getValue()).append('"');
            sb.append(it.hasNext() ? ",\n" : "\n");
        }
        return sb.append("}\n").toString();
    }

    public static ManifesteProvenance depuisJson(String json) {
        Map<String, String> v = new LinkedHashMap<>();
        var m = CLE_VALEUR.matcher(json);
        while (m.find()) v.put(m.group(1), m.group(2));
        for (String cle : new String[]{"commit", "build", "depot", "tag", "digest", "sbomSha256", "perimetreSbom"})
            if (!v.containsKey(cle)) throw new IllegalArgumentException("Manifeste incomplet : champ " + cle);
        return new ManifesteProvenance(v.get("commit"), Integer.parseInt(v.get("build")), v.get("depot"),
            v.get("tag"), v.get("digest"), v.get("sbomSha256"), v.get("perimetreSbom"));
    }
}
