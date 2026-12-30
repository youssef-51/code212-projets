package ma.uca.code212;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

public final class Application {
    private Application() {}

    public static void main(String[] args) throws IOException {
        int port = args.length == 0 ? 8080 : Integer.parseInt(args[0]);
        // 127.0.0.1 par defaut ; 0.0.0.0 dans le conteneur pour que /health soit joignable de l'exterieur.
        String hote = args.length > 1 ? args[1] : "127.0.0.1";
        var soumissions = Demo.executer();

        var serveur = HttpServer.create(new InetSocketAddress(hote, port), 0);
        serveur.createContext("/health", exchange -> repondre(exchange, "/health", "ok\n"));
        serveur.createContext("/soumissions", exchange -> {
            var liste = soumissions.lister().stream()
                .map(Soumission::toString)
                .collect(Collectors.joining("\n", "", "\n"));
            repondre(exchange, "/soumissions", liste);
        });
        serveur.start();
        System.out.println("Code 212 Projets : http://" + hote + ":" + serveur.getAddress().getPort());
    }

    private static void repondre(HttpExchange exchange, String route, String contenu)
        throws IOException {
        try (exchange) {
            int statut = 200;
            if (!route.equals(exchange.getRequestURI().getPath())) {
                statut = 404;
                contenu = "Route inconnue\n";
            } else if (!"GET".equals(exchange.getRequestMethod())) {
                statut = 405;
                exchange.getResponseHeaders().set("Allow", "GET");
                contenu = "Méthode non autorisée\n";
            }
            byte[] donnees = contenu.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
            exchange.sendResponseHeaders(statut, donnees.length);
            exchange.getResponseBody().write(donnees);
        }
    }
}
