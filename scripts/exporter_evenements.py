#!/usr/bin/env python3
"""Chantier 06 : exporte les evenements reels dans le format de delai_livraison.py.

Sources : l'API JSON de Jenkins (fichier enregistre depuis le navigateur), l'historique Git (date du commit)
et le registre OCI (digest de l'image, tag = 12 premiers caracteres du SHA).

Usage :
  python scripts/exporter_evenements.py donnees/jenkins-builds.json data/evenements-reels.csv \\
      --depuis 7 --avant 14,15,16 --apres 17,18,19

Colonnes : version (B<numero de build>), sha, commit_time, build_number, build_time (demarrage du build),
deploy_time (vide : pas de deploiement reel), ready_time (fin du build vert : promotion autorisee),
statut_final (READY si le build est vert, ANNULE si interrompu, ECHEC sinon), duree_pipeline_s, image_digest, groupe.
"""
import argparse
import csv
import json
import subprocess
import urllib.request
from datetime import datetime

COLONNES = ["version", "sha", "commit_time", "build_number", "build_time", "deploy_time",
            "ready_time", "statut_final", "duree_pipeline_s", "image_digest", "groupe"]
ACCEPT = ", ".join([
    "application/vnd.oci.image.index.v1+json", "application/vnd.oci.image.manifest.v1+json",
    "application/vnd.docker.distribution.manifest.list.v2+json",
    "application/vnd.docker.distribution.manifest.v2+json"])


def iso_local(millisecondes):
    return datetime.fromtimestamp(millisecondes / 1000).astimezone().isoformat(timespec="seconds")


def sha_du_build(build):
    for action in build.get("actions", []):
        sha = (action or {}).get("lastBuiltRevision", {}).get("SHA1")
        if sha:
            return sha
    return ""


def date_du_commit(sha):
    if not sha:
        return ""
    try:
        sortie = subprocess.run(["git", "show", "-s", "--format=%cI", sha], capture_output=True,
                                text=True, encoding="utf-8", check=True).stdout.strip()
        return datetime.fromisoformat(sortie).isoformat(timespec="seconds")
    except (subprocess.CalledProcessError, FileNotFoundError, ValueError):
        return ""


def digest_registre(base, depot, sha):
    if not base or not sha:
        return ""
    requete = urllib.request.Request(f"{base}/v2/{depot}/manifests/{sha[:12]}", method="HEAD",
                                     headers={"Accept": ACCEPT})
    try:
        with urllib.request.urlopen(requete, timeout=5) as reponse:
            return reponse.headers.get("Docker-Content-Digest", "")
    except OSError:
        return ""


def lignes(builds, depuis, avant, apres, registre, depot):
    sortie = []
    for b in sorted(builds, key=lambda x: x["number"]):
        if b["number"] < depuis or not b.get("result"):
            continue
        sha = sha_du_build(b)
        fin = b["timestamp"] + b["duration"]
        groupe = "avant" if b["number"] in avant else "apres" if b["number"] in apres else ""
        sortie.append({
            "version": f"B{b['number']}", "sha": sha, "commit_time": date_du_commit(sha),
            "build_number": b["number"], "build_time": iso_local(b["timestamp"]), "deploy_time": "",
            "ready_time": iso_local(fin) if b["result"] == "SUCCESS" else "",
            "statut_final": {"SUCCESS": "READY", "ABORTED": "ANNULE"}.get(b["result"], "ECHEC"),
            "duree_pipeline_s": round(b["duration"] / 1000), "image_digest": digest_registre(registre, depot, sha),
            "groupe": groupe})
    return sortie


def numeros(texte):
    return {int(x) for x in texte.split(",") if x.strip()} if texte else set()


def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("json")
    p.add_argument("sortie")
    p.add_argument("--depuis", type=int, default=1, help="premier numero de build exporte")
    p.add_argument("--avant", default="", help="builds du groupe avant, ex. 14,15,16")
    p.add_argument("--apres", default="", help="builds du groupe apres, ex. 17,18,19")
    p.add_argument("--registre", default="http://localhost:5000")
    p.add_argument("--depot", default="code212-projets")
    a = p.parse_args()
    with open(a.json, encoding="utf-8") as f:
        builds = json.load(f)["builds"]
    rows = lignes(builds, a.depuis, numeros(a.avant), numeros(a.apres), a.registre, a.depot)
    with open(a.sortie, "w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(f, fieldnames=COLONNES)
        w.writeheader()
        w.writerows(rows)
    print(f"{len(rows)} build(s) exporte(s) vers {a.sortie}")
    for r in rows:
        print(f"  {r['version']:<5} {r['statut_final']:<6} commit {r['sha'][:7]}  duree {r['duree_pipeline_s']} s  "
              f"digest {r['image_digest'][:19] or '-'}  groupe {r['groupe'] or '-'}")


if __name__ == "__main__":
    main()
