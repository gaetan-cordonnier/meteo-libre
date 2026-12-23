---
name: spec
description: Réalise une spec de docs/specs, la fait relire et met à jour l'index.
argument-hint: "[numéro]"
disable-model-invocation: true
---
Spec demandée : $ARGUMENTS

1. Lis `docs/specs/$ARGUMENTS-*.md` et les fichiers de sa section "Lire". Vérifie dans l'index que ses dépendances sont faites.
2. S'il manque une décision, pose la question avant de coder.
3. Tests d'abord pour `core/`, puis le code, jusqu'à `python3 scripts/check.py` OK.
4. Lance l'agent `reviewer` avec le chemin de la spec et la liste des fichiers modifiés. Corrige les écarts fondés.
5. Si la spec a une maquette, lance /verif-mobile.
6. Passe la ligne de l'index à "fait". Résume en 5 lignes et propose /livrer puis /clear.
