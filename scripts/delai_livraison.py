#!/usr/bin/env python3
"""Chantier 06 : delai commit -> recette et frequence de livraison.

Usage : python scripts/delai_livraison.py data/evenements.csv [--debut DATE] [--fin DATE]

- Une revision (SHA) n'est livree qu'une fois : la premiere recette compte, une reconstruction de la meme
  revision n'est pas une nouvelle livraison.
- Seules les versions READY entrent dans la mesure du delai : V1 (TO_FIX) et V3 (DEPLOY_FAILED)
  du CSV d'exemple n'y entrent pas.
- Sans --debut / --fin, la periode va du premier commit a la derniere recette (au moins 1 jour).
- Avec --debut et --fin (AAAA-MM-JJ ou AAAA-MM-JJTHH:MM, heure locale), seules les livraisons dont la
  recette tombe dans [debut, fin[ sont comptees et la frequence est calculee sur cette periode.
"""
import argparse
import csv
from datetime import datetime
from statistics import mean, median


def temps(texte):
    """Lit une date ISO ; une date sans fuseau est une heure locale."""
    t = datetime.fromisoformat(texte)
    return t if t.tzinfo else t.astimezone()


def lire(chemin):
    with open(chemin, newline="", encoding="utf-8") as f:
        return list(csv.DictReader(f))


def calculer(lignes, debut=None, fin=None):
    """Retourne les delais commit -> recette (minutes) des versions livrees et la periode retenue."""
    livrees = []
    deja = set()
    avec_recette = [l for l in lignes if l["ready_time"]]
    for l in sorted(avec_recette, key=lambda x: temps(x["ready_time"])):
        if l["statut_final"] != "READY" or not l["ready_time"] or not l["commit_time"]:
            continue
        recette = temps(l["ready_time"])
        if l["sha"] in deja:  # une revision n'est livree qu'une fois : une reconstruction ne compte pas
            continue
        if debut is not None and not (debut <= recette < fin):
            continue
        deja.add(l["sha"])
        minutes = (recette - temps(l["commit_time"])).total_seconds() / 60
        livrees.append((l["version"], minutes, recette))
    if debut is None and livrees:
        debut = min(temps(l["commit_time"]) for l in lignes if l["commit_time"])
        fin = max(r for _, _, r in livrees)
        explicite = False
    else:
        explicite = debut is not None
    return {"livrees": livrees, "total": len(lignes), "debut": debut, "fin": fin, "explicite": explicite}


def formater(minutes):
    return f"{minutes:.0f}" if abs(minutes - round(minutes)) < 1e-9 else f"{minutes:.1f}"


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("csv", nargs="?", default="data/evenements.csv")
    p.add_argument("--debut")
    p.add_argument("--fin")
    a = p.parse_args()
    debut = temps(a.debut) if a.debut else None
    fin = temps(a.fin) if a.fin else None
    if (debut is None) != (fin is None):
        p.error("--debut et --fin vont ensemble")

    r = calculer(lire(a.csv), debut, fin)
    if not r["livrees"]:
        print("Aucune version livree.")
        return
    print("version  delai_commit_recette")
    for version, minutes, _ in r["livrees"]:
        print(f"{version:<8} {formater(minutes)} min")
    delais = [m for _, m, _ in r["livrees"]]
    n = len(delais)
    print(f"Versions livrees : {n} sur {r['total']}")
    print(f"Delai moyen : {mean(delais):.1f} min")
    if n > 1:
        print(f"Delai median : {median(delais):.1f} min (min {min(delais):.1f}, max {max(delais):.1f})")
    duree = r["fin"] - r["debut"]
    if r["explicite"]:
        heures = duree.total_seconds() / 3600
        print(f"Periode explicite : {r['debut']:%Y-%m-%d %H:%M} -> {r['fin']:%Y-%m-%d %H:%M} ({heures:.1f} h)")
        print(f"Frequence : {n} livraison(s) sur la periode = {n / heures * 24:.2f} par jour, {n / heures:.2f} par heure")
    else:
        jours = max(duree.total_seconds() / 86400, 1)
        print(f"Periode : {r['debut']:%Y-%m-%d} a {r['fin']:%Y-%m-%d} ({jours:.0f} jour(s)) "
              f"-> {n / jours:.2f} livraison(s)/jour")


if __name__ == "__main__":
    main()
