package ma.uca.code212.provenance;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Commandes appelees par le Jenkinsfile (memes appels sous Windows et Linux).
 *   digest    base depot tag                       -> affiche le digest lu dans le registre
 *   manifeste sortie commit build depot tag digest sbom -> ecrit le manifeste de provenance
 *   verifier  manifeste base commit sbom           -> ACCEPTE (code 0) ou REFUSE (code 1)
 */
public final class CliProvenance {
    static final String PERIMETRE =
        "Dependances Maven du JAR (hors test), sans le JRE ni les paquets de l'image de base";

    private CliProvenance() {}

    public static void main(String[] args) throws Exception {
        System.exit(executer(args, System.out));
    }

    static int executer(String[] a, PrintStream out) throws Exception {
        try {
            switch (a.length == 0 ? "" : a[0]) {
                case "digest" -> {
                    out.println(new RegistreClient(a[1]).digestDuTag(a[2], a[3]));
                    return 0;
                }
                case "manifeste" -> {
                    var m = new ManifesteProvenance(a[2], Integer.parseInt(a[3]), a[4], a[5], a[6],
                        empreinte(Path.of(a[7])), PERIMETRE);
                    Files.writeString(Path.of(a[1]), m.versJson(), StandardCharsets.UTF_8);
                    out.println("Manifeste ecrit : " + a[1]);
                    return 0;
                }
                case "verifier" -> {
                    var m = ManifesteProvenance.depuisJson(Files.readString(Path.of(a[1]), StandardCharsets.UTF_8));
                    String digestRegistre = new RegistreClient(a[2]).digestDuTag(m.depot(), m.tag());
                    VerificateurProvenance.verifier(m, a[3], digestRegistre, empreinte(Path.of(a[4])));
                    out.println("ACCEPTE : " + m.depot() + ":" + m.tag() + " = " + digestRegistre
                        + " | commit " + m.commit() + " | build #" + m.build() + " | SBOM " + m.sbomSha256());
                    return 0;
                }
                default -> {
                    out.println("Commande inconnue : digest | manifeste | verifier");
                    return 2;
                }
            }
        } catch (ProvenanceRefusee e) {
            out.println("REFUSE : " + e.getMessage());
            return 1;
        }
    }

    static String empreinte(Path fichier) throws Exception {
        var sha = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(fichier));
        return HexFormat.of().formatHex(sha);
    }
}
