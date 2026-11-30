package com.cableprocesssystem.repository.proxy;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.cableprocesssystem.domain.entity.BatchRecord;
import com.cableprocesssystem.repository.BatchRecordRepository;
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
 * 批次记录仓储缓存代理（简化版）
 *
 * @author Zhang Yulin
 */
@Slf4j
@Component
@RequiredArgsConstructor
public abstract class CachedBatchRecordRepository implements BatchRecordRepository {

    private final BatchRecordRepository target;

    private final Map<String, BatchRecord> cache = new ConcurrentHashMap<>();
    private final AtomicLong hitCount = new AtomicLong(0);
    private final AtomicLong missCount = new AtomicLong(0);

    // ==================== 缓存核心方法 ====================

    private BatchRecord getOrLoad(String key, java.util.function.Function<String, BatchRecord> loader) {
        BatchRecord cached = cache.get(key);
        if (cached != null) {
            hitCount.incrementAndGet();
            log.debug("缓存命中: {}", key);
            return cached;
        }
        missCount.incrementAndGet();
        BatchRecord value = loader.apply(key);
        if (value != null) {
            cache.put(key, value);
        }
        return value;
    }

    // ==================== 需要缓存的方法（写 @Override） ====================

    @Override
    public BatchRecord findByBatchNo(String batchNo) {
        if (batchNo == null || batchNo.isEmpty()) return null;
        return getOrLoad(batchNo, target::findByBatchNo);
    }

    @Override
    public boolean existsByBatchNo(String batchNo) {
        return findByBatchNo(batchNo) != null;
    }

    @Override
    public List<BatchRecord> findByMaterialId(String materialId) {
        return target.findByMaterialId(materialId);
    }

    @Override
    public int insert(BatchRecord entity) {
        int result = target.insert(entity);
        if (result > 0 && entity.getBatchNo() != null) {
            cache.put(entity.getBatchNo(), entity);
        }
        return result;
    }

    @Override
    public int updateById(BatchRecord entity) {
        int result = target.updateById(entity);
        if (result > 0 && entity.getBatchNo() != null) {
            cache.put(entity.getBatchNo(), entity);
        }
        return result;
    }

    // ==================== 其他方法直接委托（不加 @Override） ====================

    public BatchRecord selectById(Serializable id) {
        return target.selectById(id);
    }

    public List<BatchRecord> selectList(Wrapper<BatchRecord> queryWrapper) {
        return target.selectList(queryWrapper);
    }

    public BatchRecord selectOne(Wrapper<BatchRecord> queryWrapper) {
        return target.selectOne(queryWrapper);
    }

    public Long selectCount(Wrapper<BatchRecord> queryWrapper) {
        return target.selectCount(queryWrapper);
    }

    public List<BatchRecord> selectBatchIds(Collection<? extends Serializable> idList) {
        return target.selectBatchIds(idList);
    }

    public List<Map<String, Object>> selectMaps(Wrapper<BatchRecord> queryWrapper) {
        return target.selectMaps(queryWrapper);
    }

    public <E extends IPage<BatchRecord>> E selectPage(E page, Wrapper<BatchRecord> queryWrapper) {
        return target.selectPage(page, queryWrapper);
    }

    public <E extends IPage<Map<String, Object>>> E selectMapsPage(E page, Wrapper<BatchRecord> queryWrapper) {
        return target.selectMapsPage(page, queryWrapper);
    }

    public int deleteById(Serializable id) {
        BatchRecord record = target.selectById(id);
        int result = target.deleteById(id);
        if (result > 0 && record != null && record.getBatchNo() != null) {
            cache.remove(record.getBatchNo());
        }
        return result;
    }

    public int deleteBatchIds(Collection<?> idList) {
        List<BatchRecord> records = target.selectBatchIds((Collection<? extends Serializable>) idList);
        int result = target.deleteBatchIds(idList);
        if (result > 0) {
            for (BatchRecord record : records) {
                if (record != null && record.getBatchNo() != null) {
                    cache.remove(record.getBatchNo());
                }
            }
        }
        return result;
    }

    public int delete(Wrapper<BatchRecord> queryWrapper) {
        int result = target.delete(queryWrapper);
        if (result > 0) {
            cache.clear();
        }
        return result;
    }

    public int update(BatchRecord entity, Wrapper<BatchRecord> updateWrapper) {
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
        log.info("========== 批次缓存统计 ==========");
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
        log.info("批次缓存已清空");
    }
}