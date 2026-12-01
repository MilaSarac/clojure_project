(ns ballet-school.core-test
  (:require [midje.sweet :refer :all]
            [ballet-school.core :refer :all]))


(facts "Normalizing support labels"

       (fact "Numeric one means support is needed"
             (normalize-label 1) => "yes")

       (fact "True means support is needed"
             (normalize-label true) => "yes")

       (fact "Zero means support is not needed"
             (normalize-label 0) => "no")

       (fact "Text yes means support is needed"
             (normalize-label "yes") => "yes"))



(facts "Collecting observations about dancers"

       (fact "Detects all three difficulties"

             (collect-observations
               {:difficulties 4
                :progress 1
                :absences 5})

             => [:high-difficulties
                 :low-progress
                 :frequent-absences])


       (fact "Detects only high difficulties"

             (collect-observations
               {:difficulties 4
                :progress 4
                :absences 1})

             => [:high-difficulties])


       (fact "Returns empty observations when no thresholds are met"

             (collect-observations
               {:difficulties 1
                :progress 4
                :absences 1})

             => []))


(fact "Creates four Weka attributes"

      (.size (create-attributes)) => 4)


(fact "Creates a dataset with the correct structure"

      (let [dataset
            (create-dataset
              [{:difficulties 3
                :progress 2
                :absences 4
                :needs_support "yes"}])]

        (.numInstances dataset) => 1
        (.numAttributes dataset) => 4
        (.classIndex dataset) => 3))


(fact "Trains a J48 decision tree"

      (let [examples
            [{:difficulties 4
              :progress 1
              :absences 5
              :needs_support "yes"}

             {:difficulties 3
              :progress 2
              :absences 4
              :needs_support "yes"}

             {:difficulties 1
              :progress 5
              :absences 0
              :needs_support "no"}

             {:difficulties 2
              :progress 4
              :absences 1
              :needs_support "no"}]

            trained-model
            (train-decision-tree examples)]

        (:model trained-model) =not=> nil
        (:dataset trained-model) =not=> nil))



(fact "Predicts whether a dancer needs additional support"

      (let [examples
            [{:difficulties 4
              :progress 1
              :absences 5
              :needs_support "yes"}

             {:difficulties 3
              :progress 2
              :absences 4
              :needs_support "yes"}

             {:difficulties 1
              :progress 5
              :absences 0
              :needs_support "no"}

             {:difficulties 2
              :progress 4
              :absences 1
              :needs_support "no"}]

            trained-model
            (train-decision-tree examples)]

        (predict-support
          trained-model
          {:difficulties 4
           :progress 1
           :absences 5})

        => true))

