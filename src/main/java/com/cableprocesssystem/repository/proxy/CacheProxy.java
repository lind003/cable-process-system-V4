package com.cableprocesssystem.repository.proxy;

import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;


//通用缓存代理基类
//为Repository提供通用的缓存功能
@Slf4j
public abstract class CacheProxy<K,V> {

    //缓存容器
    protected final Map<K, V> cache = new ConcurrentHashMap<>();

    //缓存命中次数
    protected final AtomicLong hitCount = new AtomicLong(0);

    //缓存未命中次数
    protected final AtomicLong missCount = new AtomicLong(0);

    //从缓存获取数据，如果不存在就通过加载函数获取
    protected V getOrLoad(K key,Function<K,V> loader){
        //先从缓存获取
        V cached = cache.get(key);
        if(cached != null){
            hitCount.incrementAndGet();
            log.debug("缓存命中：key={}",key);
            return cached;
        }

        //缓存未命中
        missCount.incrementAndGet();
        V value = loader.apply(key);

        if(value != null){
            cache.put(key, value);
            log.debug("缓存加载key={}",key);
        }
        return value;
    }

    //放入缓存
    protected void put(K key, V value) {
        if (key != null && value != null) {
            cache.put(key, value);
            log.debug("缓存更新: key={}", key);
        }
    }

    //从缓存移除
    protected void remove(K key) {
        if (key != null) {
            cache.remove(key);
            log.debug("缓存移除: key={}", key);
        }
    }

    //清空缓存
    public void clearCache() {
        cache.clear();
        hitCount.set(0);
        missCount.set(0);
        log.info("缓存已清空");
    }

    //获取缓存统计信息
    public CacheStats getCacheStats() {
        long hits = hitCount.get();
        long misses = missCount.get();
        long total = hits + misses;
        double hitRate = total == 0 ? 0 : (double) hits / total;

        return new CacheStats(hits, misses, cache.size(), hitRate);
    }

    //打印缓存统计
    public void printStats() {
        CacheStats stats = getCacheStats();
        log.info("========== 缓存统计 ==========");
        log.info("缓存大小: {}", stats.cacheSize);
        log.info("命中次数: {}", stats.hitCount);
        log.info("未命中次数: {}", stats.missCount);
        log.info("命中率: {:.2f}%", stats.hitRate * 100);
        log.info("==============================");
    }

    //缓存统计信息
    public record CacheStats(long hitCount, long missCount, int cacheSize, double hitRate) {}
}
