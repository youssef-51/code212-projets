package ma.uca.code212.build;

/** Resultat de build publie par Jenkins : commit construit, numero de build, reussite. */
public record BuildResult(String commit, int buildNumber, boolean passed) { }
