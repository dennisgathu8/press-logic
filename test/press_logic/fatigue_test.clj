(ns press-logic.fatigue-test
  "Tests for fatigue integration with temporal-squad.
   Uses in-memory XTDB node for integration tests and
   with-redefs for env var testing.
   All player data is synthetic."
  (:require [clojure.test :refer [deftest testing is]]
            [press-logic.fatigue :as fatigue]
            [environ.core]
            [xtdb.api :as xt]))

;; ──────────────────────────────────────────────────────────
;; In-memory XTDB node for isolated tests
;; ──────────────────────────────────────────────────────────

(defn- start-in-memory-node []
  (xt/start-node {}))

(defn- seed-synthetic-players!
  "Seeds an in-memory XTDB node with synthetic player
   fatigue data. All player IDs and names are fictional."
  [node]
  (xt/submit-tx node
                [[::xt/put
                  {:xt/id             :player/p101
                   :player/name       "Amara Diallo"
                   :player/fatigue-idx 0.35}]
                 [::xt/put
                  {:xt/id             :player/p202
                   :player/name       "Keza Ndayisaba"
                   :player/fatigue-idx 0.62}]
                 [::xt/put
                  {:xt/id             :player/p303
                   :player/name       "Tendai Moyo"
                   :player/fatigue-idx 0.78}]])
  (xt/sync node))

;; ──────────────────────────────────────────────────────────
;; Tests
;; ──────────────────────────────────────────────────────────

(deftest mock-fatigue-map-has-keyword-keys
  (testing "mock-fatigue-map returns a map with keyword keys"
    (let [m (fatigue/mock-fatigue-map)]
      (is (map? m))
      (is (every? keyword? (keys m))))))

(deftest mock-fatigue-map-values-in-range
  (testing "mock-fatigue-map values are all doubles in [0.0, 1.0]"
    (let [m (fatigue/mock-fatigue-map)]
      (is (every? #(and (number? %) (<= 0.0 % 1.0))
                  (vals m))))))

(deftest xtdb-path-throws-when-env-absent
  (testing "xtdb-path throws ex-info with :type :press-logic/config-error
            when env var is absent"
    (with-redefs [environ.core/env {}]
      (is (thrown-with-msg?
           clojure.lang.ExceptionInfo
           #"TEMPORAL_SQUAD_XTDB_PATH not set"
           (fatigue/xtdb-path)))
      (try
        (fatigue/xtdb-path)
        (catch clojure.lang.ExceptionInfo e
          (is (= :press-logic/config-error
                 (:type (ex-data e)))))))))

(deftest player-fatigue-at-returns-nil-for-unknown
  (testing "player-fatigue-at returns nil for unknown player"
    (with-open [node (start-in-memory-node)]
      (seed-synthetic-players! node)
      (is (nil? (fatigue/player-fatigue-at
                 node
                 :player/p999
                 (java.util.Date.)))))))

(deftest player-fatigue-at-returns-value-for-known
  (testing "player-fatigue-at returns fatigue value for known player"
    (with-open [node (start-in-memory-node)]
      (seed-synthetic-players! node)
      (let [fatigue (fatigue/player-fatigue-at
                     node
                     :player/p101
                     (java.util.Date.))]
        (is (some? fatigue))
        (is (= 0.35 fatigue))))))

(deftest squad-fatigue-at-returns-map
  (testing "squad-fatigue-at returns a map of player-id to double"
    (with-open [node (start-in-memory-node)]
      (seed-synthetic-players! node)
      (let [m (fatigue/squad-fatigue-at
               node (java.util.Date.))]
        (is (map? m))
        (is (= 3 (count m)))
        (is (every? keyword? (keys m)))
        (is (every? number? (vals m)))))))
