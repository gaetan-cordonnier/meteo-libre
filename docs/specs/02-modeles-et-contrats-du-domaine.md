# 02. Modèles et contrats du domaine

Types du domaine et interfaces des fournisseurs.

Dépend de : 01. Modèle conseillé : sonnet.

## Exigences
- `Lieu` (nom, latitude, longitude, pays, département, fuseau), `Heure`, `Jour`, `Previsions` (avec heure de relevé), `PluieHeure`, `Vigilance`.
- Interfaces `SourcePrevisions`, `SourceVigilance`, `SourceLieux`. Erreurs typées : réseau, quota, clé, format.

## Tests
- Regroupement des heures en matin, après-midi, soir, nuit selon le fuseau du lieu, y compris au passage à l'heure d'été.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
