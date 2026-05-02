(ns press-logic.report
  "Generates pressing violation reports from engine
   evaluation results.

   Two report types:
   1. Missed press — conditions met but press not
      triggered in the event data
   2. Fatigue-limited — press conditions met tactically
      but player fatigue prevented execution

   This is the analytical output that connects
   tactical analysis to physical readiness —
   the gap the STATSWING mechanical execution
   research identifies."
  (:require [taoensso.timbre :as log]))

(defn missed-press-events
  "Returns events where pressing conditions were met
   (rule fired) but the event type was not a pressure
   event — i.e. the press should have happened
   but didn't."
  [events evaluations]
  (let [event-map (into {} (map #(vector (:index %) %)
                                events))]
    (->> evaluations
         (filter (fn [eval-map]
                   (some (fn [[_ result]]
                           (:result/fired? result))
                         eval-map)))
         (filter (fn [eval-map]
                   (let [idx  (-> eval-map vals first
                                  :event/index)
                         evt  (get event-map idx)]
                     (not (:under_pressure evt)))))
         (mapv (fn [eval-map]
                 {:type    :missed-press
                  :minute  (-> eval-map vals first
                               :event/minute)
                  :zone    (-> eval-map vals first
                               :event/zone)
                  :rules   (keep (fn [[id r]]
                                   (when (:result/fired? r)
                                     id))
                                 eval-map)})))))

(defn fatigue-limited-events
  "Returns events where pressing conditions were met
   tactically but fatigue prevented execution.
   These are the moments where physical readiness
   was the limiting factor — not tactical awareness."
  [evaluations]
  (->> evaluations
       (filter (fn [eval-map]
                 (some (fn [[_ result]]
                         (:result/fatigue-limiting? result))
                       eval-map)))
       (mapv (fn [eval-map]
               {:type    :fatigue-limited
                :minute  (-> eval-map vals first
                             :event/minute)
                :zone    (-> eval-map vals first
                             :event/zone)
                :player  (-> eval-map vals first
                             :player/id)
                :fatigue (-> eval-map vals first
                             :player/fatigue)
                :rules   (keep (fn [[id r]]
                                 (when (:result/fatigue-limiting? r)
                                   id))
                               eval-map)}))))

(defn generate-report
  "Generates a full pressing violation report.
   Returns a map with :report/missed-press and
   :report/fatigue-limited keys, each containing a
   vector of violation events.
   Also includes summary statistics."
  [events evaluations]
  (let [missed  (missed-press-events events evaluations)
        fatigue (fatigue-limited-events evaluations)]
    (log/info "Report generated"
              {:missed-press    (count missed)
               :fatigue-limited (count fatigue)})
    {:report/missed-press      missed
     :report/fatigue-limited   fatigue
     :report/total-events      (count events)
     :report/missed-count      (count missed)
     :report/fatigue-count     (count fatigue)
     :report/summary
     (str (count missed)
          " missed press opportunities. "
          (count fatigue)
          " fatigue-limited. "
          (count events)
          " total events evaluated.")}))
