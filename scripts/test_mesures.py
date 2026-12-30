"""Verification des calculs du chantier 06.   Usage : python -m unittest discover -s scripts -p "test_*.py" """
import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(__file__))
import comparer_runs
import delai_livraison

EXEMPLE = os.path.join(os.path.dirname(__file__), "..", "data", "evenements.csv")


class DelaiLivraison(unittest.TestCase):
    def test_exemple_v2_prend_13_minutes_et_v1_v3_sont_exclus(self):
        r = delai_livraison.calculer(delai_livraison.lire(EXEMPLE))
        self.assertEqual([(v, m) for v, m, _ in r["livrees"]], [("V2", 13.0)])
        self.assertEqual(r["total"], 3)

    def test_periode_explicite_filtre_les_recettes(self):
        lignes = delai_livraison.lire(EXEMPLE)
        dans = delai_livraison.calculer(lignes, delai_livraison.temps("2026-12-15T10:00"),
                                        delai_livraison.temps("2026-12-15T11:00"))
        hors = delai_livraison.calculer(lignes, delai_livraison.temps("2026-12-15T11:00"),
                                        delai_livraison.temps("2026-12-15T12:00"))
        self.assertEqual(len(dans["livrees"]), 1)
        self.assertEqual(len(hors["livrees"]), 0)


    def test_une_reconstruction_de_la_meme_revision_ne_compte_pas(self):
        base = {"commit_time": "2026-12-30T20:00:00+01:00", "statut_final": "READY", "sha": "a" * 40}
        lignes = [dict(base, version="B18", ready_time="2026-12-30T20:10:00+01:00"),
                  dict(base, version="B19", ready_time="2026-12-30T20:20:00+01:00")]
        r = delai_livraison.calculer(lignes)
        self.assertEqual([(v, m) for v, m, _ in r["livrees"]], [("B18", 10.0)])


class ComparaisonRuns(unittest.TestCase):
    def test_plages_qui_se_chevauchent_ne_concluent_pas(self):
        self.assertIn("aucune difference", comparer_runs.conclure([99, 101, 155], [90, 100, 140]))

    def test_tous_les_runs_apres_plus_rapides(self):
        self.assertIn("amelioration observee", comparer_runs.conclure([100, 110, 120], [60, 70, 80]))

    def test_petit_echantillon_est_signale(self):
        self.assertIn("trop peu", comparer_runs.conclure([100, 110, 120], [60, 70, 80]))

    def test_groupe_vide(self):
        self.assertIn("impossible", comparer_runs.conclure([], [60]))


if __name__ == "__main__":
    unittest.main()
