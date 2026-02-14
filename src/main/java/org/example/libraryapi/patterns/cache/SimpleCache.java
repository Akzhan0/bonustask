package org.example.libraryapi.patterns.cache;

import java.util.HashMap;
import java.util.Map;

public class SimpleCache {

    private static SimpleCache instance;
    private final Map<String, Object> cache;

    private SimpleCache() {
        cache = new HashMap<>();
    }

    public static synchronized SimpleCache getInstance() {
        if (instance == null) {
            instance = new SimpleCache();
        }
        return instance;
    }

    public void put(String key, Object value) {
        cache.put(key, value);
    }

    public Object get(String key) {
        return cache.get(key);
    }

    public boolean contains(String key) {
        return cache.containsKey(key);
    }

    public void remove(String key) {
        cache.remove(key);
    }

    public void clear() {
        cache.clear();
    }
}

