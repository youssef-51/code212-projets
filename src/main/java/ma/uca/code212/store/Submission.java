package ma.uca.code212.store;

import ma.uca.code212.Statut;

public record Submission(long id, String project, String versionLabel, String commitSha,
                         Statut status, Integer buildNumber, String buildCommit, String imageDigest) { }
