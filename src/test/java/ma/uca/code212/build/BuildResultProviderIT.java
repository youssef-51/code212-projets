package ma.uca.code212.build;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import java.io.IOException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Cote fournisseur : rejoue le contrat genere par le test consommateur.
 * Nom en *IT : execute par Failsafe, donc APRES Surefire qui a ecrit target/pacts.
 */
@Provider("jenkins-build-results")
@PactFolder("target/pacts")
class BuildResultProviderIT {
    static BuildResultProvider fournisseur;

    @BeforeAll
    static void demarrer() throws IOException { fournisseur = new BuildResultProvider(); }

    @AfterAll
    static void arreter() { fournisseur.arreter(); }

    @BeforeEach
    void cible(PactVerificationContext contexte) {
        contexte.setTarget(new HttpTestTarget("127.0.0.1", fournisseur.port()));
    }

    @State("le build 2 du commit " + "2222222222222222222222222222222222222222" + " a reussi")
    void buildReussi() {
        fournisseur.vider();
        fournisseur.publier(new BuildResult("2".repeat(40), 2, true));
    }

    @TestTemplate
    @ExtendWith(PactVerificationInvocationContextProvider.class)
    void verifierLeContrat(PactVerificationContext contexte) { contexte.verifyInteraction(); }
}
