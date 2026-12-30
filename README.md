# RegelSpraak toolchain

A distribution of RegelSpraak tooling built on [**uchar**](https://github.com/uchar-dev/uchar) (carried as the git
submodule `uchar/`): a CLI (`bin/regelspraak`), an embeddable Java engine, a scenario runner, an interactive workbench,
and a decision service (JDK `HttpServer` and Quarkus) with Docker and Helm packaging.

This repository has **no semantics of its own** — grammar, resolver, IR emitter, loader, Drools transpilers, runtime,
fact-model generator, rule graph and scenario layer all live in `uchar/`. It succeeds the archived
`yhavinga/regelspraak-java`.

## Quickstart

**Prerequisites:** Java 21+ and Maven (`python3`, Docker, `kind`, `kubectl` and `helm` for the full gate suite).

```bash
# 1. Clone including the uchar submodule
git clone --recurse-submodules https://github.com/uchar-dev/regelspraak-toolchain.git
cd regelspraak-toolchain

# 2. First-time build (needs network once to warm up the local Maven repository)
mvn -B -DskipTests package

# 3. Run the CLI (subsequent builds run offline automatically when sources change)
bin/regelspraak check uchar/corpus/golden/ww-herleving-inkomen-rgs/source.rgs
bin/regelspraak scenario --explanation \
  uchar/corpus/golden/ww-herleving-inkomen-rgs/source.rgs \
  uchar/corpus/golden/ww-herleving-inkomen-rgs/scenario.rgs
bin/regelspraak serve scripts/twins/ww-herleving-inkomen-rgs.service.json \
  uchar/corpus/golden/ww-herleving-inkomen-rgs/source.rgs --port 8080
bin/regelspraak playground --port 8081
```

In an existing clone without the submodule initialised, run `git submodule update --init --recursive`.

## CLI (`bin/regelspraak`)

All commands accept one or more `.rgs` source files (concatenated in order) and share exit codes: `0` success, `1`
model error or scenario failure, `2` wrong invocation, `3` construct not supported by uchar. Pass `--language en` for
English uchar diagnostics (`--explanation` stays Dutch).

| Command | What it does |
|---------|--------------|
| `check <source.rgs...>` | Parse, resolve and build through uchar's exec-model backend |
| `ir <out.json> <source.rgs...>` | Emit a `uchar-ir-v1` JSON document |
| `cases <dir> <source.rgs...>` | Lower a scenario document to uchar case files beside `<dir>/ir.json` |
| `tokens <out.json> <source.rgs...>` | Emit semantic tokens and diagnostics for editors / syntax highlighting |
| `scenario [--trace] [--explanation] [--vocabulary <name>] <source.rgs...>` | Run scenarios via uchar and print PASS / FAIL / MARKER (also `--manifest`) |
| `serve <descriptor.service.json> <source.rgs...> \| <doc.json>` | Start the HTTP decision service (`--detail`, `--allow-markers`, `--host`, `--port`) |
| `playground [<descriptor> <sources...>]` | Start the dev-only browser workbench on `127.0.0.1` (`--host`, `--port`, `--detail`) |
| `openapi [--vocabulary <name>] <out.json> <descriptor> <sources...>` | Write the service's OpenAPI document without starting a server |
| `drl <source.rgs...>` | Print the generated Drools DRL text |
| `graph [--mmd] <out> <source.rgs...>` | Render the rule dependency graph as HTML or Mermaid |
| `facts <outdir> <source.rgs...>` | Write the generated Java fact bean sources |

