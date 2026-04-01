package com.example;

import java.util.Arrays;

/**
 * 基于位图的内存分配器 - 移植自 kpoolmemmgr_HCBv2.cpp
 * 使用位图管理内存分配状态，支持连续内存空间的搜索和分配
 */
public class bitmap_plan extends Memofy_free_CB {
    
    // 位图相关常量
    private static final int U64_BITS = 64;
    private static final long U64_FULL_UNIT = 0xFFFFFFFFFFFFFFFFL;
    private static final int INVALID_CACHE = -1;
    
    // 位图数组 - 每个 bit 代表一个内存单元的使用状态
    private long[] bitmap;
    private int bitmapSizeInU64Units;  // 位图数组大小 (以 u64 为单位)
    private byte[] byteBitmapBase;     // 字节级别的位图访问
    
    // 扫描缓存 - 优化连续内存搜索
    private ScanCache scanCache;
    
    // 统计信息
    private Statistics statistics;
    
    // 内存块大小配置 (桶索引)
    private static final int SIZE_BUCKET_COUNT = 28;
    
    /**
     * 内部类：扫描缓存结构
     * 用于加速连续空闲内存的搜索
     */
    private static class ScanCache {
        int hintU64Idx = INVALID_CACHE;           // 下次搜索起始位置的提示
        int lastSuccessIdx = INVALID_CACHE;       // 上次成功分配的位置
        int largestFreeHintLen = 0;               // 最大空闲段长度 (u64 单位)
        int largestFreeHintBase = INVALID_CACHE;  // 最大空闲段起始位置
        
        void reset() {
            hintU64Idx = INVALID_CACHE;
            lastSuccessIdx = INVALID_CACHE;
            largestFreeHintLen = 0;
            largestFreeHintBase = INVALID_CACHE;
        }
    }
    
    /**
     * 内部类：统计信息
     */
    private static class Statistics {
        // 调用计数
        long callBitsScanCount = 0;
        long callBytesScanCount = 0;
        long callU64sScanCount = 0;
        long callU64sScanHigherAlignmentCount = 0;
        
        // 扫描步数统计
        long bitsScanAllStepsAccum = 0;
        long bitsScanMaxStepsInATerm = 0;
        long bytesScanAllStepsAccum = 0;
        long bytesScanMaxStepsInATerm = 0;
        long u64sScanAllStepsAccum = 0;
        long u64sScanMaxStepsInATerm = 0;
        
        // 最大空闲提示命中率
        long bitsScanLargestFreeHintHitCount = 0;
        long bitsScanLargestFreeHintMissCount = 0;
        long bytesScanLargestFreeHintHitCount = 0;
        long bytesScanLargestFreeHintMissCount = 0;
        long u64sScanLargestFreeHintHitCount = 0;
        long u64sScanLargestFreeHintMissCount = 0;
        
        // 已分配内存统计
        int allocatedBlocks = 0;
        int totalAllocatedBytes = 0;
        int peakAllocatedBytes = 0;
        
        void reset() {
            callBitsScanCount = 0;
            callBytesScanCount = 0;
            callU64sScanCount = 0;
            callU64sScanHigherAlignmentCount = 0;
            bitsScanAllStepsAccum = 0;
            bitsScanMaxStepsInATerm = 0;
            bytesScanAllStepsAccum = 0;
            bytesScanMaxStepsInATerm = 0;
            u64sScanAllStepsAccum = 0;
            u64sScanMaxStepsInATerm = 0;
            bitsScanLargestFreeHintHitCount = 0;
            bitsScanLargestFreeHintMissCount = 0;
            bytesScanLargestFreeHintHitCount = 0;
            bytesScanLargestFreeHintMissCount = 0;
            u64sScanLargestFreeHintHitCount = 0;
            u64sScanLargestFreeHintMissCount = 0;
            allocatedBlocks = 0;
            totalAllocatedBytes = 0;
            peakAllocatedBytes = 0;
        }
    }
    
    /**
     * 构造函数
     * @param startAddr 起始地址
     * @param endAddr 结束地址
     */
    public bitmap_plan(int startAddr, int endAddr) {
        super(startAddr, endAddr);
        this.scanCache = new ScanCache();
        this.statistics = new Statistics();
        initializeBitmap();
    }
    
