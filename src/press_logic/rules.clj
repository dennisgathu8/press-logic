(ns press-logic.rules
  "Loads EDN pressing rules and compiles them to
   core.logic relations.

   The EDN files in resources/rules/ are the source
   of truth. A coach can modify them without touching
   Clojure code. This namespace reads those files and
   produces executable relations.

   Security note: EDN rule files must be loaded from
   the classpath only — never from user-supplied paths
   in a web context. See SECURITY.md."
  (:require [clojure.java.io :as io]
            [clojure.edn :as edn]))

(defn load-rule
  "Loads a single EDN rule file from the classpath.
   filename — e.g. 'rules/high-press.edn'
   Returns the rule map."
  [filename]
  (if-let [resource (io/resource filename)]
    (edn/read-string (slurp resource))
    (throw (ex-info "Rule file not found on classpath"
                    {:type     :press-logic/rule-not-found
                     :filename filename}))))

(defn load-all-rules
  "Loads all four pressing rules from the classpath.
   Returns a map of rule-id to rule map."
  []
  (let [rule-files ["rules/high-press.edn"
                    "rules/mid-block-press.edn"
                    "rules/rest-defence-press.edn"
                    "rules/counterpress.edn"]]
    (into {}
          (map (fn [f]
                 (let [rule (load-rule f)]
                   [(:rule/id rule) rule]))
               rule-files))))

(defn condition-satisfied?
  "Evaluates a single rule condition against an event
   and a player fatigue map.
   Returns true if the condition is satisfied."
  [condition event fatigue-idx]
  (case (:condition/type condition)
    :zone
    (contains? (set (:condition/zones condition))
               (:zone event))
    :pressure
    (= (:under_pressure event)
       (:condition/value condition))
    :fatigue
    (< (or fatigue-idx 1.0)
       (:condition/threshold condition))
    :turnover-window
    (< (:second event 999)
       (:condition/seconds condition))
    false))

(defn rule-satisfied?
  "Evaluates all conditions in a rule against an event
   and player fatigue index.
   Returns true only if ALL conditions are satisfied —
   rules are conjunctive."
  [rule event fatigue-idx]
  (every? #(condition-satisfied? % event fatigue-idx)
          (:rule/conditions rule)))
