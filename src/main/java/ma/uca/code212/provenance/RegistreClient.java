package ma.uca.code212.provenance;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/**
 * Lit dans le registre OCI (API Docker Registry v2) le digest actuellement associe a un tag.
 * Le digest vient du registre lui-meme, pas du poste qui a construit l'image.
 */
public final class RegistreClient {
    private static final String ACCEPT = String.join(", ",
        "application/vnd.oci.image.index.v1+json",
        "application/vnd.oci.image.manifest.v1+json",
        "application/vnd.docker.distribution.manifest.list.v2+json",
        "application/vnd.docker.distribution.manifest.v2+json");

    private final String base;
    private final HttpClient http = HttpClient.newHttpClient();

    /** @param base par exemple http://localhost:5000 */
    public RegistreClient(String base) {
        this.base = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    public String digestDuTag(String depot, String tag) throws IOException, InterruptedException {
        var requete = HttpRequest.newBuilder(URI.create(base + "/v2/" + depot + "/manifests/" + tag))
            .method("HEAD", HttpRequest.BodyPublishers.noBody())
            .header("Accept", ACCEPT)
            .build();
        var reponse = http.send(requete, HttpResponse.BodyHandlers.discarding());
        if (reponse.statusCode() == 404)
            throw new ProvenanceRefusee("Image absente du registre : " + depot + ":" + tag);
        if (reponse.statusCode() != 200)
            throw new IOException("Registre : statut inattendu " + reponse.statusCode());
        return reponse.headers().firstValue("Docker-Content-Digest")
            .orElseThrow(() -> new IOException("Registre : en-tete Docker-Content-Digest absent"));
    }
}
