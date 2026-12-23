---
name: livrer
description: Vérifie puis prépare le commit de la spec terminée.
disable-model-invocation: true
---
État : !`git status --short | head -30`

1. `python3 scripts/check.py` doit afficher OK.
2. Refuse de committer un secret, un fichier de `build/` ou une capture d'écran.
3. Un commit par spec : `spec NN: titre`. Ne pousse que si l'utilisateur le demande.
