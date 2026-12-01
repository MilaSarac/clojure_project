(defproject ballet-school "0.1.0-SNAPSHOT"
  :description "Ballet School - student support prediction system"

  :dependencies [[org.clojure/clojure "1.12.0"]
                 [com.github.seancorfield/next.jdbc "1.3.939"]
                 [com.mysql/mysql-connector-j "9.3.0"]
                 [nz.ac.waikato.cms.weka/weka-stable "3.8.6"]]

  :main ballet-school.core

  :plugins [[lein-midje "3.2.1"]]

  :profiles {:dev
             {:dependencies [[midje "1.10.10"]]}}

  :aliases {"test" ["midje"]})
