(ns press-logic.core
  "CLI entry point for press-logic.
   Evaluates pressing rules against a StatsBomb
   match event file with optional temporal-squad
   fatigue integration."
  (:require [press-logic.engine   :as engine]
            [press-logic.fatigue  :as fatigue]
            [press-logic.report   :as report]
            [cheshire.core        :as json]
            [clojure.java.io      :as io]
            [environ.core         :refer [env]]
            [taoensso.timbre      :as log])
  (:gen-class))

(defn load-events
  "Loads StatsBomb events from a JSON file.
   Adds :zone keyword based on location if present."
  [match-id]
  (let [data-path (or (env :statsbomb-data-path)
                      (throw (ex-info
                              "STATSBOMB_DATA_PATH not set"
                              {:type :press-logic/config-error})))
        path      (str data-path "/events/"
                       match-id ".json")]
    (json/parse-stream
     (io/reader path)
     (fn [k] (keyword k)))))

(defn- parse-args [args]
  (let [m (apply hash-map args)]
    {:match-id    (get m "--match-id")
     :valid-time  (get m "--valid-time")
     :use-fatigue (= "true" (get m "--use-fatigue"
                                 "false"))
     :format      (keyword (get m "--format" "edn"))}))

(defn run
  "Core entry point. Can be called from REPL or CLI."
  [{:keys [match-id valid-time use-fatigue format]}]
  (when-not match-id
    (throw (ex-info "match-id is required"
                    {:type :press-logic/usage-error})))
  (let [events      (load-events match-id)
        fatigue-map (if use-fatigue
                      (fatigue/with-temporal-squad [node]
                        (fatigue/squad-fatigue-at
                         node
                         (or (some-> valid-time
                                     java.time.Instant/parse
                                     java.util.Date/from)
                             (java.util.Date.))))
                      (fatigue/mock-fatigue-map))
        evaluations (engine/evaluate-match
                      events fatigue-map)
        rpt         (report/generate-report
                      events evaluations)]
    (println
     (if (= format :json)
       (json/generate-string rpt {:pretty true})
       (pr-str rpt)))))

(defn -main [& args]
  (try
    (run (parse-args args))
    (catch clojure.lang.ExceptionInfo e
      (log/error "press-logic error" (ex-data e))
      (System/exit 1))))
