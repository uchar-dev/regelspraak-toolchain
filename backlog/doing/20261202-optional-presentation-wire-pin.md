# optional-presentation-wire-pin: pin uchar op a746f229b (optionele presentatievelden en RuleVersion.kind)

*Vervolg op `uchar`-kaart `20261202-optional-presentation-wire.md` (geland op `uchar` `main` als `a746f229b`).*

Goal: pin de `uchar`-submodule op `a746f229b`, pas eigen code, tests, fixtures en documentatie in `regelspraak-toolchain` aan waar de nieuwe `uchar-ir-v1`-wire-vorm dat vraagt (optionele één-waarde-vlag `ObjectType.animate: true`, optionele `Characteristic.kind`, verplicht kernveld `RuleVersion.kind` ter vervanging van `initialisation: boolean` met optionele `RuleVersion.presentation` op `attribute`-versies), verifieer dat de dienst en uitleg ook een IR-document zonder deze optionele presentatievelden foutloos verwerken, en haal alle zeven poorten (`make gates`) groen.

Acceptance:
- **Pin (`make check-pin`):**
  - `uchar`-submodule staat schoon op `a746f229b` (`origin/main` van `uchar`).
- **Eigen code, fixtures en tests (`toolchain/`, `service/`, `service-quarkus/`, `scripts/`):**
  - Eventuele handgeschreven IR-fixtures of JSON-bouwers zijn omgezet naar de nieuwe `uchar-ir-v1`-vorm (geen `animate: false`/`null`, `RuleVersion.kind` i.p.v. `initialisation`, geen `presentation` op `characteristic`/`initialisation`).
  - Alle plekken die `Characteristic.kind` / `ot.characteristicKinds` of `RuleVersion` lezen zijn veilig wanneer optionele presentatievelden ontbreken (bijv. bij een Catala- of F-logic-IR-document zonder `animate`, `Characteristic.kind` en `RuleVersion.presentation`).
  - Ten minste één gerichte test toont aan dat de dienst (inclusief uitleg/antwoord) een `uchar-ir-v1`-document zonder `animate`, `Characteristic.kind` en `RuleVersion.presentation` correct verwerkt.
  - Eventuele tests op `RGS-110`-meldingsformulering of `check-service-replay` zijn bijgewerkt indien geraakt.
- **Documentatie (`README.md`, `docs/ENGINE.md`):**
  - Alleen bijwerken waar verouderde verwijzingen naar `animate: false`, verplichte `Characteristic.kind` of `RuleVersion.initialisation` staan.
- **Volledige gateset:**
  - `make gates` (alle 7 poorten: `pin`, `reactor`, `twins`, `replay`, `manifest`, `image`, `kind-smoke`) is 100% groen zonder overgeslagen ongepinde tests.

May touch:
- `uchar` (alleen de submodule-pin naar `a746f229b`, nooit bestanden binnen `uchar/` editen)
- `toolchain/`, `service/`, `service-quarkus/`
- `scripts/`
- `README.md`, `docs/ENGINE.md`
- deze kaart (`backlog/doing/20261202-optional-presentation-wire-pin.md`)

Out of scope:
- Wijzigingen in `uchar` zelf (al geland op `a746f229b`).
- Andere openstaande kaarten in `backlog/new/` (`role-and-existence-expectations-in-service`, `strict-timelines-in-service`).
