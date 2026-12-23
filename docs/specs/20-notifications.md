# 20. Notifications

Vigilance orange ou rouge, et résumé quotidien.

Dépend de : 17. Modèle conseillé : sonnet.

## Exigences
- Ajouter aux paramètres les réglages de notification, dont l'heure du résumé (reportés de la spec 15, voir `maquettes/apercu/Reglages.png`).
- WorkManager. 5 départements au plus. Alerte géolocalisée optionnelle, avec localisation en arrière-plan demandée seulement alors.
- Pas de doublon pour une même vigilance. Expliquer l'autorisation de démarrage HyperOS.

## Tests
- Décision de notifier : nouvelle, identique, aggravée, levée.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