    /**
     * 初始化位图
     * 根据内存大小计算需要的位图数组大小
     */
    private void initializeBitmap() {
        // 假设每个内存单元为 8 字节 (64 位),计算需要的 u64 数量
        int memoryUnits = size / 8;
        if (memoryUnits == 0) {
            memoryUnits = 1;
        }
        
        // 计算需要的位图数组大小 (向上取整到 64 的倍数)
        this.bitmapSizeInU64Units = (memoryUnits + U64_BITS - 1) / U64_BITS;
        if (this.bitmapSizeInU64Units == 0) {
            this.bitmapSizeInU64Units = 1;
        }
        
        // 分配位图数组
        this.bitmap = new long[bitmapSizeInU64Units];
        Arrays.fill(this.bitmap, 0L);  // 初始化为 0，表示全部空闲
        
        // 创建字节级别的访问视图
        this.byteBitmapBase = new byte[bitmapSizeInU64Units * 8];
        for (int i = 0; i < bitmapSizeInU64Units; i++) {
            long value = bitmap[i];
            for (int j = 0; j < 8; j++) {
                byteBitmapBase[i * 8 + j] = (byte) ((value >> (j * 8)) & 0xFF);
            }
        }
        
        // 重置缓存和统计
        scanCache.reset();
        statistics.reset();
    }
    
    /**
     * 获取指定位的状态
     * @param bitIndex 位的索引
     * @return true-已占用，false-空闲
     */
    private boolean bitGet(int bitIndex) {
        if (bitIndex < 0 || bitIndex >= bitmapSizeInU64Units * U64_BITS) {
            return false;
        }
        int arrayIndex = bitIndex / U64_BITS;
        int bitOffset = bitIndex % U64_BITS;
        return ((bitmap[arrayIndex] >>> bitOffset) & 1L) != 0;
    }
    
    /**
     * 设置指定位的状态
     * @param bitIndex 位的索引
     * @param value true-占用，false-空闲
     */
    private void bitSet(int bitIndex, boolean value) {
        if (bitIndex < 0 || bitIndex >= bitmapSizeInU64Units * U64_BITS) {
            return;
        }
        int arrayIndex = bitIndex / U64_BITS;
        int bitOffset = bitIndex % U64_BITS;
        if (value) {
            bitmap[arrayIndex] |= (1L << bitOffset);
        } else {
            bitmap[arrayIndex] &= ~(1L << bitOffset);
        }
    }
    
    /**
     * 检查指定范围的位是否都空闲
     * @param startBit 起始位
     * @param bitCount 位数
     * @return true-全部空闲，false-部分或全部已占用
     */
    private boolean isBitsFree(int startBit, int bitCount) {
        if (startBit < 0 || startBit + bitCount > bitmapSizeInU64Units * U64_BITS) {
            return false;
        }
        for (int i = 0; i < bitCount; i++) {
            if (bitGet(startBit + i)) {
                return false;
            }
        }
        return true;
    }
    
    /**
     * 连续可用位搜索 - 核心算法移植自 continual_avaliable_bits_search
     * @param bitCount 需要的连续位数
     * @return 起始位索引，失败返回 -1
     */
    private int continualAvailableBitsSearch(int bitCount) {
        statistics.callBitsScanCount++;
        long[] stepsWrapper = new long[1];  // 使用数组模拟引用传递
        stepsWrapper[0] = 0;
        
        if (bitCount == 0) {
            return 0;
        }
        
        final int totalBits = bitmapSizeInU64Units * U64_BITS;
        final int neededU64s = (bitCount + U64_BITS - 1) / U64_BITS;
        
        // 尝试使用最大空闲提示缓存
        if (scanCache.largestFreeHintLen >= neededU64s && 
            scanCache.largestFreeHintBase != INVALID_CACHE) {
            int baseBit = scanCache.largestFreeHintBase * U64_BITS;
            if (isBitsFree(baseBit, bitCount)) {
                scanCache.lastSuccessIdx = scanCache.largestFreeHintBase;
                int next = scanCache.largestFreeHintBase + neededU64s;
                scanCache.hintU64Idx = (next < bitmapSizeInU64Units) ? next : INVALID_CACHE;
                scanCache.largestFreeHintLen = 0;
                scanCache.largestFreeHintBase = INVALID_CACHE;
                statistics.bitsScanLargestFreeHintHitCount++;
                statistics.bitsScanAllStepsAccum += stepsWrapper[0];
                updateMaxSteps(stepsWrapper[0], true);
                return baseBit;
            } else {
                scanCache.largestFreeHintLen = 0;
                scanCache.largestFreeHintBase = INVALID_CACHE;
                statistics.bitsScanLargestFreeHintMissCount++;
            }
        }
        
        // 确定搜索起始位置
        int startBit = 0;
        if (scanCache.hintU64Idx != INVALID_CACHE && 
            scanCache.hintU64Idx < bitmapSizeInU64Units) {
            startBit = scanCache.hintU64Idx * U64_BITS;
        } else {
            scanCache.hintU64Idx = INVALID_CACHE;
        }
        
        // 执行范围搜索
        int result = scanRangeForBits(startBit, totalBits, bitCount, stepsWrapper);
        if (result != -1) {
            return result;
        }
        
        // 如果从 hint 开始没找到，从头开始搜索
        if (startBit != 0) {
            result = scanRangeForBits(0, startBit, bitCount, stepsWrapper);
            if (result != -1) {
                return result;
            }
        }
        
        // 搜索失败，清理缓存
        if (scanCache.largestFreeHintLen == 0) {
            scanCache.largestFreeHintBase = INVALID_CACHE;
        }
        scanCache.hintU64Idx = INVALID_CACHE;
        statistics.bitsScanAllStepsAccum += stepsWrapper[0];
        updateMaxSteps(stepsWrapper[0], false);
        
        return -1;
    }
    
