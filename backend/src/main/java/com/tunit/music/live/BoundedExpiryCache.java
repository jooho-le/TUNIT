package com.tunit.music.live;
import java.time.Clock;
import java.util.*;
public final class BoundedExpiryCache<K,V> {
    private record Value<V>(V value,long expires) {}
    private final LinkedHashMap<K,Value<V>> values=new LinkedHashMap<>(16,.75f,true);
    private final Clock clock;private final int capacity;
    public BoundedExpiryCache(Clock clock,int capacity){this.clock=clock;this.capacity=capacity;}
    public synchronized V get(K key){var v=values.get(key);if(v==null)return null;if(v.expires<=clock.millis()){values.remove(key);return null;}return v.value;}
    public synchronized void put(K key,V value,long ttlMs){values.entrySet().removeIf(e->e.getValue().expires<=clock.millis());values.remove(key);while(values.size()>=capacity)values.remove(values.keySet().iterator().next());values.put(key,new Value<>(value,clock.millis()+ttlMs));}
    public synchronized void clear(){values.clear();}
    public synchronized int size(){values.entrySet().removeIf(e->e.getValue().expires<=clock.millis());return values.size();}
}
