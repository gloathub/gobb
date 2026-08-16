(ns gobb.deps
  "Gobb's runtime dependency facade."
  (:require [babashka.fs :as fs]
            [gobb.project :as project]
            [grenadine.require-deps :as required]))

(defonce ^:private basis (atom {}))

(defonce ^:private required-state
  (atom {:coordinates {} :namespaces {}}))

(defn current-basis [] @basis)

(defn add-libs
  ([libs] (add-libs libs nil))
  ([libs opts]
   (let [deps-map (cond-> {:deps libs}
                    (:local-repo opts)
                    (assoc :mvn/local-repo (:local-repo opts))

                    (:repos opts)
                    (assoc :mvn/repos (:repos opts)))]
     (project/add-deps! deps-map)
     (swap! basis merge libs)
     nil)))

(defn add-lib
  ([lib coordinate] (add-lib lib coordinate nil))
  ([lib coordinate opts]
   (add-libs {lib coordinate} opts)))

(defn add-deps
  ([deps-map] (add-deps deps-map nil))
  ([deps-map opts]
   (project/add-deps!
    (cond-> deps-map
      (:local-repo opts)
      (assoc :mvn/local-repo (:local-repo opts))

      (:repos opts)
      (assoc :mvn/repos (:repos opts))))
   (swap! basis merge (or (:deps deps-map) {}))
   nil))

(defn sync-deps
  ([] (sync-deps "deps.edn" nil))
  ([path] (sync-deps path nil))
  ([path opts]
   (add-deps (read-string (slurp path)) opts)))

(defn- required-host
  []
  {:home-dir #(str (fs/home))
   :file-exists? fs/regular-file?
   :mkdirs! #(do (fs/create-dirs %) nil)
   :delete! #(do (fs/delete-if-exists %) nil)
   :read-text slurp
   :download! project/try-download!
   :atomic-move!
   #(do (fs/move %1 %2 {:replace-existing true}) nil)})

(defn- read-first-form
  [source]
  (binding [*read-eval* false]
    (read-string source)))

(defn- loaded-namespace
  [identity]
  (get-in @required-state [:coordinates identity]))

(defn- load-required!
  [coordinate namespace-symbol load!]
  (let [identity (:identity coordinate)
        loaded-coordinate (get-in @required-state
                                  [:namespaces namespace-symbol])]
    (cond
      (= identity (:identity loaded-coordinate)) namespace-symbol
      loaded-coordinate
      (required/namespace-conflict! namespace-symbol loaded-coordinate coordinate)
      :else
      (do
        (load!)
        (swap! required-state
               (fn [state]
                 (-> state
                     (assoc-in [:coordinates identity] namespace-symbol)
                     (assoc-in [:namespaces namespace-symbol] coordinate))))
        namespace-symbol))))

(defn prepare-required!
  "Internal hook used by clojurestar.deps/require-deps."
  [coordinate options]
  (or
   (loaded-namespace (:identity coordinate))
   (case (:provider coordinate)
     :mvn
     (load-required!
      coordinate (:namespace coordinate)
      #(do
         (add-deps
          (cond-> {:deps {(:lib coordinate)
                          {:mvn/version (:version coordinate)}}}
            (:mvn/local-repo options)
            (assoc :mvn/local-repo (:mvn/local-repo options))))
         (require (:namespace coordinate))))

     :gist
     (let [{:keys [path source]}
           (required/acquire-gist! (required-host) options coordinate)
           namespace-symbol
           (required/gist-namespace coordinate (read-first-form source))]
       (load-required! coordinate namespace-symbol
                       #(let [caller (ns-name *ns*)]
                          (try
                            (load-file path)
                            (finally (in-ns caller)))))))))
