(ns press-logic.engine
  "core.logic pressing rule evaluation engine.

   Evaluates all four pressing rules against a
   sequence of StatsBomb events enriched with
   zone data (from pitch-pipe).

   Returns structured results: for each event,
   which rules fired, which conditions failed,
   and whether fatigue was the limiting factor."
  (:require [press-logic.rules :as rules]
            [taoensso.timbre :as log]))

(defn evaluate-event
  "Evaluates all loaded rules against a single event
   and fatigue map.
   Returns a map of rule-id to evaluation result."
  [all-rules event fatigue-map]
  (let [player-id (some-> (get-in event [:player :id])
                          (as-> id
                            (keyword "player"
                                     (str "p" id))))
        fatigue   (get fatigue-map player-id 1.0)]
    (into {}
          (map (fn [[rule-id rule]]
                 [rule-id
                  {:rule/id        rule-id
                   :rule/name      (:rule/name rule)
                   :event/index    (:index event)
                   :event/minute   (:minute event)
                   :event/zone     (:zone event)
                   :player/id      player-id
                   :player/fatigue fatigue
                   :result/fired?
                   (rules/rule-satisfied?
                    rule event fatigue)
                   :result/fatigue-limiting?
                   (and
                    (rules/rule-satisfied?
                     rule event 0.0)
                    (not (rules/rule-satisfied?
                          rule event fatigue)))}])
               all-rules))))

(defn evaluate-match
  "Evaluates all pressing rules across all events
   in a match.
   events      — seq of enriched events from pitch-pipe
   fatigue-map — map of player-id to fatigue-idx
                 (from temporal-squad or mock)
   Returns a vector of per-event evaluation maps."
  [events fatigue-map]
  (let [all-rules (rules/load-all-rules)]
    (log/info "Evaluating pressing rules"
              {:events (count events)
               :rules  (count all-rules)})
    (mapv #(evaluate-event all-rules % fatigue-map)
          events)))
