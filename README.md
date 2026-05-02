# press-logic

[![CI](https://github.com/dennisgathu8/press-logic/actions/workflows/ci.yml/badge.svg)](https://github.com/dennisgathu8/press-logic/actions/workflows/ci.yml)

**Tactical pressing rules as auditable data — core.logic evaluation with fatigue-aware pressing via XTDB.**

*Project 3 of 5 in the [Clojure Sports Data Engineering Portfolio](https://github.com/dennisgathu8)*

---

## What Problem Does This Solve?

Football pressing analysis today relies on black-box models that produce confidence scores a coach cannot interrogate or modify. **press-logic** encodes tactical pressing rules as EDN data structures that compile to core.logic relations — producing auditable, coach-readable decisions instead of opaque probabilities.

---

## The Interpretability Argument

A neural net says: *"press now, 87% confidence."*
A coach asks: *why?* The model has no answer.

A core.logic rule says:

> Press when the ball is in zone 14, the ball carrier is under pressure, and the nearest pressing player's fatigue index is below 0.7.

A coach can **read that**. **Disagree with it**. And hand back a different threshold as a config file — without requiring a model retrain.

This is the difference between a system that makes decisions *for* a coach and one that makes decisions *with* them.

---

## The Fatigue-Aware Dimension

Tactical conditions being met is not the same as having the mechanical capacity to execute. STATSWING's research on mechanical execution capacity reveals a critical gap: a pressing trigger can be tactically correct but physically impossible.

**What this means in practice:** If a player has been sprinting for 70 minutes and their fatigue index is 0.82, a high press trigger that requires sub-0.7 fatigue should *not* fire — even though every tactical condition is met. The player simply cannot execute the press at the required intensity.

press-logic introduces this dimension by querying [temporal-squad](https://github.com/dennisgathu8/temporal-squad)'s XTDB bi-temporal store directly. This is the first cross-project integration in the portfolio roadmap — tactical analysis informed by physical readiness data, not just event sequences.

---

## Architecture

```
                     ┌──────────────────────┐
                     │  EDN Rule Files      │
                     │  resources/rules/    │
                     │                      │
                     │  • high-press.edn    │
                     │  • mid-block.edn     │
                     │  • rest-defence.edn  │
                     │  • counterpress.edn  │
                     └──────────┬───────────┘
                                │
                                ▼
                     ┌──────────────────────┐
                     │  rules.clj           │
                     │  Load & compile EDN  │
                     │  to core.logic       │
                     │  relations           │
                     └──────────┬───────────┘
                                │
            ┌───────────────────┼───────────────────┐
            │                   │                   │
            ▼                   ▼                   ▼
 ┌─────────────────┐ ┌──────────────────┐ ┌────────────────┐
 │  StatsBomb      │ │  engine.clj      │ │  fatigue.clj   │
 │  Event Data     │ │  Evaluate rules  │ │  Query XTDB    │
 │  (via pitch-    │ │  against events  │ │  for player    │
 │   pipe)         │ │  + fatigue data  │ │  fatigue at    │
 └────────┬────────┘ └────────┬─────────┘ │  valid-time    │
          │                   │           └───────┬────────┘
          └───────────────────┘                   │
                     │                            │
                     ▼                   ┌────────┴────────┐
          ┌──────────────────┐           │  temporal-squad  │
          │  report.clj      │           │  XTDB Store     │
          │  Violation       │           │  (bi-temporal)  │
          │  report:         │           └─────────────────┘
          │  • Missed press  │
          │  • Fatigue-      │
          │    limited       │
          └──────────────────┘
```

---

## The Four Pressing Rules

### 1. High Press Trigger (`:press/high`)
Press valid when ball is in the attacking or middle third, ball carrier is under pressure, and pressing player fatigue is below **0.7**. Designed to win the ball high and generate high-quality chances.

### 2. Mid Block Press Trigger (`:press/mid-block`)
Press valid when ball is in the middle third, defensive shape is compact. Fatigue threshold: **0.6**. Used to force backward passes and reset opponent build-up.

### 3. Rest Defence Press Trigger (`:press/rest-defence`)
Press valid when ball is in the defensive third with high risk of concession. Fatigue threshold is strict at **0.4** — pressing when fatigued in the defensive third is high risk.

### 4. Counterpressing Trigger (`:press/counter`)
Press valid immediately after possession loss within a **5-second** window (the Gegenpressing principle). Ball must be in middle or attacking third, fatigue below **0.65**.

---

## How to Run

### Prerequisites

- Java 17+
- [Leiningen](https://leiningen.org)
- [pitch-pipe](https://github.com/dennisgathu8/pitch-pipe) (for zone enrichment)
- [temporal-squad](https://github.com/dennisgathu8/temporal-squad) (for fatigue integration)

### Mode 1: Standalone (Mock Fatigue)

```bash
lein run --match-id 3764760 --format edn
```

Uses synthetic fatigue data — no temporal-squad XTDB connection required. Good for demos and development.

### Mode 2: With Temporal-Squad Integration

```bash
export TEMPORAL_SQUAD_XTDB_PATH=/path/to/temporal-squad/xtdb-data
export STATSBOMB_DATA_PATH=$HOME/data/statsbomb-open-data/data

lein run --match-id 3764760 \
  --use-fatigue true \
  --valid-time 2024-03-10T00:00:00Z \
  --format json
```

Queries real player fatigue data from temporal-squad's XTDB bi-temporal store.

---

## Example Report Output

```edn
{:report/missed-press
 [{:type :missed-press
   :minute 25
   :zone :zone08
   :rules (:press/high :press/mid-block)}]
 :report/fatigue-limited
 [{:type :fatigue-limited
   :minute 45
   :zone :zone14
   :player :player/p303
   :fatigue 0.78
   :rules (:press/mid-block)}]
 :report/total-events 3
 :report/missed-count 1
 :report/fatigue-count 1
 :report/summary
 "1 missed press opportunities. 1 fatigue-limited. 3 total events evaluated."}
```

---

## What I Learned

Building press-logic was the moment I understood why rules-as-data matters for coaching contexts. When I first wrote the condition evaluator, I almost hardcoded the pressing thresholds as function arguments — the developer instinct to parameterise via code. But the moment I loaded the first EDN rule file and saw that a coach could open `high-press.edn`, change the fatigue threshold from 0.7 to 0.65, and get a completely different violation report without touching a single line of Clojure — that was the moment the architecture clicked. The interpretability isn't a feature you add on top. It's a constraint you design around from the beginning. And the fatigue dimension made it real: a pressing trigger that ignores the player's physical state is a tactical fiction. Connecting two projects in the portfolio to prove that point — querying temporal-squad's XTDB store from press-logic's evaluation engine — was the most satisfying integration I've built.

---

## Running Tests

```bash
lein test
```

All tests use synthetic player data and mock fatigue maps. No real player biometric data is used anywhere in the test suite.

---

## Data Attribution

This project uses the [StatsBomb Open Data](https://github.com/statsbomb/open-data) dataset, made available under the [Creative Commons Attribution-NonCommercial-ShareAlike 4.0 International License](https://creativecommons.org/licenses/by-nc-sa/4.0/).

StatsBomb open data is provided for non-commercial research and educational purposes. Full attribution: **Data provided free of charge by StatsBomb.**

---

## Portfolio Context

| # | Project | Focus |
|---|---------|-------|
| 1 | [pitch-pipe](https://github.com/dennisgathu8/pitch-pipe) | Zone enrichment & xG pipeline |
| 2 | [temporal-squad](https://github.com/dennisgathu8/temporal-squad) | Bi-temporal player state via XTDB |
| **3** | **press-logic** | **Tactical pressing rules as data** |
| 4 | *Coming soon* | — |
| 5 | *Coming soon* | — |

---

## License

MIT License. See [LICENSE](LICENSE) for details.

## Contributors

- **Dennis Gathu** ([@dennisgathu8](https://github.com/dennisgathu8)) - Sole Contributor
