---
name: lot
description: Enchaîne plusieurs specs, chacune dans un sous-agent au contexte neuf.
argument-hint: "[premier] [dernier]"
disable-model-invocation: true
---
Specs de $0 à $1, dans l'ordre de `docs/specs/README.md`. Tu coordonnes, tu ne codes pas et tu ne lis pas le code.
Pour chaque spec : agent `implementer` (chemin de la spec), puis agent `reviewer` (spec et fichiers modifiés).
S'il y a des écarts, une seule relance d'`implementer` avec ces écarts. Puis mets l'index à jour.
Arrête le lot au premier échec de check.py ou à la première question ouverte, et dis laquelle.
