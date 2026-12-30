package ma.uca.code212.canari;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

final class CommandeDocker {
    private CommandeDocker() {}

    static String executer(boolean tolerant, String... arguments) throws Exception {
        List<String> commande = new ArrayList<>();
        commande.add("docker");
        commande.addAll(List.of(arguments));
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
