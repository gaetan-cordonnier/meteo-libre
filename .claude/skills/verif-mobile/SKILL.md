---
name: verif-mobile
description: Installe l'application sur le téléphone et compare un écran à sa maquette.
argument-hint: "[maquette, ex. Main]"
---
Lance l'agent `device-tester` pour l'écran $ARGUMENTS, maquette `maquettes/apercu/$ARGUMENTS.png`.
Rapporte ses écarts. Si le téléphone n'est pas branché (`adb devices`), dis-le et n'invente pas de résultat.
