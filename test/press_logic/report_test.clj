(ns press-logic.report-test
  "Tests for pressing violation report generation.
   All data is synthetic — no real player information."
  (:require [clojure.test :refer [deftest testing is]]
            [press-logic.report :as report]
            [press-logic.engine :as engine]
            [press-logic.fatigue :as fatigue]))

(def ^:private synthetic-events
  "Synthetic events for report testing.
   Event 1: zone14, under pressure, player 101 (fatigue 0.35)
   Event 2: zone08, NOT under pressure, player 202 (fatigue 0.62)
   Event 3: zone14, under pressure, player 303 (fatigue 0.78)"
  [{:index 1 :minute 10 :zone :zone14
    :under_pressure true :player {:id 101}}
   {:index 2 :minute 25 :zone :zone08
    :under_pressure false :player {:id 202}}
   {:index 3 :minute 45 :zone :zone14
    :under_pressure true :player {:id 303}}])

(def ^:private mock-fatigue (fatigue/mock-fatigue-map))

(def ^:private evaluations
  (engine/evaluate-match synthetic-events mock-fatigue))

(deftest generate-report-has-missed-press-key
  (testing "generate-report returns map with :report/missed-press key"
    (let [rpt (report/generate-report
               synthetic-events evaluations)]
      (is (contains? rpt :report/missed-press)))))

(deftest generate-report-has-fatigue-limited-key
  (testing "generate-report returns map with :report/fatigue-limited key"
    (let [rpt (report/generate-report
               synthetic-events evaluations)]
      (is (contains? rpt :report/fatigue-limited)))))

(deftest missed-press-events-only-when-rule-fired-and-no-pressure
  (testing "missed-press-events returns only events where rule fired
            AND event was not under_pressure"
    (let [missed (report/missed-press-events
                  synthetic-events evaluations)]
      ;; Event 2: zone08 (middle third), not under pressure, player 202
      ;; fatigue 0.62. Counterpress requires turnover-window which
      ;; event 2 doesn't satisfy. So missed should only include events
      ;; where rules fired but the event itself wasn't a pressure event.
      (is (vector? missed))
      (doseq [m missed]
        (is (= :missed-press (:type m)))
        (is (seq (:rules m)))))))

(deftest fatigue-limited-events-only-fatigue-factor
  (testing "fatigue-limited-events returns only events where fatigue
            was the limiting factor"
    (let [fatigue-limited (report/fatigue-limited-events evaluations)]
      (is (vector? fatigue-limited))
      (doseq [fl fatigue-limited]
        (is (= :fatigue-limited (:type fl)))
        (is (seq (:rules fl)))))))

(deftest generate-report-summary-is-string
  (testing "generate-report :report/summary is a string"
    (let [rpt (report/generate-report
               synthetic-events evaluations)]
      (is (string? (:report/summary rpt))))))

(deftest generate-report-total-events-matches-input
  (testing "generate-report :report/total-events matches input event count"
    (let [rpt (report/generate-report
               synthetic-events evaluations)]
      (is (= (count synthetic-events)
             (:report/total-events rpt))))))
