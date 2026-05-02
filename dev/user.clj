(ns user
  "Development namespace for REPL-driven workflow.
   Provides convenience functions for loading rules,
   running evaluations, and inspecting results."
  (:require [press-logic.core    :as core]
            [press-logic.rules   :as rules]
            [press-logic.engine  :as engine]
            [press-logic.fatigue :as fatigue]
            [press-logic.report  :as report]))

(comment
  ;; Load all pressing rules
  (def all-rules (rules/load-all-rules))
  (keys all-rules)
  ;; => (:press/high :press/mid-block :press/rest-defence :press/counter)

  ;; Inspect a single rule
  (rules/load-rule "rules/high-press.edn")

  ;; Use mock fatigue map for standalone demo
  (fatigue/mock-fatigue-map)

  ;; Evaluate a synthetic event against all rules
  (let [event       {:index 1
                     :minute 23
                     :zone :zone14
                     :under_pressure true
                     :player {:id 101}}
        fatigue-map (fatigue/mock-fatigue-map)]
    (engine/evaluate-event all-rules event fatigue-map))

  ;; Generate a report from synthetic data
  (let [events [{:index 1 :minute 10 :zone :zone14
                 :under_pressure true :player {:id 101}}
                {:index 2 :minute 15 :zone :zone08
                 :under_pressure false :player {:id 202}}]
        fatigue-map (fatigue/mock-fatigue-map)
        evals (engine/evaluate-match events fatigue-map)]
    (report/generate-report events evals)))
