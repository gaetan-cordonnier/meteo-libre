# 20. Notifications

Vigilance orange ou rouge, et résumé quotidien.

Dépend de : 17. Modèle conseillé : sonnet.

## Exigences
- WorkManager. 5 départements au plus. Alerte géolocalisée optionnelle, avec localisation en arrière-plan demandée seulement alors.
- Pas de doublon pour une même vigilance. Expliquer l'autorisation de démarrage HyperOS.

## Tests
- Décision de notifier : nouvelle, identique, aggravée, levée.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
