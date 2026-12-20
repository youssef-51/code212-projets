package ma.uca.code212;

import java.util.ArrayList;
import java.util.List;

/** Workflow en memoire : soumission -> build -> autorisation -> recette -> Product Label. */
public final class ServiceSoumissions {
    private final List<Soumission> soumissions = new ArrayList<>();
    private long prochainId = 1;

    /** V1, V2... : un meme (projet, SHA) ne peut etre soumis qu'une fois. */
    public synchronized Soumission soumettre(String projet, String version, String sha) {
        var nouvelle = new Soumission(prochainId, projet, version, sha, Statut.VERIFYING, null, null, false);
        if (soumissions.stream().anyMatch(s -> s.projet().equals(projet) && s.sha().equals(sha)))
            throw new IllegalStateException("Revision deja soumise pour ce projet");
        soumissions.add(nouvelle);
        prochainId++;
        return nouvelle;
    }

    /** Resultat Jenkins. Le SHA construit doit etre celui de la soumission. Repeter le meme build est sans effet. */
    public synchronized Soumission enregistrerBuild(long id, String shaConstruit, int numeroBuild, boolean reussi) {
        var s = trouver(id);
        if (!s.sha().equals(shaConstruit))
            throw new IllegalArgumentException("Le SHA du build ne correspond pas a la soumission");
        if (s.numeroBuild() != null && s.numeroBuild() == numeroBuild) return s;
        return remplacer(s, transiter(s, reussi ? Statut.VERIFIED : Statut.TO_FIX)
            .avec(reussi ? Statut.VERIFIED : Statut.TO_FIX, numeroBuild, s.digest(), false));
    }

    /** L'encadrant autorise l'image attestee : digest conserve, statut DEPLOYING. */
    public synchronized Soumission autoriserImage(long id, String digest) {
        var s = trouver(id);
        transiter(s, Statut.DEPLOYING);
        return remplacer(s, s.avec(Statut.DEPLOYING, s.numeroBuild(), digest, false));
    }

    /** Recette : le digest observe doit etre le digest approuve et le service sain. */
    public synchronized Soumission recette(long id, String digestObserve, boolean sain) {
        var s = trouver(id);
        boolean ok = sain && s.digest() != null && s.digest().equals(digestObserve);
        Statut cible = ok ? Statut.READY : Statut.DEPLOY_FAILED;
        transiter(s, cible);
        return remplacer(s, s.avec(cible, s.numeroBuild(), s.digest(), false));
    }

    /** Product Label : uniquement pour une version READY. Reste lie au SHA et au digest. */
    public synchronized Soumission attribuerLabel(long id) {
        var s = trouver(id);
        if (s.statut() != Statut.READY)
            throw new IllegalStateException("Le Product Label exige le statut READY");
        return remplacer(s, s.avec(s.statut(), s.numeroBuild(), s.digest(), true));
    }

    public synchronized List<Soumission> lister() { return List.copyOf(soumissions); }

    public synchronized Soumission trouver(long id) {
        return soumissions.stream().filter(s -> s.id() == id).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Soumission inconnue : " + id));
    }

    private Soumission transiter(Soumission s, Statut cible) {
        if (!s.statut().peutPasserA(cible))
            throw new IllegalStateException("Transition interdite : " + s.statut() + " -> " + cible);
        return s;
    }

    private Soumission remplacer(Soumission ancienne, Soumission nouvelle) {
        soumissions.set(soumissions.indexOf(ancienne), nouvelle);
        return nouvelle;
    }
}
