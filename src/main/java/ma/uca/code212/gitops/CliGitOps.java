package ma.uca.code212.gitops;

import ma.uca.code212.provenance.ManifesteProvenance;
import ma.uca.code212.provenance.RegistreClient;

import java.io.IOException;
import java.io.PrintStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Chantier 04, mode sans cluster. Commandes :
 *   fixer-tag manifeste hote depot tag base      -> declare l'image du tag, par son digest lu dans le registre
 *   fixer     manifeste hote provenance.json     -> declare l'image du manifeste de provenance verifie
 *   recette   manifeste portHote                 -> lance l'image declaree, controle /health et l'image lancee
 */
public final class CliGitOps {
    private static final String CONTENEUR = "code212-recette";
    private static final Pattern REVISION = Pattern.compile("\"org\\.opencontainers\\.image\\.revision\"\\s*:\\s*\"([^\"]*)\"");

    private CliGitOps() {}

    public static void main(String[] args) throws Exception {
        System.exit(executer(args, System.out));
    }

    static int executer(String[] a, PrintStream out) throws Exception {
        switch (a.length == 0 ? "" : a[0]) {
            case "fixer-tag" -> {
                String digest = new RegistreClient(a[5]).digestDuTag(a[3], a[4]);
                return ecrire(Path.of(a[1]), a[2] + "/" + a[3] + "@" + digest, out);
            }
            case "fixer" -> {
                var m = ManifesteProvenance.depuisJson(Files.readString(Path.of(a[3]), StandardCharsets.UTF_8));
                return ecrire(Path.of(a[1]), a[2] + "/" + m.depot() + "@" + m.digest(), out);
            }
            case "recette" -> {
                return recette(Path.of(a[1]), Integer.parseInt(a[2]), out);
            }
            default -> {
                out.println("Commande inconnue : fixer-tag | fixer | recette");
                return 2;
            }
        }
    }

    static int ecrire(Path manifeste, String image, PrintStream out) throws IOException {
        String yaml = Files.readString(manifeste, StandardCharsets.UTF_8);
        Files.writeString(manifeste, ManifesteDeploiement.remplacerImage(yaml, image), StandardCharsets.UTF_8);
        out.println("Manifeste mis a jour : image " + image);
        return 0;
    }

    /** Recette locale : meme controle qu'une sonde readiness Kubernetes sur /health, sur l'image du manifeste. */
    static int recette(Path manifeste, int port, PrintStream out) throws Exception {
        String declaree = ManifesteDeploiement.lireImage(Files.readString(manifeste, StandardCharsets.UTF_8));
        out.println("Recette locale, manifeste " + manifeste);
        out.println("Image declaree  : " + declaree);
        if (!ManifesteDeploiement.estParDigest(declaree)) {
            out.println("RECETTE ECHEC : image non declaree par digest");
            return 1;
        }
        docker(true, "rm", "-f", CONTENEUR);
        try {
            docker(false, "run", "-d", "--name", CONTENEUR, "-p", port + ":8080", declaree);
            String lancee = docker(false, "inspect", "-f", "{{.Config.Image}}", CONTENEUR).trim();
            String etiquettes = docker(false, "inspect", "-f", "{{json .Config.Labels}}", CONTENEUR);
            var m = REVISION.matcher(etiquettes);
            String commit = m.find() ? m.group(1) : "inconnu";
            int statut = attendreSante(port);
            out.println("Image lancee    : " + lancee);
            out.println("Commit de l'image : " + commit);
            out.println("GET /health     : " + statut);
            boolean ok = statut == 200 && lancee.equals(declaree);
            out.println(ok ? "RECETTE OK : service sain, image lancee = image declaree"
                           : "RECETTE ECHEC");
            return ok ? 0 : 1;
        } finally {
            docker(true, "rm", "-f", CONTENEUR);
        }
    }

    private static int attendreSante(int port) throws Exception {
        var http = HttpClient.newHttpClient();
        var requete = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/health")).GET().build();
        int dernier = -1;
        for (int i = 0; i < 60; i++) {
            try {
                dernier = http.send(requete, HttpResponse.BodyHandlers.discarding()).statusCode();
                if (dernier == 200) return 200;
            } catch (IOException e) {
                dernier = -1;
            }
            Thread.sleep(500);
        }
        return dernier;
    }

    private static String docker(boolean tolerant, String... arguments) throws Exception {
        List<String> commande = new ArrayList<>();
        commande.add("docker");
        commande.addAll(List.of(arguments));
        // Les erreurs vont dans un fichier temporaire : pas de blocage si docker ecrit beaucoup sur stderr.
        Path erreurs = Files.createTempFile("docker-stderr", ".txt");
        var processus = new ProcessBuilder(commande).redirectError(erreurs.toFile()).start();
        String sortie = new String(processus.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        int code = processus.waitFor();
        String erreur = Files.readString(erreurs, StandardCharsets.UTF_8);
        Files.deleteIfExists(erreurs);
        if (code != 0 && !tolerant)
            throw new IOException("docker " + String.join(" ", arguments) + " a echoue : " + erreur.trim());
        return sortie;
    }
}
