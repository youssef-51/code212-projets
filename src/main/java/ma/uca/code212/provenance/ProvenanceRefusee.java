package ma.uca.code212.provenance;

/** L'image controlee n'est pas celle du build valide : la promotion est refusee. */
public class ProvenanceRefusee extends RuntimeException {
    public ProvenanceRefusee(String message) { super(message); }
}
