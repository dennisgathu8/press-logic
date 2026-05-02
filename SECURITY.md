# Security Policy — press-logic

## EDN Rule Injection Risk

The EDN rule files in `resources/rules/` are configuration, not code. They are loaded from the classpath via `clojure.edn/read-string` and compiled to core.logic relations at runtime.

**If rule editing is ever exposed through a web interface:**

- All EDN inputs **must** be sanitised before evaluation
- Dynamically compiled relations are a **code injection surface**
- `clojure.edn/read-string` is safe (unlike `read-string` from `clojure.core`), but the compiled relations can still encode arbitrary logic if the condition types are extended without validation
- Rule files must be loaded from the classpath only — never from user-supplied file paths
- Implement a strict allow-list of `:condition/type` values before compiling any user-submitted rule

## XTDB Node Lifecycle

The XTDB node opened in `fatigue.clj` for temporal-squad integration **must always be closed after use**.

- Open RocksDB file locks that are not released will **corrupt the data store**
- Always use `with-temporal-squad` macro or `with-open` — never call `open-temporal-squad-node` without a corresponding close
- In production, consider connection pooling with a single long-lived node rather than open/close per query

## No Hardcoded Paths

- The XTDB data path comes from the `TEMPORAL_SQUAD_XTDB_PATH` environment variable only
- The StatsBomb data path comes from `STATSBOMB_DATA_PATH` environment variable only
- No paths are embedded as string literals in source code
- The `environ` library is used consistently across all three portfolio projects (pitch-pipe, temporal-squad, press-logic)

## No Hardcoded Credentials

This project makes no external API calls. The `environ` pattern is established for consistency with other portfolio projects that do.

## Network Listeners

- nREPL is bound to `127.0.0.1` only (configured in `project.clj` `:repl-options`)
- No HTTP server is exposed in this library
- No network listeners in development or production

## Test Data

- All test fixtures use **synthetic player names and IDs** only
- Synthetic player names: "Amara Diallo", "Keza Ndayisaba", "Tendai Moyo"
- Synthetic player IDs: 101, 202, 303
- No real player biometric or fatigue data is included in any test fixture
- Player fatigue data should be treated as **personal data** under GDPR and equivalent frameworks

## Dependencies

All dependencies are pinned to specific versions in `project.clj`. Review dependency updates for security patches regularly.
