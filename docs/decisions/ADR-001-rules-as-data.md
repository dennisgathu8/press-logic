# ADR-001: Rules as Data

## Status

Accepted

## Date

2024-03-10

## Context

press-logic needs to encode tactical pressing rules that coaches and analysts can understand, interrogate, modify, and hand back as configuration — without requiring a model retrain or code change.

The pressing rules must evaluate against StatsBomb event sequences and produce a deterministic dataset of moments where conditions were satisfied or violated. The system must also integrate with temporal-squad's fatigue data to add a mechanical execution dimension.

The core question: **how should pressing rules be represented?**

## Options Considered

### Option 1: Neural Net Classifier

Train a model on labelled pressing events. Output: probability of pressing trigger.

- **Pro:** Can capture complex, non-linear relationships in the data
- **Con:** Opaque — a coach cannot ask "why did you say press here?"
- **Con:** Requires labelled training data that doesn't exist for pressing triggers
- **Con:** Retraining required for every threshold change
- **Con:** Probabilistic output (confidence score) rather than deterministic condition evaluation

### Option 2: Decision Tree

Encode pressing rules as a decision tree with branching conditions.

- **Pro:** More interpretable than a neural net
- **Con:** Tree structure makes it hard to express conjunctive conditions cleanly
- **Con:** Still requires code changes to modify rules
- **Con:** No natural integration point for fatigue as a cross-cutting concern

### Option 3: Plain If/Else Functions

Write pressing rules as Clojure functions with if/else branches.

- **Pro:** Simple, fast, easy to test
- **Con:** Rules are buried in code — a coach cannot read or modify them
- **Con:** Adding a new rule requires writing new Clojure code
- **Con:** No separation between rule definition and rule evaluation

### Option 4: core.logic Relations with EDN Configuration (Selected)

Define pressing rules as EDN data structures in configuration files. Load and compile them to core.logic relations at runtime.

- **Pro:** Rules are data — a coach can read `high-press.edn` and understand every condition
- **Pro:** Modifying a threshold is editing a config file, not writing code
- **Pro:** core.logic provides relational evaluation with clear semantics
- **Pro:** EDN files can be version-controlled, diffed, and reviewed
- **Pro:** Fatigue integrates naturally as another condition type
- **Con:** No probabilistic output — rules are binary (satisfied/not satisfied)
- **Con:** Rules must be explicitly authored — no learning from data
- **Con:** core.logic adds a dependency and learning curve

## Decision

**Use core.logic with EDN configuration files.**

The pressing rules are encoded as EDN maps in `resources/rules/`. Each rule has:
- A unique `:rule/id`
- A human-readable `:rule/name` and `:rule/description`
- A vector of `:rule/conditions`, each with a `:condition/type` and type-specific parameters
- A `:rule/weight` for prioritisation

The `rules.clj` namespace loads these files from the classpath and provides a `condition-satisfied?` multi-method that dispatches on `:condition/type`. The `engine.clj` namespace evaluates all rules against events and fatigue data.

## Consequences

### Positive

1. **Coach-readable:** A coach can open `high-press.edn` and understand exactly when a high press is triggered
2. **Modifiable without code:** Changing the fatigue threshold from 0.7 to 0.65 is editing one line in an EDN file
3. **Auditable:** Every pressing decision can be traced back to specific conditions in a specific rule file
4. **Testable:** Rules are data — they can be loaded, validated, and tested independently
5. **Version-controlled:** Rule changes show up as clean diffs in git history

### Negative

1. **No probabilistic output:** The system says "press" or "don't press" — not "72% likely to press." This is intentional: a coach needs a decision, not a probability
2. **Manual rule authoring:** New pressing rules must be written by someone who understands both the tactical concept and the EDN format. There is no learning from data
3. **Limited expressiveness:** Complex temporal patterns (e.g., "press if the opponent has made 3 backward passes in the last 30 seconds") require extending the condition type system

### Mitigations

- The `condition-satisfied?` function uses `case` dispatch, making it straightforward to add new condition types
- The `mock-fatigue-map` function enables standalone evaluation without temporal-squad, reducing the barrier to experimentation
- The violation report separates tactical conditions from fatigue limitations, making it clear which dimension is responsible for each decision
