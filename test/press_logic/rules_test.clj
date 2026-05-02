(ns press-logic.rules-test
  "Tests for EDN rule loading and condition evaluation.
   All data is synthetic — no real player information."
  (:require [clojure.test :refer [deftest testing is]]
            [press-logic.rules :as rules]))

(deftest load-rule-returns-map-with-rule-id
  (testing "load-rule returns a map with :rule/id key"
    (let [rule (rules/load-rule "rules/high-press.edn")]
      (is (map? rule))
      (is (contains? rule :rule/id))
      (is (= :press/high (:rule/id rule))))))

(deftest load-rule-throws-for-missing-file
  (testing "load-rule throws ex-info with :type :press-logic/rule-not-found"
    (is (thrown-with-msg?
         clojure.lang.ExceptionInfo
         #"Rule file not found"
         (rules/load-rule "rules/nonexistent.edn")))
    (try
      (rules/load-rule "rules/nonexistent.edn")
      (catch clojure.lang.ExceptionInfo e
        (is (= :press-logic/rule-not-found
               (:type (ex-data e))))))))

(deftest load-all-rules-returns-four-entries
  (testing "load-all-rules returns a map with 4 entries"
    (let [all-rules (rules/load-all-rules)]
      (is (map? all-rules))
      (is (= 4 (count all-rules)))
      (is (contains? all-rules :press/high))
      (is (contains? all-rules :press/mid-block))
      (is (contains? all-rules :press/rest-defence))
      (is (contains? all-rules :press/counter)))))

(deftest condition-satisfied-zone-in-set
  (testing "condition-satisfied? returns true when event zone is in allowed set"
    (let [condition {:condition/type  :zone
                     :condition/zones [:zone13 :zone14 :zone15]
                     :condition/field :event/zone}
          event     {:zone :zone14}]
      (is (true? (rules/condition-satisfied?
                  condition event nil))))))

(deftest condition-satisfied-zone-not-in-set
  (testing "condition-satisfied? returns false when zone not in set"
    (let [condition {:condition/type  :zone
                     :condition/zones [:zone13 :zone14 :zone15]
                     :condition/field :event/zone}
          event     {:zone :zone01}]
      (is (false? (rules/condition-satisfied?
                   condition event nil))))))

(deftest condition-satisfied-fatigue-below-threshold
  (testing "condition-satisfied? returns true when fatigue below threshold"
    (let [condition {:condition/type      :fatigue
                     :condition/threshold 0.7
                     :condition/field     :player/fatigue-idx}]
      (is (true? (rules/condition-satisfied?
                  condition {} 0.35))))))

(deftest condition-satisfied-fatigue-exceeds-threshold
  (testing "condition-satisfied? returns false when fatigue exceeds threshold"
    (let [condition {:condition/type      :fatigue
                     :condition/threshold 0.7
                     :condition/field     :player/fatigue-idx}]
      (is (false? (rules/condition-satisfied?
                   condition {} 0.85))))))

(deftest condition-satisfied-pressure-true
  (testing "condition-satisfied? returns true for pressure condition when matched"
    (let [condition {:condition/type  :pressure
                     :condition/value true
                     :condition/field :event/under-pressure}
          event     {:under_pressure true}]
      (is (true? (rules/condition-satisfied?
                  condition event nil))))))

(deftest condition-satisfied-turnover-window
  (testing "condition-satisfied? returns true when event within turnover window"
    (let [condition {:condition/type    :turnover-window
                     :condition/seconds 5
                     :condition/field   :event/second}
          event     {:second 3}]
      (is (true? (rules/condition-satisfied?
                  condition event nil))))))

(deftest rule-satisfied-all-conditions-met
  (testing "rule-satisfied? returns true only when ALL conditions met"
    (let [rule  {:rule/conditions
                 [{:condition/type  :zone
                   :condition/zones [:zone14]
                   :condition/field :event/zone}
                  {:condition/type  :pressure
                   :condition/value true
                   :condition/field :event/under-pressure}
                  {:condition/type      :fatigue
                   :condition/threshold 0.7
                   :condition/field     :player/fatigue-idx}]}
          event {:zone :zone14 :under_pressure true}]
      (is (true? (rules/rule-satisfied? rule event 0.3))))))

(deftest rule-satisfied-one-condition-fails
  (testing "rule-satisfied? returns false if any one condition fails"
    (let [rule  {:rule/conditions
                 [{:condition/type  :zone
                   :condition/zones [:zone14]
                   :condition/field :event/zone}
                  {:condition/type  :pressure
                   :condition/value true
                   :condition/field :event/under-pressure}
                  {:condition/type      :fatigue
                   :condition/threshold 0.7
                   :condition/field     :player/fatigue-idx}]}
          event {:zone :zone01 :under_pressure true}]
      (is (false? (rules/rule-satisfied? rule event 0.3))))))
