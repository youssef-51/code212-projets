#!/usr/bin/env python3
"""Chantier 06 : delai commit -> recette et frequence de livraison.
Usage : python scripts/delai_livraison.py data/evenements.csv
Seules les versions READY entrent dans la mesure."""
import csv, sys
from datetime import datetime

def lire(chemin):
    with open(chemin, newline="", encoding="utf-8") as f:
        return list(csv.DictReader(f))

def main(chemin):
    lignes = lire(chemin)
    livrees = [l for l in lignes if l["statut_final"] == "READY" and l["ready_time"]]
    print("version  delai_commit_recette")
    delais = []
    for l in livrees:
        d = datetime.fromisoformat(l["ready_time"]) - datetime.fromisoformat(l["commit_time"])
        minutes = d.total_seconds() / 60
        delais.append(minutes)
        print(f"{l['version']:<8} {minutes:.0f} min")
    if not delais:
        print("Aucune version livree."); return
    debut = min(datetime.fromisoformat(l["commit_time"]) for l in lignes)
    fin = max(datetime.fromisoformat(l["ready_time"]) for l in livrees)
    jours = max((fin - debut).total_seconds() / 86400, 1)
    print(f"Versions livrees : {len(livrees)} sur {len(lignes)}")
    print(f"Delai moyen : {sum(delais)/len(delais):.1f} min")
    print(f"Periode : {debut:%Y-%m-%d} a {fin:%Y-%m-%d} ({jours:.0f} jour(s)) -> {len(livrees)/jours:.2f} livraison(s)/jour")

if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "data/evenements.csv")