Equivalent `make` shortcuts exist (`make check`, `make ir`, `make cases`, `make scenario`, `make serve`, `make drl`,
`make graph`, `make facts`, `make scenario-test`) using `FILE=`. See [`docs/ENGINE.md`](docs/ENGINE.md#cli-reference-binregelspraak)
for full flags, exit behaviour and environment variables (`JAVA_OPTS`, `REGELSPRAAK_JAR`).

## Key capabilities

- **HTTP decision service & OpenAPI.** Serves `.rgs` sources or a `uchar-ir-v1` JSON document behind a
  `<name>.service.json` descriptor with startup scope checks, multi-vintage `asOfDate` parameter sets,
  `?explanation=true` / `?explanationParts=true`, `?trace` / `?coverage` / `?fixpoint` (`--detail`) and `GET /openapi`.
  Runs on JDK `HttpServer` (`service/`) or Quarkus (`service-quarkus/`) over the same `DecisionCore`.
- **Strict rule sets (`Afleiden uit leeg: nee`).** Supports uchar's three-valued Kleene K3 semantics where nothing is
  inferred from missing input. Output members carry explicit states, and `?openInputs=true` lists the exact missing
  inputs keeping open outcomes undetermined:

  | Member | Answer form | Meaning |
  |--------|-------------|---------|
  | Attribute | `{"state": "filled", "value": 60}` / `{"state": "empty"}` | Filled value / settled empty |
  | Attribute, characteristic | `{"state": "open"}` | Undetermined (missing input) |
  | Characteristic | `{"state": "holds"}` / `{"state": "holdsNot"}` | Holds / settled not to hold |

- **Named vocabularies.** Accepts canonical names or vocabulary designations liberally on input (`?inputVocabulary=` to
  disambiguate), renders answers and explanations in `?vocabulary=<name>`, and emits per-vocabulary OpenAPI contracts
  with `x-spellings` / `x-valueSpellings`.
- **Docker & Helm.** `make image` builds `decision-service:dev` from `docker/Dockerfile`; `helm/decision-service/`
  deploys it to Kubernetes (`make kind-smoke` verifies it in `kind`). Container configuration:

  | Variable | Meaning |
  |----------|---------|
  | `DESCRIPTOR` | Path to `.service.json` (default: baked TOKA descriptor) |
  | `SOURCES_MANIFEST` | File listing `.rgs` source paths in model order (default: baked TOKA set) |
  | `PORT` | Listening port (default: `8080`) |
  | `ALLOW_MARKERS` | `true` serves unsupported entry points as 503 instead of failing startup with exit 3 |

Full HTTP/OpenAPI/explanation contracts, strict-mode input shapes, vocabularies, deployment options and known limits
are documented in [`docs/ENGINE.md`](docs/ENGINE.md).

## Project structure & verification

| Module | Role |
|--------|------|
| `uchar/backends/drools` | uchar's Drools backend (built via uchar's pom; suites run in uchar) |
| `uchar-frontend/` | uchar's RegelSpraak frontend compiled from `uchar/frontends/regelspraak` |
| `toolchain/` | CLI (`RegelSpraakCli`), `UcharBuild`, scenario runner and `Verbaliser` |
| `service/` | JDK `HttpServer` decision service (`DecisionCore`, OpenAPI, playground) & shaded jar |
| `service-quarkus/` | Quarkus adapter over `DecisionCore` |

Run the verification suite offline after the first Maven build:

```bash
make verify           # check submodule pin + run module test suites offline
make gates-no-docker  # pin, reactor, HTTP twins, uchar corpus replay, TOKA manifest
make gates            # all 7 gates (adds Docker image build + kind cluster smoke test)
```

## Documentation

| Document | Audience & contents |
|----------|---------------------|
| [`docs/ENGINE.md`](docs/ENGINE.md) | Full technical reference: CLI, HTTP decision service, strict rule sets, `explanationParts`, vocabularies, Docker/Helm deployment and known limits |
| [`CHANGELOG.md`](CHANGELOG.md) | Chronological log of contract and behaviour changes since the English-names migration |
| [`CLAUDE.md`](CLAUDE.md) | Maintainer & agent guide: architectural invariants, submodule pin workflow and exact gate specifications |

## The TOKA casus and the specification

`examples/toka*` holds the TOKA casus the tests and the golden scenarios run on.

> **TOKA casus.** Source: *RegelSpraak specificatie* v2.3.0 (4-12-2025), Bijlage 1, "Treinen Op Korte Afstand" (TOKA,
> a fictitious act from the Belastingdienst's ALEF course), published by the Belastingdienst at
> https://wendbarewetsuitvoering.pleio.nl/page/view/291f5846-cdfc-42d9-9f31-a2158fe59128/specificaties-regelspraak.
> Rights notice of the source: "© 2025 Belastingdienst / Alle rechten voorbehouden".
> Status: the Belastingdienst indicated to the maintainer on 2026-10-13 that TOKA is meant to be releasable. It is
> probably under EUPL-1.2, like ALEF (https://github.com/belastingdienst/ALEF) and the repository
> MinBZK/regels.overheid.nl, which carries a 2022 version of the course casus. Written confirmation: not yet received.
> The licence of this repository (Apache-2.0) does not cover this material.

Copied verbatim from the casus: the 47 definition fragments `examples/toka/*.rgs`, byte-identical to uchar's
`toka/casus/*.rgs`; they are not edited, so that the two stay in parity. Derived from the casus or this project's own
work: the rest of `examples/toka*` (the README and the service descriptor `toka.service.json` in `examples/toka/`, the
scenarios in `examples/toka-scenarios/`, the reconciliation in `examples/toka-reconciliation/`), the decision-table
examples `examples/beslistabel/spec12-*.rgs`, and the tests and test resources that load the casus.

The RegelSpraak v2.3.0 specification itself is not in this repository; `NOTICE` says where it is published.
`specification/v2.3.0/` holds this project's own notes derived from it.

## Working here

Work enters as a card in `backlog/` (`new/` → `doing/` → `done/`). Questions about what RegelSpraak means — a
construct, verdict, or refusal — belong in [`uchar`](https://github.com/uchar-dev/uchar), never here. Code identifiers
and external contracts are English; RegelSpraak domain names and explanations are Dutch (see [`CLAUDE.md`](CLAUDE.md)).
