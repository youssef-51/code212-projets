package ma.uca.code212.build;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Petit fournisseur HTTP de test (fait office de Jenkins) : GET /builds/{numero}. */
public final class BuildResultProvider {
    private final Map<Integer, BuildResult> resultats = new ConcurrentHashMap<>();
    private final HttpServer serveur;

    public BuildResultProvider() throws IOException {
        serveur = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        serveur.createContext("/builds/", exchange -> {
            try (exchange) {
                int statut = 200;
                String corps;
                try {
                    int numero = Integer.parseInt(exchange.getRequestURI().getPath().substring("/builds/".length()));
                    BuildResult r = resultats.get(numero);
                    if (r == null) { statut = 404; corps = "{}"; } else { corps = enJson(r); }
                } catch (NumberFormatException e) { statut = 400; corps = "{}"; }
                byte[] octets = corps.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(statut, octets.length);
                exchange.getResponseBody().write(octets);
            }
        });
        serveur.start();
    }

    /** Representation JSON du resultat. Retirer la ligne "commit" casse le contrat (demonstration du chantier 02). */
    static String enJson(BuildResult r) {
        return "{"
                + "\"commit\":\"" + r.commit() + "\","
                + "\"buildNumber\":" + r.buildNumber() + ","
                + "\"passed\":" + r.passed()
                + "}";
    }

    public void publier(BuildResult r) { resultats.put(r.buildNumber(), r); }
    public void vider() { resultats.clear(); }
    public int port() { return serveur.getAddress().getPort(); }
    public void arreter() { serveur.stop(0); }
}
