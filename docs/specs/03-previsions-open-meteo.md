# 03. Prévisions Open-Meteo

Implémenter `SourcePrevisions`.

Dépend de : 02. Modèle conseillé : opus.

## Lire
- `docs/reference/api.md`
- `docs/reference/modeles.md`

## Exigences
- Choix des modèles selon `modeles.md`, isolé dans une fonction `choisirModele(echeance, pays)`.
- Une seule requête par lieu avec tous les modèles (`models=a,b,c`) ; `timezone=auto` ; vent en km/h.
- Moyenne par variable et par échéance selon le tableau ; modèle absent ignoré. Risque de pluie selon `modeles.md`.
- Enregistrer des réponses réelles (Lille, Madrid) comme fixtures.

## Tests
- Moyenne avec un modèle manquant ; table de risque de pluie ; hors de France, `best_match` seul.
- Décodage de chaque fixture.
- Valeur manquante = null.
- HTTP 429 et réponse tronquée donnent l'erreur typée attendue.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
