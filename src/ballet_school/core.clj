(ns ballet-school.core
      (:require [next.jdbc :as jdbc])
      (:import [java.util ArrayList]
               [weka.core Attribute DenseInstance Instances]
               [weka.classifiers.trees J48]))

  ;;povezivanje sa bazom

  (def db-spec
       {:dbtype "mysql"
        :dbname "ballet_school"
        :host "localhost"
        :port 3308
        :user "root"
        :password ""})


  (defn get-datasource []
        (jdbc/get-datasource db-spec))


  ;;ucitavanje podataka

  (defn load-dancers [datasource]

        (jdbc/execute!
          datasource
          ["SELECT d.id,
            d.name,
            a.difficulties,
            a.progress,
            a.absences
     FROM dancers d
     LEFT JOIN assessments a
       ON a.dancer_id = d.id
       AND a.assessment_date = (
         SELECT MAX(a2.assessment_date)
         FROM assessments a2
         WHERE a2.dancer_id = d.id
       )
     ORDER BY d.id"]))


  ;;normalizacija rezultata

  (defn normalize-label [value]

        (if (or (= value 1)
                (= value true)
                (= (str value) "1")
                (= (.toLowerCase (str value)) "yes")
                (= (.toLowerCase (str value)) "da"))

          "yes"
          "no"))


  ;;ucitavanje pod. za treniranje

  (defn load-training-examples [datasource]

        (mapv
          (fn [example]
            (assoc example
              :needs_support
              (normalize-label (:needs_support example))))

          (jdbc/execute!
            datasource
            ["SELECT a.difficulties,
            a.progress,
            a.absences,
            te.needs_support
     FROM training_examples te
     JOIN assessments a
       ON te.assessment_id = a.id"])))


  ;;analiza poteskoca

  (defn collect-observations [dancer]

        (cond-> []

                (>= (or (:difficulties dancer) 0) 3)
                (conj :high-difficulties)

                (<= (or (:progress dancer) 0) 2)
                (conj :low-progress)

                (>= (or (:absences dancer) 0) 3)
                (conj :frequent-absences)))


  ;;kreiranje atributa za weka

  (defn create-attributes []

        (let [attributes (ArrayList.)
              class-values (doto (ArrayList.)
                             (.add "no")
                             (.add "yes"))]

          (.add attributes (Attribute. "difficulties"))
          (.add attributes (Attribute. "progress"))
          (.add attributes (Attribute. "absences"))
          (.add attributes
                (Attribute. "needs_support" class-values))

          attributes))


  ;;kreiranje instance za treniranje

  (defn training-instance [dataset example]

        (let [instance (DenseInstance. 4)]

          (.setDataset instance dataset)

          (.setValue instance 0
                     (double (or (:difficulties example) 0)))

          (.setValue instance 1
                     (double (or (:progress example) 0)))

          (.setValue instance 2
                     (double (or (:absences example) 0)))

          (.setValue instance 3
                     (:needs_support example))

          instance))


  ;;kreiranje skupa pod.

  (defn create-dataset [examples]

        (let [dataset
              (Instances. "BalletSupport"
                          (create-attributes)
                          (count examples))]

          (.setClassIndex dataset 3)

          (doseq [example examples]
            (.add dataset
                  (training-instance dataset example)))

          dataset))


  ;;treniranje J48 modela

  (defn train-decision-tree [examples]

        (when (empty? examples)
          (throw (ex-info "Training examples are empty." {})))

        (let [dataset (create-dataset examples)
              model (J48.)]

          (.buildClassifier model dataset)

          {:model model
           :dataset dataset}))


  ;;kreiranje instance za predvidjanje

  (defn prediction-instance [dataset dancer]

        (let [instance (DenseInstance. 4)]

          (.setDataset instance dataset)

          (.setValue instance 0
                     (double (or (:difficulties dancer) 0)))

          (.setValue instance 1
                     (double (or (:progress dancer) 0)))

          (.setValue instance 2
                     (double (or (:absences dancer) 0)))

          (.setMissing instance 3)

          instance))


  ;;predvidjanje potrebe za dodatnom podrskom

  (defn predict-support [{:keys [model dataset]} dancer]

        (let [instance (prediction-instance dataset dancer)
              prediction (.classifyInstance model instance)
              class-name (.value
                           (.classAttribute dataset)
                           (int prediction))]

          (= class-name "yes")))


  ;;analiza svih balerina

  (defn analyze-dancers [dancers training-examples]

        (when (empty? training-examples)
          (throw (ex-info "Training examples are empty." {})))

        (let [trained-model
              (train-decision-tree training-examples)]

          (mapv
            (fn [dancer]

              (assoc dancer
                :observations (collect-observations dancer)
                :needs-support?
                (predict-support trained-model dancer)))

            dancers)))


  ;;generisanje izvestaja

  (defn generate-support-report [results]

        (let [students-needing-support
              (filter :needs-support? results)]

          (println "\nBALLET SCHOOL - SUPPORT REPORT")
          (println "--------------------------------")

          (if (empty? students-needing-support)

            (println "No students currently need additional support.")

            (doseq [dancer students-needing-support]

              (println "\nStudent:" (:name dancer))
              (println "Difficulties:" (:difficulties dancer))
              (println "Progress:" (:progress dancer))
              (println "Absences:" (:absences dancer))
              (println "Observations:" (:observations dancer))
              (println "Additional support is recommended.")))

          results))


  ;;pokretanje analize

  (defn run-analysis []

        (let [datasource (get-datasource)
              dancers (load-dancers datasource)
              training-examples
              (load-training-examples datasource)

              results
              (analyze-dancers dancers training-examples)]

          (generate-support-report results)))


  (defn -main [& args]

        (println "Starting Ballet School analysis...")

        (run-analysis))

