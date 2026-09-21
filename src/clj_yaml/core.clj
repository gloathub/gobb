(ns clj-yaml.core
  (:require [gobb.clj-yaml :as impl]))

;; Gloat links YAMLScript's minimal loader for this namespace. These definitions
;; provide the complete interface while compiling Gobb and user programs. The
;; private implementation installs the same Vars into the linked namespace at
;; runtime.
(def parse-string impl/parse-string)
(def parse-stream impl/parse-stream)
(def generate-string impl/generate-string)
(def generate-stream impl/generate-stream)
