package ma.uca.code212.build;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Cote consommateur : genere le contrat target/pacts/code212-plateforme-jenkins-build-results.json. */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "jenkins-build-results", pactVersion = PactSpecVersion.V4)
class BuildResultConsumerPactTest {
    static final String SHA = "2".repeat(40);

    @Pact(consumer = "code212-plateforme")
    V4Pact resultatDuBuild2(PactDslWithProvider builder) {
        return builder
            .given("le build 2 du commit " + SHA + " a reussi")
            .uponReceiving("le resultat du build 2")
            .path("/builds/2").method("GET")
            .willRespondWith().status(200)
            .headers(Map.of("Content-Type", "application/json"))
            .body(new PactDslJsonBody()
                .stringMatcher("commit", "[0-9a-f]{40}", SHA)
                .integerType("buildNumber", 2)
                .booleanType("passed", true))
            .toPact(V4Pact.class);
    }

    @Test
    void lAdaptateurLitCommitBuildNumberEtPassed(MockServer serveur) {
        BuildResult r = new BuildResultClient(serveur.getUrl()).recuperer(2);
        assertEquals(SHA, r.commit());
        assertEquals(2, r.buildNumber());
        assertTrue(r.passed());
    }
}
