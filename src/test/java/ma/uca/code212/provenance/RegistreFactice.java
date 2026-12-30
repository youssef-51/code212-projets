package ma.uca.code212.provenance;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Faux registre OCI local : repond a HEAD /v2/{depot}/manifests/{tag} comme le registre de TP. */
public final class RegistreFactice implements AutoCloseable {
    private final HttpServer serveur;
    private final Map<String, String> tags = new ConcurrentHashMap<>();
    volatile String dernierAccept;

    public RegistreFactice() throws IOException {
        serveur = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        serveur.createContext("/v2/", echange -> {
            String[] p = echange.getRequestURI().getPath().split("/");   // "", v2, depot, manifests, tag
            dernierAccept = echange.getRequestHeaders().getFirst("Accept");
            String digest = "HEAD".equals(echange.getRequestMethod()) && p.length == 5
                ? tags.get(p[2] + ":" + p[4]) : null;
            if (digest == null) {
                echange.sendResponseHeaders(404, -1);
            } else {
                echange.getResponseHeaders().add("Docker-Content-Digest", digest);
                echange.sendResponseHeaders(200, -1);
            }
            echange.close();
        });
        serveur.start();
    }

    public void publier(String depot, String tag, String digest) { tags.put(depot + ":" + tag, digest); }

    public String base() { return "http://127.0.0.1:" + serveur.getAddress().getPort(); }

    @Override public void close() { serveur.stop(0); }
}
