# 23. Finition et livraison

APK signé et contrôles de bout en bout.

Dépend de : 01 à 22. Modèle conseillé : opus.

## Lire
- maquette `maquettes/apercu/Main.png`

## Exigences
- Accessibilité (TalkBack, grande police, sombre). Icône de l'application.
- Contrôle réseau : seuls les domaines de `docs/reference/api.md`.
- Signature : l'utilisateur crée et garde la clé ; ne jamais la lire ni la committer.

## Tests
- Parcours complet sur le Xiaomi 14T, mode avion compris.

## Fini quand
- `python3 scripts/check.py` affiche OK et chaque cas ci-dessus est testé.
- `/verif-mobile Main` ne relève pas d'écart bloquant.
