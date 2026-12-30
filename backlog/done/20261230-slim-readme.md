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

## Result (2026-12-30)

Geland:
- `README.md` teruggebracht van 799 naar 143 regels: directe Quickstart (met geverifieerde `ww-herleving-inkomen-rgs`-voorbeelden), compacte CLI-tabel, kernfuncties (beslisservice, strikte regelsets met staatstabel, vocabulaires, Docker/Helm), moduletabel, `make gates`-overzicht, documentatiekaart en het verbatim TOKA-herkomstblok (identiek aan `NOTICE` en `examples/toka/README.md`).
- `CHANGELOG.md` (nieuw, 422 regels): bevat het volledige historische contractlogboek dat in `README.md` onder `Contract change: English names` stond, woordelijk behouden.
- `docs/ENGINE.md`: uitgebreid met volledige `CLI reference (bin/regelspraak)` (incl. `MessageLanguage`, `tokens`, `--explanation`, exitcodes, `JAVA_OPTS`/`REGELSPRAAK_JAR`), `Vocabularies` (incl. `generatedFrom`, `Characteristic.kind`-fallback), uitgebreide `Deploying`-details en `Known limits` (verouderde "not creations"-vermelding rechtgezet); dode verwijzingen naar `(README, ...)` opgeruimd.
- `CLAUDE.md`: uitgebreid met de pin-bump-stappen, de 7-staps `scripts/gates.sh`-opbouw en de exacte gate-invariants van `check-twins` en `check-service-replay` uit de oude README.
- `ContractNamesInMessagesTest.java`: verwijzing bijgewerkt van `(README, "Contract change")` naar `CHANGELOG.md`.

Verificatie (`make gates` 7/7 GROEN in 8m28s):
- `1 pin`: GROEN (1s, `uchar` op `9cef49a9a`).
- `2 reactor`: GROEN (3m11s, testgevallen per module `217/679/71`, 0 overgeslagen).
- `3 twins`: GROEN (4s, 3 tweelingen, 18 cases + vocabulairetweeling 34 verzoeken + 4 getuigenissen).
- `4 replay`: GROEN (2m30s, `393` goldens, `1130` cases).
- `5 manifest`: GROEN (2s, 32 regels, 29 ok, 3 uitgesloten, 0 mismatch).
- `6 image`: GROEN (1m26s, `decision-service:dev`).
- `7 kind-smoke`: GROEN (1m20s, `H2 PASS, H3 PASS, H4 PASS`).

