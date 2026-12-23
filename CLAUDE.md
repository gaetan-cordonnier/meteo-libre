# MétéoLibre

Application météo Android (Kotlin, Compose), sans publicité, sans serveur, données gratuites. Utilisateur français qui voyage.

## Travailler
- Une tâche = une spec de `docs/specs/`. L'état est dans `docs/specs/README.md`.
- Ne pas lire `CAHIER_DES_CHARGES.md` ni les maquettes non citées : la spec contient ce qu'il faut.
- Lire seulement les fichiers listés sous "Lire" dans la spec, puis ce que le code impose.
- Test d'abord pour tout ce qui est dans `core/`.

## Vérifier
- Tout : `python3 scripts/check.py` (tests core, compilation et lint app ; n'affiche que les erreurs).
- Un test : `python3 scripts/check.py --test 'fr.meteolibre.core.NomDuTest'`
- Téléphone : `python3 scripts/device.py` (installe, lance, capture dans `build/captures/`).
- Une spec est finie quand ses critères sont prouvés par une sortie de commande ou une capture.

## Pièges
- `core/` est du Kotlin pur : aucun import `android.*` ni `androidx.*`.
- Aucune clé d'API dans le code, les tests ou les fixtures. Aucun SDK de publicité ou d'analyse.
- Ne pas utiliser l'API privée de l'application Météo-France.
- Les textes affichés sont en français, dans `res/values/strings.xml`.
- Versions de bibliothèques : les vérifier à la source, ne pas les écrire de mémoire.

## Compact instructions
Garder : la spec en cours, les fichiers modifiés, les erreurs de test non résolues, les décisions prises.
