package common;

import java.util.HashMap;
import java.util.Map;

/** Mutable key-to-value registry. Callers must coordinate concurrent access. */
public class Registry<K, V> {

    private final Map<K, V> registry = new HashMap<>();

    /** Adds a mapping, replacing any value already registered under the key. */
    public void register(K key, V value) {
        registry.put(key, value);
    }

    /** Returns the registered value, or null when absent. */
    public V get(K key) {
        return registry.get(key);
    }

    /** Reports whether the key has a mapping, including a mapping to null. */
    public boolean contains(K key) {
        return registry.containsKey(key);
    }

    /** Removes a mapping and returns its previous value, or null when absent. */
    public V unregister(K key) {
        return registry.remove(key);
    }

    /** Returns an unmodifiable shallow snapshot. Null keys or values cause NullPointerException. */
    public Map<K, V> getAll() {
        return Map.copyOf(registry);
    }

    /** Removes every mapping. */
    public void clear() {
        registry.clear();
    }

    /** Returns the number of registered keys. */
    public int size() {
        return registry.size();
    }
}