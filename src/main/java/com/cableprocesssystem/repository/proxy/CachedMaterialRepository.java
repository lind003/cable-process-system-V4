package com.cableprocesssystem.repository.proxy;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.cableprocesssystem.domain.entity.Material;
import com.cableprocesssystem.repository.MaterialRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.Serializable;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 物料仓储缓存代理（
 */
@Slf4j
@Component
@RequiredArgsConstructor
public abstract class CachedMaterialRepository implements MaterialRepository {

    private final MaterialRepository target;

    private final Map<String, Material> cache = new ConcurrentHashMap<>();
    private final AtomicLong hitCount = new AtomicLong(0);
    private final AtomicLong missCount = new AtomicLong(0);

    // ==================== 缓存核心方法 ====================

    private Material getOrLoad(String key, java.util.function.Function<String, Material> loader) {
        Material cached = cache.get(key);
        if (cached != null) {
            hitCount.incrementAndGet();
            log.debug("缓存命中: {}", key);
            return cached;
        }
        missCount.incrementAndGet();
        Material value = loader.apply(key);
        if (value != null) {
            cache.put(key, value);
        }
        return value;
    }

    // ==================== 需要缓存的方法（写 @Override） ====================

    @Override
    public Material findByMaterialId(String materialId) {
        if (materialId == null) return null;
        return getOrLoad(String.valueOf(materialId), k -> target.findByMaterialId(String.valueOf(k)));
    }

    @Override
    public Material selectById(Serializable id) {
        if (id == null) return null;
        return getOrLoad(String.valueOf(id), k -> target.selectById(k));
    }

    @Override
    public int insert(Material entity) {
        int result = target.insert(entity);
        if (result > 0 && entity.getMaterialId() != null) {
            cache.put(entity.getMaterialId(), entity);
        }
        return result;
    }

    @Override
    public int updateById(Material entity) {
        int result = target.updateById(entity);
        if (result > 0 && entity.getMaterialId() != null) {
            cache.put(entity.getMaterialId(), entity);
        }
        return result;
    }

    @Override
    public int deleteById(Serializable id) {
        int result = target.deleteById(id);
        if (result > 0) {
            cache.remove(String.valueOf(id));
        }
        return result;
    }

    // ==================== 其他方法直接委托（不加 @Override） ====================

    public List<Material> selectList(Wrapper<Material> queryWrapper) {
        return target.selectList(queryWrapper);
    }

    public Material selectOne(Wrapper<Material> queryWrapper) {
        return target.selectOne(queryWrapper);
    }

    public Long selectCount(Wrapper<Material> queryWrapper) {
        return target.selectCount(queryWrapper);
    }

    public List<Material> selectBatchIds(Collection<? extends Serializable> idList) {
        return target.selectBatchIds(idList);
    }

    public List<Map<String, Object>> selectMaps(Wrapper<Material> queryWrapper) {
        return target.selectMaps(queryWrapper);
    }

    public <E extends IPage<Material>> E selectPage(E page, Wrapper<Material> queryWrapper) {
        return target.selectPage(page, queryWrapper);
    }

    public <E extends IPage<Map<String, Object>>> E selectMapsPage(E page, Wrapper<Material> queryWrapper) {
        return target.selectMapsPage(page, queryWrapper);
    }

    public int deleteBatchIds(Collection<?> idList) {
        int result = target.deleteBatchIds(idList);
        if (result > 0) {
            for (Object id : idList) {
                cache.remove(String.valueOf(id));
            }
        }
        return result;
    }

    public int delete(Wrapper<Material> queryWrapper) {
        int result = target.delete(queryWrapper);
        if (result > 0) {
            cache.clear();
        }
        return result;
    }

    public int update(Material entity, Wrapper<Material> updateWrapper) {
        int result = target.update(entity, updateWrapper);
        if (result > 0) {
            cache.clear();
        }
        return result;
    }

    // ==================== 统计方法 ====================

    public void printStats() {
        long hits = hitCount.get();
        long misses = missCount.get();
        long total = hits + misses;
        double hitRate = total == 0 ? 0 : (double) hits / total * 100;
        log.info("========== 物料缓存统计 ==========");
        log.info("缓存大小: {}", cache.size());
        log.info("命中次数: {}", hits);
        log.info("未命中次数: {}", misses);
        log.info("命中率: {:.2f}%", hitRate);
        log.info("================================");
    }

    public void clearCache() {
        cache.clear();
        hitCount.set(0);
        missCount.set(0);
        log.info("物料缓存已清空");
    }
}