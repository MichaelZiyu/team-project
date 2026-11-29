package common;

import java.util.HashMap;
import java.util.Map;

public class Registry<K, V> {

    private final Map<K, V> registry = new HashMap<>();

    public void register(K key, V value) {
        registry.put(key, value);
    }

    public V get(K key) {
        return registry.get(key);
    }

    public boolean contains(K key) {
        return registry.containsKey(key);
    }

    public V unregister(K key) {
        return registry.remove(key);
    }

    public Map<K, V> getAll() {
        return Map.copyOf(registry);
    }

    public void clear() {
        registry.clear();
    }

    public int size() {
        return registry.size();
    }
}