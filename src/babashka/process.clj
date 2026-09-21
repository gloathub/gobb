(ns babashka.process
  (:require [gobb.process :as impl]))

;; Gloat links YAMLScript's minimal loader for this namespace. These definitions
;; provide Gobb's complete interface to the compiler. The private implementation
;; installs the same Vars into the linked namespace at runtime.
(def tokenize impl/tokenize)
(def ^:dynamic *defaults* impl/*defaults*)
(def processes impl/processes)
(def normalize-options impl/normalize-options)
(def parse-args impl/parse-args)
(def process* impl/process*)
(def process impl/process)
(def pb impl/pb)
(def start impl/start)
(def pipeline impl/pipeline)
(def check impl/check)
(def sh impl/sh)
(def shell impl/shell)
(def process-unquote impl/process-unquote)
(def format-argument impl/format-argument)

(defmacro $ [& arguments]
  (let [options? (map? (first arguments))
        options (when options? (first arguments))
        command (mapv impl/format-argument
                      (if options?
                        (rest arguments)
                        arguments))]
    (if options?
      (list 'babashka.process/process options command)
      (list 'babashka.process/process command))))

(def destroy impl/destroy)
(def destroy-tree impl/destroy-tree)
(def alive? impl/alive?)
(def exec impl/exec)
