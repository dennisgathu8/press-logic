(ns press-logic.fatigue
  "Queries temporal-squad's XTDB bi-temporal store
   to retrieve player fatigue indices at a specific
   valid-time.

   This is the fatigue-aware pressing dimension:
   a press trigger is only fully valid if the nearest
   player has the mechanical capacity to execute it.

   Cross-project integration: press-logic depends on
   temporal-squad's XTDB data store. The node is
   opened read-only and closed after every query.

   Security: the XTDB data path comes from
   TEMPORAL_SQUAD_XTDB_PATH env var only.
   Never hardcode this path."
  (:require [xtdb.api :as xt]
            [clojure.java.io :as io]
            [environ.core :refer [env]]
            [taoensso.timbre :as log]))

(defn xtdb-path
  "Returns the temporal-squad XTDB data directory
   from environment. Throws if not set."
  []
  (or (env :temporal-squad-xtdb-path)
      (throw (ex-info
              "TEMPORAL_SQUAD_XTDB_PATH not set"
              {:type :press-logic/config-error}))))

(defn open-temporal-squad-node
  "Opens a connection to temporal-squad's XTDB
   RocksDB store.
   IMPORTANT: caller must close the node after use
   via (.close node) or with-open."
  []
  (let [path (xtdb-path)]
    (log/info "Opening temporal-squad XTDB node"
              {:path path})
    (xt/start-node
     {:xtdb/tx-log
      {:kv-store
       {:xtdb/module 'xtdb.rocksdb/->kv-store
        :db-dir (io/file path "tx-log")}}
      :xtdb/document-store
      {:kv-store
       {:xtdb/module 'xtdb.rocksdb/->kv-store
        :db-dir (io/file path "doc-store")}}
      :xtdb/index-store
      {:kv-store
       {:xtdb/module 'xtdb.rocksdb/->kv-store
        :db-dir (io/file path "index-store")}}})))

(defn player-fatigue-at
  "Returns the fatigue index for a player as of
   valid-time from temporal-squad's XTDB store.
   Returns nil if no record found.

   player-id  — namespaced keyword e.g. :player/p42
   valid-time — java.util.Date (match date)"
  [node player-id valid-time]
  (when-let [doc (xt/entity
                  (xt/db node valid-time)
                  player-id)]
    (:player/fatigue-idx doc)))

(defn squad-fatigue-at
  "Returns a map of player-id to fatigue-idx for
   all players as of valid-time.
   Used to enrich press trigger evaluation with
   real fatigue data from temporal-squad."
  [node valid-time]
  (let [results (xt/q
                 (xt/db node valid-time)
                 '{:find  [?id ?fatigue]
                   :where [[?id :player/fatigue-idx
                             ?fatigue]]})]
    (into {} (map (fn [[id fatigue]] [id fatigue])
                  results))))

(defmacro with-temporal-squad
  "Opens the temporal-squad XTDB node, binds to sym,
   executes body, closes node on exit.
   Always use this — never leave the node open."
  [[sym] & body]
  `(with-open [~sym (open-temporal-squad-node)]
     ~@body))

(defn mock-fatigue-map
  "Returns a synthetic fatigue map for use in tests
   and standalone demos where temporal-squad XTDB
   data is not available.
   All player names and IDs are synthetic."
  []
  {:player/p101 0.35
   :player/p202 0.62
   :player/p303 0.78
   :player/p404 0.45
   :player/p505 0.20})