    /**
     * 在指定范围内搜索连续的空闲位
     * @param rangeStart 范围起始
     * @param rangeEnd 范围结束
     * @param bitCount 需要的位数
     * @param stepsWrapper 扫描步数包装器 (数组 [0])
     * @return 起始位索引，失败返回 -1
     */
    private int scanRangeForBits(int rangeStart, int rangeEnd, int bitCount, long[] stepsWrapper) {
        if (rangeStart >= rangeEnd) {
            return -1;
        }
        
        int segBaseBitIdx = rangeStart;
        boolean segValue = bitGet(rangeStart);
        int segLength = 1;
        stepsWrapper[0] = 1;
        
        for (int currentBitIdx = rangeStart + 1; currentBitIdx < rangeEnd; currentBitIdx++) {
            stepsWrapper[0]++;
            
            // 优化：每 64 位批量检查
            if ((currentBitIdx & 0x3F) == 0) {
                int arrayIdx = currentBitIdx / U64_BITS;
                if (segValue) {
                    if (bitmap[arrayIdx] == U64_FULL_UNIT) {
                        segLength += U64_BITS;
                        stepsWrapper[0] += U64_BITS - 1;
                        currentBitIdx += U64_BITS - 1;
                        continue;
                    }
                } else {
                    if (bitmap[arrayIdx] == 0L) {
                        segLength += U64_BITS;
                        stepsWrapper[0] += U64_BITS - 1;
                        if (segLength >= bitCount) {
                            int resultBaseBitIdx = segBaseBitIdx;
                            cacheAllocationResult(resultBaseBitIdx, bitCount);
                            statistics.bitsScanAllStepsAccum += stepsWrapper[0];
                            updateMaxSteps(stepsWrapper[0], true);
                            return resultBaseBitIdx;
                        }
                        currentBitIdx += U64_BITS - 1;
                        continue;
                    }
                }
            }
            
            boolean newBitValue = bitGet(currentBitIdx);
            if (segValue == newBitValue) {
                segLength++;
                if (!segValue && segLength >= bitCount) {
                    int resultBaseBitIdx = segBaseBitIdx;
                    cacheAllocationResult(resultBaseBitIdx, bitCount);
                    statistics.bitsScanAllStepsAccum += stepsWrapper[0];
                    updateMaxSteps(stepsWrapper[0], true);
                    return resultBaseBitIdx;
                }
            } else {
                if (!segValue) {
                    int segU64Len = segLength / U64_BITS;
                    if (segU64Len > scanCache.largestFreeHintLen) {
                        scanCache.largestFreeHintLen = segU64Len;
                        scanCache.largestFreeHintBase = segBaseBitIdx / U64_BITS;
                    }
                }
                segBaseBitIdx = currentBitIdx;
                segValue = newBitValue;
                segLength = 1;
            }
        }
        
        // 检查最后一段
        if (!segValue && segLength >= bitCount) {
            int resultBaseBitIdx = segBaseBitIdx;
            cacheAllocationResult(resultBaseBitIdx, bitCount);
            statistics.bitsScanAllStepsAccum += stepsWrapper[0];
            updateMaxSteps(stepsWrapper[0], true);
            return resultBaseBitIdx;
        }
        
        if (!segValue) {
            int segU64Len = segLength / U64_BITS;
            if (segU64Len > scanCache.largestFreeHintLen) {
                scanCache.largestFreeHintLen = segU64Len;
                scanCache.largestFreeHintBase = segBaseBitIdx / U64_BITS;
            }
        }
        
        return -1;
    }
    
    /**
     * 更新最大步数统计
     */
    private void updateMaxSteps(long steps, boolean success) {
        if (steps > statistics.bitsScanMaxStepsInATerm) {
            statistics.bitsScanMaxStepsInATerm = steps;
        }
    }
    
