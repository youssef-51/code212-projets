package ma.uca.code212.store;

import ma.uca.code212.Statut;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.postgresql.ds.PGSimpleDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class SubmissionRepositoryIT {
    static final String SHA_V1 = "a".repeat(40);
    static final String SHA_V2 = "b".repeat(40);
    static final String DIGEST = "sha256:" + "c".repeat(64);

    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16-alpine");

    static SubmissionRepository repo;
    static PGSimpleDataSource ds;

    @BeforeAll
    static void migrate() {
        ds = new PGSimpleDataSource();
        ds.setUrl(pg.getJdbcUrl()); ds.setUser(pg.getUsername()); ds.setPassword(pg.getPassword());
        // Une migration defectueuse fait echouer ici, donc toute la suite : la CI bloque avant livraison.
        Flyway.configure().dataSource(ds).locations("classpath:db/migration").load().migrate();
        repo = new SubmissionRepository(ds);
    }

    @BeforeEach
    void clean() throws Exception {
        try (var c = ds.getConnection(); var st = c.createStatement()) { st.execute("TRUNCATE submissions RESTART IDENTITY"); }
    }

    @Test
    void v1_et_v2_sont_conservees_separement() {
        Submission v1 = repo.submit("demo", "V1", SHA_V1);
        Submission v2 = repo.submit("demo", "V2", SHA_V2);
        assertNotEquals(v1.id(), v2.id());
        assertEquals(Statut.VERIFYING, v1.status());
        assertEquals(SHA_V1, repo.find(v1.id()).orElseThrow().commitSha());
        assertEquals(SHA_V2, repo.find(v2.id()).orElseThrow().commitSha());
    }

    @Test
    void unicite_projet_revision() {
        repo.submit("demo", "V1", SHA_V1);
        assertThrows(SubmissionRepository.DuplicateSubmissionException.class,
            () -> repo.submit("demo", "V1bis", SHA_V1));
        assertDoesNotThrow(() -> repo.submit("autre", "V1", SHA_V1)); // autre projet : autorise
    }

    @Test
    void build_associe_a_un_autre_sha_est_rejete() {
        Submission v2 = repo.submit("demo", "V2", SHA_V2);
        assertThrows(SubmissionRepository.CommitMismatchException.class,
            () -> repo.applyBuildResult(v2.id(), SHA_V1, 7, true));
        Submission after = repo.find(v2.id()).orElseThrow();
        assertEquals(Statut.VERIFYING, after.status());   // rien n'a change
        assertNull(after.buildNumber());
    }

    @Test
    void repeter_le_meme_resultat_est_idempotent() {
        Submission v1 = repo.submit("demo", "V1", SHA_V1);
        Submission a = repo.applyBuildResult(v1.id(), SHA_V1, 3, false);
        Submission b = repo.applyBuildResult(v1.id(), SHA_V1, 3, false);
        assertEquals(Statut.TO_FIX, a.status());
        assertEquals(a, b);
    }

    @Test
    void v1_echoue_v2_reussit_puis_digest_approuve() {
        Submission v1 = repo.submit("demo", "V1", SHA_V1);
        Submission v2 = repo.submit("demo", "V2", SHA_V2);
        assertEquals(Statut.TO_FIX, repo.applyBuildResult(v1.id(), SHA_V1, 1, false).status());
        assertEquals(Statut.VERIFIED, repo.applyBuildResult(v2.id(), SHA_V2, 2, true).status());
        Submission d = repo.approveDigest(v2.id(), DIGEST);
        assertEquals(Statut.DEPLOYING, d.status());
        assertEquals(DIGEST, d.imageDigest());
        assertThrows(IllegalStateException.class, () -> repo.approveDigest(v1.id(), DIGEST)); // V1 non VERIFIED
    }

    @Test
    void la_base_refuse_un_sha_ou_digest_invalide() {
        assertThrows(IllegalStateException.class, () -> repo.submit("demo", "Vx", "pas-un-sha"));
    }
}
