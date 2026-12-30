# CLAUDE.md — regelspraak-toolchain

## What this repository is

A distribution of RegelSpraak tooling — CLI, scenario runner, decision service (JDK and Quarkus),
Docker and Helm — built on **uchar**, which it carries as the git submodule `uchar/`. It succeeds the deprecated
`yhavinga/regelspraak-java`. It has **no semantics of its own**: parser, resolver, emitter, loader, transpilers,
runtime, fact-model generator, rule graph and scenario layer are uchar's. A question about what RegelSpraak means
(a construct, a verdict, a refusal, a missing form) is a card in uchar, never a change here. `README.md` is the
map; `docs/ENGINE.md` describes the engine and the service.

## Rules

- **Never edit `uchar/`.** A change to uchar is made in uchar, lands there, and arrives here as a pin bump: the
  submodule moved to a newer commit of uchar's main, `git add uchar`.
- **Own code in `dev.uchar.regelspraak.toolchain.*` only**, reading uchar's public API. Never a class in a uchar
  package, and never one in uchar's generated namespaces (`dev.uchar.regelspraak.facts`, `…generated`).
- **One way to a KieBase:** `DroolsBackend.build(document, branch)` over a `uchar-ir-v1` document — the one
  uchar's emitter writes, or one the service is given as its source — always through `UcharBuild`. The transpilers
  take the loader's side tables beside the model, and only that build passes all of them; a transpiler call of our
  own could drop one and still produce a KieBase.
- **Fail fast.** A refusal of uchar is reported with uchar's sentence; nothing is skipped, caught and dropped, or
  answered as if a construct did not exist.
- **The TOKA fragments stay as they are.** `examples/toka/*.rgs` are the 47 definition fragments copied verbatim
  from the TOKA casus, byte-identical to uchar's `toka/casus/*.rgs`; they are never edited, so that the two stay in
  parity. The other files under `examples/toka*` are ordinary project files. Source, rights and status of the casus
  are one text, kept the same in `NOTICE`, `README.md` and `examples/toka/README.md`. `specification/v2.3.0/` holds
  the project's own notes derived from the RegelSpraak specification; the specification itself is not in this
  repository (`NOTICE`).

## Build and gates

```
git submodule update --init --recursive
make check-pin        # scripts/check-pin.sh: submodule initialised, clean, on the recorded commit, which is on uchar's
                      # main (the submodule's origin/main); versions = uchar's
make verify           # check-pin, then the reactor: mvn -B -o verify -Dmaven.test.skip.exec=true
```

The reactor needs no `mvn install`. The first build on a machine needs the network once
(`mvn -B -DskipTests package`), for the plugins and dependencies the local Maven repository lacks, the
antlr4-maven-plugin among them; after that, build offline.

The reactor runs the suites of the own modules, `toolchain`, `service` and `service-quarkus`, and builds uchar's
modules without theirs: `uchar/backends/drools` builds with uchar's own pom, which reads
`-Dmaven.test.skip.exec=true` and skips its suite, and `uchar-frontend` compiles uchar's main sources only. The parent
pom sets `skipExec` to false in the own modules, so their suites run. uchar runs its suites, with its whole gate set,
before a commit lands on its main, and check-pin fails on a pin that is not on that main; the pin is therefore a
tested commit.

Green means `make gates` passes (`scripts/gates.sh`): one summary line per step in order, full logs in `out/gates/`,
nothing runs after a red step (except within parallel steps 3–5, where the other two finish and steps 6–7 do not run).
Steps 1 and 2 run serially; steps 3, 4 and 5 run in parallel (each on a free localhost port, without rebuilding the jar
that step 2 built); then step 6 and step 7 run serially:

```
1 scripts/check-pin.sh        # submodule initialised, clean, on uchar's origin/main; Maven versions = uchar's
2 mvn -B -o verify -Dmaven.test.skip.exec=true
                              # reactor: toolchain, service, service-quarkus suites with skip/floor checks
3 make check-twins            # 3 dialect twins (10+4+4 cases) + vocabulary twin (≥34 reqs) + ambiguous witness (≥4)
4 make check-service-replay   # every golden uchar's gate 12 plays + red leg over HTTP
5 make scenario-test          # 32-line golden TOKA manifest (3 refused listed in scripts/toka-manifest-exclusions.txt)
6 make image                  # decision-service:dev Docker image (TAG=, DESCRIPTOR_SRC=)
7 make kind-smoke             # kind cluster smoke: TOKA HTTP, marker exit 3/503, parameter rollout (CLUSTER=)
```

