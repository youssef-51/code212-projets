package ma.uca.code212.build;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/** Adaptateur consommateur : GET {base}/builds/{numero} -> BuildResult. */
public final class BuildResultClient implements SourceResultatBuild {
    private final String baseUrl;
    private final HttpClient http = HttpClient.newHttpClient();
    private final ObjectMapper json = new ObjectMapper();

    public BuildResultClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    @Override
    public BuildResult recuperer(int buildNumber) {
        try {
            var requete = HttpRequest.newBuilder(URI.create(baseUrl + "/builds/" + buildNumber))
                .header("Accept", "application/json").GET().build();
            var reponse = http.send(requete, HttpResponse.BodyHandlers.ofString());
            if (reponse.statusCode() != 200)
                throw new IllegalStateException("Resultat de build indisponible : HTTP " + reponse.statusCode());
            JsonNode n = json.readTree(reponse.body());
            // Un champ absent donne null ou 0 : le contrat Pact existe pour le detecter avant ce point.
            return new BuildResult(n.path("commit").asText(null),
                                   n.path("buildNumber").asInt(), n.path("passed").asBoolean());
        } catch (IOException e) {
            throw new IllegalStateException("Lecture du resultat de build impossible", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
