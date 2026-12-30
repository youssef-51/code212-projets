package ma.uca.code212.canari;

import ma.uca.code212.canari.DecisionCanari.Decision;
import ma.uca.code212.canari.DecisionCanari.Regle;
import ma.uca.code212.canari.DecisionCanari.Verdict;
import ma.uca.code212.gitops.ManifesteDeploiement;

import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Chantier 05, mode sans cluster : SIMULATION d'un deploiement progressif avec deux conteneurs locaux.
 *   simuler manifeste delaiCandidatMs [fraction=20] [dureeS=20] [minRequetes=100] [seuilP95Ms=150]
 * La stable et la candidate lancent l'image declaree dans le manifeste ; la candidate recoit en plus
 * DELAI_REPONSE_MS (variante de demonstration qui ralentit /ping). Codes de sortie : 0 acceptee,
 * 1 rejetee (candidate interrompue), 3 non concluant.
 */
public final class CliCanari {
    private static final String STABLE = "code212-stable";
    private static final String CANDIDATE = "code212-candidate";
    private static final int PORT_STABLE = 18081;
    private static final int PORT_CANDIDATE = 18082;
    private static final int THREADS = 8;
    private static final Duration PAUSE = Duration.ofMillis(20);
    private static final Pattern REVISION = Pattern.compile("\"org\\.opencontainers\\.image\\.revision\"\\s*:\\s*\"([^\"]*)\"");

    private CliCanari() {}

    public static void main(String[] args) throws Exception {
        System.exit(executer(args, System.out));
    }

    static int executer(String[] a, PrintStream sortie) throws Exception {
        if (a.length < 3 || !a[0].equals("simuler")) {
            sortie.println("Usage : simuler manifeste delaiCandidatMs [fraction dureeS minRequetes seuilP95Ms]");
            return 2;
        }
        Path manifeste = Path.of(a[1]);
        long delai = Long.parseLong(a[2]);
        int fraction = a.length > 3 ? Integer.parseInt(a[3]) : 20;
        int dureeS = a.length > 4 ? Integer.parseInt(a[4]) : 20;
        int minRequetes = a.length > 5 ? Integer.parseInt(a[5]) : 100;
        double seuil = a.length > 6 ? Double.parseDouble(a[6]) : 150;

        List<String> journal = new ArrayList<>();
        java.util.function.Consumer<String> ecrire = ligne -> {
            sortie.println(ligne);
            journal.add(ligne);
        };

        String image = ManifesteDeploiement.lireImage(Files.readString(manifeste, StandardCharsets.UTF_8));
        if (!ManifesteDeploiement.estParDigest(image)) {
            ecrire.accept("ECHEC : image non declaree par digest");
            return 1;
        }
        var regle = new Regle(seuil, minRequetes);
        Decision decision;
        boolean stableAccessible = false;

        CommandeDocker.executer(true, "rm", "-f", STABLE, CANDIDATE);
        try {
            CommandeDocker.executer(false, "run", "-d", "--name", STABLE, "-p", PORT_STABLE + ":8080", image);
            CommandeDocker.executer(false, "run", "-d", "--name", CANDIDATE, "-p", PORT_CANDIDATE + ":8080",
                "-e", "DELAI_REPONSE_MS=" + delai, image);
            var etiquettes = CommandeDocker.executer(false, "inspect", "-f", "{{json .Config.Labels}}", STABLE);
            var m = REVISION.matcher(etiquettes);
            String commit = m.find() ? m.group(1) : "inconnu";

            ecrire.accept("Simulation de deploiement progressif (sans cluster : deux conteneurs locaux)");
            ecrire.accept("Image  : " + image);
            ecrire.accept("Commit : " + commit);
            ecrire.accept("Stable    : " + STABLE + " (port " + PORT_STABLE + "), aucun delai ajoute");
            ecrire.accept("Candidate : " + CANDIDATE + " (port " + PORT_CANDIDATE + "), delai ajoute "
                + delai + " ms, " + fraction + " % du trafic");
            ecrire.accept(String.format(Locale.ROOT,
                "Regle    : metrique p95 de latence de la candidate <= %.1f ms, au moins %d requetes, observation %d s",
                seuil, minRequetes, dureeS));

            if (!sante(PORT_STABLE) || !sante(PORT_CANDIDATE)) {
                ecrire.accept("ECHEC : un conteneur n'est pas pret (GET /health)");
                return 1;
            }
            var stable = URI.create("http://localhost:" + PORT_STABLE + "/ping");
            var candidate = URI.create("http://localhost:" + PORT_CANDIDATE + "/ping");
            ChargeCanari.echauffer(stable, 20);
            ChargeCanari.echauffer(candidate, 5);

            var resultat = ChargeCanari.observer(stable, candidate, fraction, THREADS,
                Duration.ofSeconds(dureeS), PAUSE);
            ecrire.accept("Mesures stable    : " + resultat.stable().resume());
            ecrire.accept("Mesures candidate : " + resultat.candidate().resume());

            decision = DecisionCanari.decider(resultat.candidate(), regle);
            ecrire.accept("DECISION : " + decision.verdict() + " (" + decision.motif() + ")");
            if (decision.verdict() == Verdict.ACCEPTE) {
                ecrire.accept("La candidate peut etre promue (simulation : rien n'est deploye).");
            } else {
                CommandeDocker.executer(true, "rm", "-f", CANDIDATE);
                ecrire.accept("Candidate interrompue : conteneur " + CANDIDATE + " supprime.");
            }
            int statut = statut(stable);
            stableAccessible = statut == 200;
            ecrire.accept("Version stable accessible : GET /ping = " + statut);
        } finally {
            CommandeDocker.executer(true, "rm", "-f", STABLE, CANDIDATE);
        }

        Path dossier = Path.of("mesures");
        Files.createDirectories(dossier);
        Path fichier = dossier.resolve("canari-delai" + delai + "ms.txt");
        Files.writeString(fichier, String.join("\n", journal) + "\n", StandardCharsets.UTF_8);
        sortie.println("Journal ecrit : " + fichier);

        if (!stableAccessible) return 1;
        return switch (decision.verdict()) {
            case ACCEPTE -> 0;
            case REJETE -> 1;
            case NON_CONCLUANT -> 3;
        };
    }

    private static boolean sante(int port) throws Exception {
        var http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
        var requete = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/health")).GET().build();
        for (int i = 0; i < 60; i++) {
            try {
                if (http.send(requete, HttpResponse.BodyHandlers.discarding()).statusCode() == 200) return true;
            } catch (IOException e) {
                // le service demarre encore
            }
            Thread.sleep(500);
        }
        return false;
    }

    private static int statut(URI uri) throws InterruptedException {
        var http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
        try {
            return http.send(HttpRequest.newBuilder(uri).GET().build(), HttpResponse.BodyHandlers.discarding()).statusCode();
        } catch (IOException e) {
            return -1;
        }
    }
}
