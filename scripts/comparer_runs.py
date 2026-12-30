#!/usr/bin/env python3
"""Chantier 06 : compare la duree du pipeline avant et apres une amelioration.

Usage : python scripts/comparer_runs.py data/evenements-reels.csv \\
            --cache "Maven chaud, couches Docker chaudes, image PostgreSQL deja telechargee"

Seuls les builds verts (READY) des groupes 'avant' et 'apres' entrent dans la comparaison.
La conclusion est volontairement prudente : avec peu de runs, on ne conclut que si les plages ne se chevauchent pas.
"""
import argparse
import csv
from statistics import mean, median, stdev

MIN_TEST = 5  # en dessous, aucun test statistique n'est applique


def charger(chemin):
    groupes = {"avant": [], "apres": []}
    with open(chemin, newline="", encoding="utf-8") as f:
        for l in csv.DictReader(f):
            if l.get("groupe") in groupes and l["statut_final"] == "READY" and l.get("duree_pipeline_s"):
                groupes[l["groupe"]].append((int(l["build_number"]), float(l["duree_pipeline_s"])))
    return {g: sorted(v) for g, v in groupes.items()}


def conclure(avant, apres):
    """avant / apres : durees en secondes. Retourne la phrase de conclusion."""
    if not avant or not apres:
        return "Comparaison impossible : un groupe est vide."
    n = f"{len(avant)} run(s) avant, {len(apres)} run(s) apres"
    if max(apres) < min(avant):
        verdict = "tous les runs apres sont plus rapides que tous les runs avant : amelioration observee"
    elif min(apres) > max(avant):
        verdict = "tous les runs apres sont plus lents que tous les runs avant : degradation observee"
    else:
        verdict = "les plages de durees se chevauchent : aucune difference ne peut etre affirmee"
    limite = (f" ; {n}, ce qui est trop peu pour un test statistique (minimum {MIN_TEST} par groupe)"
              if min(len(avant), len(apres)) < MIN_TEST else f" ; {n}")
    return verdict + limite


def ligne(nom, valeurs):
    d = [v for _, v in valeurs]
    ecart = f"{stdev(d):.1f}" if len(d) > 1 else "-"
    builds = " ".join(f"#{b}" for b, _ in valeurs)
    durees = " ".join(f"{v:.0f}" for v in d)
    return (f"| {nom:<6} | {len(d)} | {builds:<12} | {durees:<12} | {mean(d):7.1f} | {median(d):7.1f} | "
            f"{min(d):4.0f} | {max(d):4.0f} | {ecart:>9} |")


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("csv")
    p.add_argument("--cache", default="non renseigne")
    a = p.parse_args()
    g = charger(a.csv)
    print("| groupe | n | builds       | durees (s)   | moyenne | mediane |  min |  max | ecart-type |")
    print("|--------|---|--------------|--------------|---------|---------|------|------|------------|")
    for nom in ("avant", "apres"):
        if g[nom]:
            print(ligne(nom, g[nom]))
    avant = [v for _, v in g["avant"]]
    apres = [v for _, v in g["apres"]]
    if avant and apres:
        ecart = median(apres) - median(avant)
        print(f"Ecart des medianes (apres - avant) : {ecart:+.1f} s ({ecart / median(avant) * 100:+.1f} %)")
    print(f"Etat des caches : {a.cache}")
    print(f"Conclusion : {conclure(avant, apres)}")


if __name__ == "__main__":
    main()