`make gates-no-docker` runs steps 1–5 (needs Java 21, Maven, python3; no hosted CI runs the gates). Moving the uchar
pin:

```
git -C uchar fetch && git -C uchar checkout <commit on uchar's main>
make gates-no-docker
git add uchar
```

When the pin moves uchar's corpus, equality pins (`EXPECTED_REPLAY_PLAYED`, `EXPECTED_REPLAY_CASES`,
`EXPECTED_RED_FAULTS`, twin case counts) are updated deliberately with their reason in the script. Each own module ends
its tests with the skip-pin step (`tools/check-skips.sh`): every skipped or aborted test is printed by name and fails
the build unless pinned with a reason, a test class that produced no test case fails, and each module is held to a
floor (`FLOORS` in the script). Floors are lower bounds: growth needs no bump; a deliberate removal lowers the floor in
the same commit.

The service gates (`scripts/check-twins.sh`, `scripts/check-service-replay.sh`) start the JDK service themselves on
free loopback ports from the jar `bin/regelspraak jar` names (`scripts/service_replay.py`, `REPLAY_WORKERS` defaults to
4):
- `check-twins` serves `ww-herleving-inkomen-rgs` (10), `jutterswet-uitsluiting-rgs` (4) and
  `jutterswet-nestkenmerk-rgs` (4) from `scripts/twins/`, then `jutterswet-vocabulaires` (`scripts/vocabulary_replay.py`,
  2 cases / ≥34 requests across canonical, per-vocabulary and mixed spellings + `/info`) and
  `scripts/twins/ambiguous-vocabulary.*` (≥4 testimonies).
- `check-service-replay` takes its golden set from `uchar/scripts/check-drools.sh` (checking against `EXPECTED_PLAYED`,
  404), plays each golden with `?explanation=true` (comparing names under `Namen.norm` and states on strict rule sets),
  and pins `EXPECTED_REPLAY_PLAYED` (393) and `EXPECTED_REPLAY_CASES` (1130) beside stale-failing reason lists for
  excluded cases (19 cases of 11 goldens) and unstarted goldens (1, holding an `Unresolved` node). Its red leg sends
  every red case uchar's gate 8 lets Drools fault and demands the pinned `code` and `params` in the 422
  (`EXPECTED_RED_FAULTS`, 69, beside stale-failing `RED_REFUSED`, 17).
- `make scenario-test` runs the 32-line golden TOKA manifest (`examples/toka-scenarios/manifest`); the 3 scenarios
  uchar's scenario resolver refuses are listed with a refusal fragment in `scripts/toka-manifest-exclusions.txt`
  (stale-failing if accepted).

Further checks, run when their area changes: `bash tools/testdata/run_tests.sh` after `make classpath` (the CSV →
Beslistabel converter). `make image` and `make kind-smoke` need Docker and run on the host only.

## Working

- Work enters as a card in `backlog/`: `new/` → `doing/` → `done/`, with the result recorded in the card.
- Commit messages in Dutch: short, the why, wrapped at 72 columns.
- Every identifier is English, as in the Conventions of uchar (`uchar/CLAUDE.md`): classes, methods, fields, variables, shell
  variables and the names of files and directories. The RegelSpraak language and the domain content (declared names in test
  documents, the `jutterswet-*` names) stay Dutch, and so do the parser rules of the grammar. What is visible outside the code is
  English too: JSON keys, OpenAPI, subcommands and flags, Make targets, environment variables, Helm and Docker configuration. What
  comes from RegelSpraak stays (the kinds of declarations `ATTRIBUUT`, `FEITTYPE`, `ROL`, the predicates, the global `rekendatum`, names
  a model declares). The messages of uchar come from its catalogues (codes `RGS-###`, `DROOLS-###`; Dutch by default, `--language`
  or `Accept-Language` chooses). The toolchain's own messages keep their Dutch sentences; a line of `check`, `drl` or `scenario`
  that carries a value or sentence of uchar is labelled in uchar's language (`MessageLanguage.label`; card
  uchar-text-in-uchar-language). The explanation, the verdict lines of `scenario --manifest` and the messages the service itself
  writes keep their Dutch words. A message or OpenAPI description
  that names a JSON key, query parameter, field or Helm value names the English one the code reads;
  `ContractNamesInMessagesTest` refuses the old names in the literals.
