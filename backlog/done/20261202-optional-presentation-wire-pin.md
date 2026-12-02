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

## Result (2026-12-02)

Geland:
- `uchar`-submodule gepind op `a746f229b2bff50a361c9c39b58988d55e248061` (`optional-presentation-wire`: optionele één-waarde-vlag `ObjectType.animate: true`, optionele `Characteristic.kind`, verplicht kernveld `RuleVersion.kind` in plaats van `initialisation: boolean` met optionele `RuleVersion.presentation` alleen op `attribute`-versies).
- Audit van alle eigen code, fixtures, scripts en documentatie (`toolchain/`, `service/`, `service-quarkus/`, `scripts/`, `README.md`, `docs/ENGINE.md`): geen verouderde IR-fixtures of `RGS-110`-tekstkoppelingen; `NameReader`, `DecisionCore`, `OpenValues`, `OpenApiEmitter`, `RequestMapper`, `Playground`, `OpenReads` en de replay-scripts waren al veilig bij ontbrekende presentatievelden.
- `Verbaliser.predicate` (`toolchain/`) veilig gemaakt voor optionele `Characteristic.kind`: controleert kenmerkbestaan voortaan via `Naming.characteristicOf` in plaats van op een niet-lege `characteristicKind`, en gebruikt bij een gedeclareerd kenmerk zonder `kind` (zoals Catala en F-logic emitteren) de neutrale vorm `"is"` / `"is niet"` in kenmerktoekenningen, defaults-groepen, tijdsafhankelijke kenmerken, open kenmerken en `CharacteristicCheck`-voorwaarden; gedocumenteerd in `README.md`.
- Gerichte tests toegevoegd in `ExplanationFollowsCharacteristicKindTest` (`toolchain/`) en `DocumentSourceTest` (`service/`): dekken gestripte `uchar-ir-v1`-documenten zonder `animate`, `Characteristic.kind` en `RuleVersion.presentation` (met alle drie `RuleVersion.kind`-waarden `attribute`, `characteristic` en `initialisation`, inclusief antwoord, uitleg, `explanationParts`, `/info` en OpenAPI), de Catala-golden `jutterswet-penningrecht-catala` (`PrioritizedDefaults` op een kenmerk zonder `kind`) en een strikt document met open kenmerk zonder `kind`.

Verificatie (`make gates` 7/7 GROEN in 7m30s):
- `1 pin`: GROEN (0s, `uchar` op `a746f229b`).
- `2 reactor`: GROEN (3m08s, testgevallen per module `217/679/71`, 0 overgeslagen).
- `3 twins`: GROEN (4s, 3 tweelingen, 18 cases + vocabulairetweeling 34 verzoeken + 4 getuigenissen).
- `4 replay`: GROEN (2m25s, `393` goldens, `1130` cases, `6580` uitlegzinnen, `4579` uitgelegde voorwaarden, `3570` berekende waarden, `6857` gelezen waarden gekoppeld, `0` met `"niet is vast te stellen"`, `69` rode foutsoorten).
- `5 manifest`: GROEN (2s, 32 regels, 29 ok, 3 uitgesloten, 0 mismatch).
- `6 image`: GROEN (37s, `decision-service:dev`).
- `7 kind-smoke`: GROEN (1m20s, `H2 PASS, H3 PASS, H4 PASS`).
