(ns gobb.build-smoke
  (:require [clj-yaml.core :as yaml]))

(defn -main [& _]
  (let [value (yaml/parse-stream
               (java.io.StringReader. "value: 42\n"))]
    (println (str "gobb-smoke:" (:value value)))))
