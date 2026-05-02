(defproject press-logic "0.1.0-SNAPSHOT"
  :description "Tactical pressing rules as auditable data — core.logic evaluation with fatigue-aware pressing via XTDB"
  :url "https://github.com/dennisgathu8/press-logic"
  :license {:name "MIT"}
  :dependencies [[org.clojure/clojure "1.12.0"]
                 [org.clojure/core.logic "1.0.1"]
                 [com.xtdb/xtdb-core "1.24.4"]
                 [com.xtdb/xtdb-rocksdb "1.24.4"]
                 [cheshire "5.13.0"]
                 [com.taoensso/timbre "6.5.0"]
                 [environ "1.2.0"]]
  :plugins [[lein-environ "1.2.0"]]
  :main press-logic.core
  :repl-options {:host "127.0.0.1"}
  :profiles
  {:dev {:dependencies [[org.clojure/test.check "1.1.1"]]
         :source-paths ["dev"]
         :resource-paths ["test/resources"]
         :env {:temporal-squad-xtdb-path
               "./xtdb-data"
               :statsbomb-data-path
               "$HOME/data/statsbomb-open-data/data"}}
   :uberjar {:aot :all
             :omit-source true}})
