package ma.uca.code212.store;

import ma.uca.code212.Statut;

import javax.sql.DataSource;
import java.sql.*;
import java.util.Optional;

/** Depot JDBC des soumissions (PostgreSQL). */
public class SubmissionRepository {
    private final DataSource ds;

    public SubmissionRepository(DataSource ds) { this.ds = ds; }

    /** Cree une soumission en VERIFYING. Leve DuplicateSubmissionException si (projet, SHA) existe. */
    public Submission submit(String project, String versionLabel, String sha) {
        String sql = "INSERT INTO submissions(project, version_label, commit_sha) VALUES (?,?,?) RETURNING id";
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, project); ps.setString(2, versionLabel); ps.setString(3, sha);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return find(rs.getLong(1)).orElseThrow();
            }
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) throw new DuplicateSubmissionException(project, sha);
            throw new IllegalStateException(e);
        }
    }

    /**
     * Enregistre le resultat d'un build. Refuse si le SHA du build differe de celui de la soumission.
     * Idempotent : rejouer le meme buildNumber ne change rien.
     */
    public Submission applyBuildResult(long id, String buildCommit, int buildNumber, boolean passed) {
        Submission s = find(id).orElseThrow(() -> new IllegalArgumentException("soumission inconnue " + id));
        if (!s.commitSha().equals(buildCommit))
            throw new CommitMismatchException(s.commitSha(), buildCommit);
        if (s.buildNumber() != null && s.buildNumber() == buildNumber) return s; // repetition
        Statut next = passed ? Statut.VERIFIED : Statut.TO_FIX;
        String sql = "UPDATE submissions SET status=?, build_number=?, build_commit=? WHERE id=?";
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, next.name()); ps.setInt(2, buildNumber);
            ps.setString(3, buildCommit); ps.setLong(4, id);
            ps.executeUpdate();
        } catch (SQLException e) { throw new IllegalStateException(e); }
        return find(id).orElseThrow();
    }

    /** Memorise le digest approuve et passe en DEPLOYING (uniquement depuis VERIFIED). */
    public Submission approveDigest(long id, String digest) {
        String sql = "UPDATE submissions SET status='DEPLOYING', image_digest=? WHERE id=? AND status='VERIFIED'";
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, digest); ps.setLong(2, id);
            if (ps.executeUpdate() == 0) throw new IllegalStateException("soumission non VERIFIED");
        } catch (SQLException e) { throw new IllegalStateException(e); }
        return find(id).orElseThrow();
    }

    public Optional<Submission> find(long id) {
        return query("SELECT * FROM submissions WHERE id=?", id);
    }

    public Optional<Submission> findByCommit(String project, String sha) {
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM submissions WHERE project=? AND commit_sha=?")) {
            ps.setString(1, project); ps.setString(2, sha);
            return map(ps);
        } catch (SQLException e) { throw new IllegalStateException(e); }
    }

    private Optional<Submission> query(String sql, long id) {
        try (Connection c = ds.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            return map(ps);
        } catch (SQLException e) { throw new IllegalStateException(e); }
    }

    private Optional<Submission> map(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) return Optional.empty();
            int bn = rs.getInt("build_number");
            Integer buildNumber = rs.wasNull() ? null : bn;
            return Optional.of(new Submission(rs.getLong("id"), rs.getString("project"),
                rs.getString("version_label"), rs.getString("commit_sha"),
                Statut.valueOf(rs.getString("status")), buildNumber,
                rs.getString("build_commit"), rs.getString("image_digest")));
        }
    }

    public static class DuplicateSubmissionException extends RuntimeException {
        public DuplicateSubmissionException(String p, String sha) { super("deja soumis: " + p + "@" + sha); }
    }
    public static class CommitMismatchException extends RuntimeException {
        public CommitMismatchException(String expected, String actual) {
            super("SHA du build " + actual + " != SHA de la soumission " + expected);
        }
    }
}