    /**
     * 缓存分配结果，更新扫描提示
     */
    private void cacheAllocationResult(int baseBitIdx, int bitCount) {
        scanCache.lastSuccessIdx = baseBitIdx / U64_BITS;
        int neededU64s = (bitCount + U64_BITS - 1) / U64_BITS;
        int next = scanCache.lastSuccessIdx + neededU64s;
        scanCache.hintU64Idx = (next < bitmapSizeInU64Units) ? next : INVALID_CACHE;
        scanCache.largestFreeHintLen = 0;
        scanCache.largestFreeHintBase = INVALID_CACHE;
    }
    
    /**
     * 分配内存 - 实现父类抽象方法
     * @param size 需要分配的内存大小 (字节)
     * @return 分配的内存地址偏移量，失败返回 -1
     */
    @Override
    public int allocate(int size) {
        if (size <= 0) {
            return -1;
        }
        
        // 将字节大小转换为需要的位数
        // 假设 1 bit 代表 8 字节的内存单元
        int requiredUnits = (size + 7) / 8;
        
        // 搜索连续的空闲位
        int startBit = continualAvailableBitsSearch(requiredUnits);
        if (startBit == -1) {
            return -1;  // 没有足够的连续空间
        }
        
        // 标记位图为已占用
        for (int i = 0; i < requiredUnits; i++) {
            bitSet(startBit + i, true);
        }
        
        // 计算实际分配的内存地址
        int allocatedAddress = startAddr + (startBit * 8);
        
        // 更新统计信息
        statistics.allocatedBlocks++;
        statistics.totalAllocatedBytes += size;
        if (statistics.totalAllocatedBytes > statistics.peakAllocatedBytes) {
            statistics.peakAllocatedBytes = statistics.totalAllocatedBytes;
        }
        
        // 调用钩子方法
        onAllocation(allocatedAddress, size);
        
        return allocatedAddress;
    }
    
    /**
     * 释放内存 - 实现父类抽象方法
     * @param ptr 要释放的内存地址
     */
    @Override
    public void free(int ptr) {
        if (!isInRange(ptr)) {
            return;  // 地址不在管理范围内
        }
        
        // 计算对应的位图索引
        int offset = ptr - startAddr;
        int startBit = offset / 8;
        
        // 这里简化处理，实际应该跟踪每个分配块的大小
        // 需要额外的数据结构来记录分配信息
        // 暂时将对应的位清零
        for (int i = 0; i < 8; i++) {  // 假设释放 8 个单元 (64 字节)
            if (startBit + i < bitmapSizeInU64Units * U64_BITS) {
                bitSet(startBit + i, false);
            }
        }
        
        // 更新统计
        if (statistics.allocatedBlocks > 0) {
            statistics.allocatedBlocks--;
        }
        
        // 清除缓存提示，下次搜索从头开始
        scanCache.hintU64Idx = INVALID_CACHE;
    }
    
    /**
     * 获取已分配的内存大小 - 实现父类抽象方法
     * @return 已分配的总字节数
     */
    @Override
    protected int getAllocatedSize() {
        return statistics.totalAllocatedBytes;
    }
    
    /**
     * 获取统计信息字符串
     */
    public String getStatisticsInfo() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== Bitmap Memory Allocator Statistics ===\n");
        sb.append(String.format("Memory Range: [%d, %d), Size: %d bytes\n", 
            startAddr, endAddr, size));
        sb.append(String.format("Bitmap Size: %d u64 units (%d bits)\n", 
            bitmapSizeInU64Units, bitmapSizeInU64Units * U64_BITS));
        sb.append(String.format("Allocated Blocks: %d\n", statistics.allocatedBlocks));
        sb.append(String.format("Total Allocated: %d bytes\n", statistics.totalAllocatedBytes));
        sb.append(String.format("Peak Allocated: %d bytes\n", statistics.peakAllocatedBytes));
        sb.append(String.format("Bit Scans: %d calls, %d total steps, %d max steps\n", 
            statistics.callBitsScanCount, 
            statistics.bitsScanAllStepsAccum, 
            statistics.bitsScanMaxStepsInATerm));
        sb.append(String.format("Largest Free Hint - Hits: %d, Misses: %d\n", 
            statistics.bitsScanLargestFreeHintHitCount, 
            statistics.bitsScanLargestFreeHintMissCount));
        sb.append("==========================================");
        return sb.toString();
    }
    
    /**
     * 获取剩余可用内存大小
     */
    @Override
    protected int getRemainingSize() {
        return size - getAllocatedSize();
    }
}
