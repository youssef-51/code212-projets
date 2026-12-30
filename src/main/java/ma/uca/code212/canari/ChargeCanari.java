package ma.uca.code212.canari;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Meme charge pour les deux versions : un seul generateur envoie chaque requete a la candidate
 * pour une fraction donnee du trafic (en pourcent), a la stable pour le reste.
 */
public final class ChargeCanari {
    public record Resultat(MesuresLatence stable, MesuresLatence candidate) {}

    private ChargeCanari() {}

    public static Resultat observer(URI stable, URI candidate, int pourcentCandidate, int threads,
                                    Duration duree, Duration pause) throws InterruptedException {
        var http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
        var dureesStable = new ConcurrentLinkedQueue<Long>();
        var dureesCandidate = new ConcurrentLinkedQueue<Long>();
        var erreursStable = new AtomicInteger();
        var erreursCandidate = new AtomicInteger();
        var compteur = new AtomicLong();
        long fin = System.nanoTime() + duree.toNanos();

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        for (int i = 0; i < threads; i++) {
            pool.execute(() -> {
                try {
                    while (System.nanoTime() < fin) {
                        // Repartition reguliere (20 % = une requete sur cinq) : pas de bloc de requetes consecutives.
                        long rang = compteur.getAndIncrement();
                        boolean versCandidate = ((rang + 1) * pourcentCandidate) / 100 > (rang * pourcentCandidate) / 100;
                        var cible = versCandidate ? candidate : stable;
                        var requete = HttpRequest.newBuilder(cible).timeout(Duration.ofSeconds(5)).GET().build();
                        long debut = System.nanoTime();
                        boolean erreur = false;
                        try {
                            erreur = http.send(requete, HttpResponse.BodyHandlers.discarding()).statusCode() != 200;
                        } catch (IOException e) {
                            erreur = true;
                        }
                        long ecoule = System.nanoTime() - debut;
                        (versCandidate ? dureesCandidate : dureesStable).add(ecoule);
                        if (erreur) (versCandidate ? erreursCandidate : erreursStable).incrementAndGet();
                        Thread.sleep(pause.toMillis());
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        pool.shutdown();
        pool.awaitTermination(duree.toSeconds() + 30, TimeUnit.SECONDS);

        return new Resultat(
            MesuresLatence.depuis("stable", new ArrayList<>(dureesStable), erreursStable.get()),
            MesuresLatence.depuis("candidate", new ArrayList<>(dureesCandidate), erreursCandidate.get()));
    }

    /** Envoie quelques requetes sans les mesurer, pour ne pas compter le demarrage a froid de la JVM. */
    public static void echauffer(URI cible, int nombre) throws InterruptedException {
        var http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
        for (int i = 0; i < nombre; i++) {
            try {
                http.send(HttpRequest.newBuilder(cible).timeout(Duration.ofSeconds(5)).GET().build(),
                    HttpResponse.BodyHandlers.discarding());
            } catch (IOException e) {
                // l'echauffement ne decide de rien
            }
        }
    }
}
