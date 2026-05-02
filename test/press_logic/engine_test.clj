(ns press-logic.engine-test
  "Tests for the core.logic pressing rule evaluation engine.
   Uses synthetic events and mock fatigue — no XTDB
   connection required."
  (:require [clojure.test :refer [deftest testing is]]
            [press-logic.engine :as engine]
            [press-logic.rules :as rules]
            [press-logic.fatigue :as fatigue]))

(def ^:private synthetic-event-all-met
  "Synthetic event where all high-press conditions are met:
   zone14 (attacking third), under pressure, player 101
   has fatigue 0.35 (below 0.7 threshold)."
  {:index 1
   :minute 23
   :zone :zone14
   :under_pressure true
   :player {:id 101}})

(def ^:private synthetic-event-zone-fail
  "Synthetic event where zone is in defensive third —
   high press should NOT fire."
  {:index 2
   :minute 45
   :zone :zone02
   :under_pressure true
   :player {:id 202}})

(def ^:private synthetic-event-fatigue-high
  "Synthetic event where zone and pressure are correct
   but player 303 has fatigue 0.78 (above all thresholds
   except high press at 0.7, but 0.78 > 0.7 so fails)."
  {:index 3
   :minute 67
   :zone :zone14
   :under_pressure true
   :player {:id 303}})

(def ^:private mock-fatigue (fatigue/mock-fatigue-map))

(deftest evaluate-event-returns-four-rule-keys
  (testing "evaluate-event returns a map with 4 rule keys"
    (let [all-rules (rules/load-all-rules)
          result    (engine/evaluate-event
                    all-rules
                    synthetic-event-all-met
                    mock-fatigue)]
      (is (= 4 (count result)))
      (is (contains? result :press/high))
      (is (contains? result :press/mid-block))
      (is (contains? result :press/rest-defence))
      (is (contains? result :press/counter)))))

(deftest evaluate-event-fired-when-conditions-met
  (testing "evaluate-event marks :result/fired? true when all conditions met"
    (let [all-rules (rules/load-all-rules)
          result    (engine/evaluate-event
                    all-rules
                    synthetic-event-all-met
                    mock-fatigue)]
      ;; Player p101 has fatigue 0.35, zone14 is in high press zones,
      ;; under_pressure is true — high press should fire
      (is (true? (get-in result [:press/high :result/fired?]))))))

(deftest evaluate-event-fatigue-limiting
  (testing "evaluate-event marks :result/fatigue-limiting? true when
            tactical conditions met but fatigue too high"
    (let [all-rules (rules/load-all-rules)
          result    (engine/evaluate-event
                    all-rules
                    synthetic-event-fatigue-high
                    mock-fatigue)]
      ;; Player p303 has fatigue 0.78.
      ;; High press threshold is 0.7 — zone14 is in high-press zones,
      ;; pressure is true, but fatigue 0.78 > 0.7, so it's fatigue-limiting
      (is (true? (get-in result
                         [:press/high
                          :result/fatigue-limiting?]))))))

(deftest evaluate-match-count-matches-events
  (testing "evaluate-match returns same count as input events"
    (let [events [synthetic-event-all-met
                  synthetic-event-zone-fail
                  synthetic-event-fatigue-high]
          result (engine/evaluate-match events mock-fatigue)]
      (is (= 3 (count result))))))

(deftest evaluate-match-returns-vector
  (testing "evaluate-match result is a vector not a lazy seq"
    (let [events [synthetic-event-all-met
                  synthetic-event-zone-fail]
          result (engine/evaluate-match events mock-fatigue)]
      (is (vector? result)))))
