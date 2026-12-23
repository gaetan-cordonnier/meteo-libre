# Mode d'emploi du harnais

## Au quotidien
1. `claude` dans ce dossier, accepter la confiance du projet. La prochaine spec s'affiche.
2. `/spec 01` (ou `/model opus` avant, si la spec le conseille, puis revenir à sonnet).
3. `/livrer`, puis `/clear`.

Pour enchaîner sans surveiller : `/lot 02 04`.

## Pièces
| Pièce | Rôle | Coût en tokens |
|---|---|---|
| `CLAUDE.md` | commandes et pièges | chargé à chaque session, court |
| `.claude/rules/` | conventions `core` et `ui` | seulement sur les fichiers concernés |
| `.claude/skills/` | `/spec`, `/lot`, `/verif-mobile`, `/livrer` | à l'appel |
| `.claude/agents/` | `implementer`, `reviewer` (lecture seule), `device-tester` (haiku) | contexte séparé |
| `hooks/etat.py` | annonce la prochaine spec | une ligne |
| `hooks/garde.py` | refuse secrets, pub, API privée, Android dans `core` | nul si tout va bien |
| `hooks/fin.py` | empêche de finir sur une build cassée | nul si tout va bien |
| `scripts/check.py` | n'affiche que les erreurs | très faible |

## Économiser
- `/clear` entre deux specs ; ne pas corriger trois fois de suite, repartir avec une demande plus précise.
- `/usage` pour voir ce qui consomme. Désactiver les serveurs MCP inutiles avec `/mcp`.
- Les sous-agents ne créent pas d'autres sous-agents (pas d'outil `Agent`) : chaque niveau recharge un contexte.
- `/lot` garde la session principale légère mais chaque sous-agent relit ses fichiers : pour une seule spec, préférer `/spec`.
