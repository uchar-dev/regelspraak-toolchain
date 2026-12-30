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
