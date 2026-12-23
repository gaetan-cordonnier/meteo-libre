---
paths:
  - "core/**"
---
- Kotlin pur, coroutines et kotlinx.serialization. Heures en `java.time`, avec le fuseau du lieu.
- Chaque fournisseur est derrière une interface de `core/.../domain` ; les DTO ne sortent pas de `data`.
- Tests JUnit avec des réponses réelles enregistrées dans `core/src/test/resources`. Aucun appel réseau en test.
- Donnée absente = `null`, jamais 0.
