---
paths:
  - "app/src/**/ui/**"
---
- Compose, Material 3. Couleurs et tailles depuis `ui/theme` (valeurs dans `docs/reference/design.md`).
- Un écran = un composable sans état + un ViewModel. États : chargement, contenu, erreur, hors ligne.
- Cibles tactiles de 48 dp, `contentDescription` sur les icônes porteuses de sens, mode sombre.
