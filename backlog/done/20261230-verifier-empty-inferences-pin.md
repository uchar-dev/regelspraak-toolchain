# verifier-empty-inferences-pin: pin uchar op 9cef49a9a (verifier --empty-inferences)

*Vervolg op `uchar`-kaart `20261230-verifier-empty-inferences.md` (geland en gepusht op `uchar` `main` als `9cef49a9a`).*

Goal: pin de `uchar`-submodule op `9cef49a9a` (hernoeming van `verifier --empty-closures` naar `verifier --empty-inferences` in `uchar/spec/verifier/`), controleer dat eigen code, scripts en documentatie in `regelspraak-toolchain` geen verouderde verwijzingen naar `--empty-closures` bevatten, en haal alle zeven poorten (`make gates`) groen.

Acceptance:
- **Pin (`make check-pin`):**
  - `uchar`-submodule staat schoon op `9cef49a9a` (`origin/main` van `uchar`).
- **Audit eigen code, scripts en documentatie (`toolchain/`, `service/`, `service-quarkus/`, `scripts/`, `README.md`, `docs/ENGINE.md`):**
  - Geen verwijzingen naar `--empty-closures` of `empty_closures` buiten historische afgesloten kaarten onder `backlog/done/`.
- **Volledige gateset:**
  - `make gates` (alle 7 poorten: `pin`, `reactor`, `twins`, `replay`, `manifest`, `image`, `kind-smoke`) is 100% groen zonder overgeslagen ongepinde tests.

May touch:
- `uchar` (alleen de submodule-pin naar `9cef49a9a`, nooit bestanden binnen `uchar/` editen)
- deze kaart (`backlog/doing/20261230-verifier-empty-inferences-pin.md`)

Out of scope:
- Wijzigingen in `uchar` zelf (al geland op `9cef49a9a`).
- Andere openstaande kaarten in `backlog/new/`.

## Result (2026-12-30)

Geland:
- `uchar`-submodule gepind op `9cef49a9a85e3b3d3f47dae8ac19363b9803ea16` (`verifier-empty-inferences`: hernoeming van `verifier --empty-closures` naar `verifier --empty-inferences`, module `Empty_inferences` en getuigenmap `spec/verifier/test/empty-inferences/`).
- Audit van eigen code, scripts en documentatie (`toolchain/`, `service/`, `service-quarkus/`, `scripts/`, `README.md`, `docs/ENGINE.md`): geen verwijzingen naar `--empty-closures` of `empty_closures`.

Verificatie (`make gates` 7/7 GROEN in 7m26s):
- `1 pin`: GROEN (0s, `uchar` op `9cef49a9a`).
- `2 reactor`: GROEN (3m22s, testgevallen per module `217/679/71`, 0 overgeslagen).
- `3 twins`: GROEN (4s, 3 tweelingen, 18 cases + vocabulairetweeling 34 verzoeken + 4 getuigenissen).
- `4 replay`: GROEN (2m31s, `393` goldens, `1130` cases).
- `5 manifest`: GROEN (2s, 32 regels, 29 ok, 3 uitgesloten, 0 mismatch).
- `6 image`: GROEN (14s, `decision-service:dev`).
- `7 kind-smoke`: GROEN (1m19s, `H2 PASS, H3 PASS, H4 PASS`).

