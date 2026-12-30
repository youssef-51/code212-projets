package ma.uca.code212.canari;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.URI;
import java.time.Duration;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Deux serveurs HTTP dans la JVM, dont un lent : la mesure doit les distinguer sous la meme charge. */
class ChargeCanariTest {
    private static HttpServer serveur(long delaiMs) throws Exception {
        var s = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        s.setExecutor(Executors.newFixedThreadPool(8, tache -> {
            var fil = new Thread(tache);
            fil.setDaemon(true);
            return fil;
        }));
        s.createContext("/ping", exchange -> {
            try (exchange) {
                if (delaiMs > 0) Thread.sleep(delaiMs);
                byte[] corps = "pong\n".getBytes();
                exchange.sendResponseHeaders(200, corps.length);
                exchange.getResponseBody().write(corps);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });
        s.start();
        return s;
    }

    private static URI ping(HttpServer s) {
        return URI.create("http://127.0.0.1:" + s.getAddress().getPort() + "/ping");
    }

    @Test
    void laCandidateLenteSeDistingueDeLaStableSousLaMemeCharge() throws Exception {
        var stable = serveur(0);
        var lente = serveur(200);
        try {
            var r = ChargeCanari.observer(ping(stable), ping(lente), 50, 4,
                Duration.ofSeconds(2), Duration.ofMillis(10));
            assertTrue(r.stable().requetes() > 0, "la stable recoit du trafic");
            assertTrue(r.candidate().requetes() > 0, "la candidate recoit du trafic");
            assertTrue(r.candidate().p95Ms() >= 190.0, "candidate : " + r.candidate().resume());
            assertTrue(r.stable().p95Ms() < r.candidate().p95Ms(), "stable : " + r.stable().resume());
        } finally {
            stable.stop(0);
            lente.stop(0);
        }
    }
}
