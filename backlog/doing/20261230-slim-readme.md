# slim-readme: compacte mensgerichte README met heldere verdeling over CHANGELOG, ENGINE en CLAUDE

*Aangemaakt en geclaimd op 2026-12-30.*

Goal: maak `README.md` kort, overzichtelijk en direct bruikbaar voor menselijke lezers (~140–170 regels in plaats van ~800), zonder enig nuttig detail voor integrators, maintainers of agents te verliezen: verplaats het chronologische contractlogboek naar `CHANGELOG.md`, breng ontbrekende CLI-, vocabulaire-, container- en begrenzingdetails onder in `docs/ENGINE.md`, verplaats agent-/gate-details naar `CLAUDE.md`, en behoud de TOKA-herkomsttekst in `README.md` verbatim gelijk aan `NOTICE` en `examples/toka/README.md`.

Acceptance:
- **`README.md`:**
  - Compact (~140–180 regels), gericht op nieuwe lezers en gebruikers: korte intro, Quickstart (clone + build + 4 dagelijkse commando's), overzichtelijke CLI-tabel, kernfuncties met links naar `docs/ENGINE.md`, moduletabel, Docker/Helm-samenvatting, `make gates` in het kort, verbatim TOKA-herkomstblok (gelijk aan `NOTICE` en `examples/toka/README.md`) en links naar `docs/ENGINE.md`, `CHANGELOG.md` en `CLAUDE.md`.
- **`CHANGELOG.md`:**
  - Bevat het volledige chronologische contractlogboek dat in `README.md` onder `Contract change: English names` stond, zodat geen enkele migratie- of kaartnotitie verloren gaat.
- **`docs/ENGINE.md`:**
  - Bevat alle actuele technische contractdetails die voorheen alleen in `README.md` stonden: CLI-referentie (incl. `--language` / `MessageLanguage`, `tokens`, `ir`, `cases`, `scenario --explanation`, `openapi`, `drl`, `graph`, `facts`, `jar`, exitcodes, `JAVA_OPTS` / `REGELSPRAAK_JAR`), volledige **Vocabularies**-sectie (incl. `Characteristic.kind`-fallback en `generatedFrom`), uitgebreide **Deploying**-sectie (`.dockerignore`, `kind-smoke.sh`), en een opgeschoonde **Known limits**-sectie (zonder het verouderde punt dat creaties niet worden uitgelegd). Geen dode verwijzingen meer naar verplaatste README-koppen.
- **`CLAUDE.md`:**
  - Bevat de pin-bump-stappen, de volledige 7-stappen-gate-opbouw (`scripts/gates.sh`, `out/gates/`, parallelle stap 3–5, `REPLAY_WORKERS`, `TAG=`/`DESCRIPTOR_SRC=`/`CLUSTER=`), en de exacte gate-invariants van `check-twins` en `check-service-replay` die eerder in `README.md` stonden; geen dode verwijzing naar `(README, "The gates")`.
- **Verwijzingen & verificatie:**
  - `ContractNamesInMessagesTest.java` verwijst naar `CHANGELOG.md` i.p.v. `(README, "Contract change")`.
  - Volledige `make gates` (alle 7 poorten: `pin`, `reactor`, `twins`, `replay`, `manifest`, `image`, `kind-smoke`) is 100% groen.

May touch:
- `README.md`
- `CHANGELOG.md` (nieuw)
- `docs/ENGINE.md`
- `CLAUDE.md`
- `toolchain/src/test/java/dev/uchar/regelspraak/toolchain/engine/ContractNamesInMessagesTest.java`
- deze kaart (`backlog/doing/20261230-slim-readme.md`)

Out of scope:
- Wijzigingen in `uchar/` of in de productcode onder `toolchain/src/main/`, `service/src/main/`, `service-quarkus/`.
- Wijzigingen aan de TOKA-herkomsttekst zelf (moet verbatim gelijk blijven aan `NOTICE` en `examples/toka/README.md`).
