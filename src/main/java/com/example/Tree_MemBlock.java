package com.example;

import java.util.TreeMap;

/**
 * 基于红黑树（TreeMap）的内存块分配器
 * 使用 TreeMap 维护空闲内存块，按起始地址排序
 * 支持首次适配（First Fit）和最佳适配（Best Fit）策略
 */
public class Tree_MemBlock extends Memofy_free_CB {
    
    /**
     * 内存块结构
     */
    private static class MemoryBlock implements Comparable<MemoryBlock> {
        int startAddress;
        int size;
        boolean isFree;  // true-空闲，false-已分配
        
        public MemoryBlock(int start, int size, boolean isFree) {
            this.startAddress = start;
            this.size = size;
            this.isFree = isFree;
        }
        
        @Override
        public int compareTo(MemoryBlock other) {
            // 按起始地址比较
            return Integer.compare(this.startAddress, other.startAddress);
        }
        
        @Override
        public String toString() {
            return String.format("Block[0x%X, size=%d, %s]", 
                startAddress, size, isFree ? "FREE" : "USED");
        }
    }
    
    /**
     * 统计信息
     */
    private static class Statistics {
        int totalAllocations = 0;
        int totalFrees = 0;
        int currentAllocations = 0;
        int peakAllocations = 0;
        int totalAllocatedBytes = 0;
        int peakAllocatedBytes = 0;
        int fragmentationCount = 0;  // 碎片化次数
        
        void reset() {
            totalAllocations = 0;
            totalFrees = 0;
            currentAllocations = 0;
            peakAllocations = 0;
            totalAllocatedBytes = 0;
            peakAllocatedBytes = 0;
            fragmentationCount = 0;
        }
    }
    
    // 红黑树实现 - 存储所有内存块（按起始地址排序）
    private final TreeMap<Integer, MemoryBlock> memoryMap;
    
    // 空闲块索引 - 快速查找空闲块（按大小组织）
    private final TreeMap<Integer, MemoryBlock> freeBlocksBySize;
    
    // 统计信息
    private final Statistics statistics;
    
    // 分配策略
    public enum AllocationStrategy {
        FIRST_FIT,    // 首次适配
        BEST_FIT,     // 最佳适配
        WORST_FIT     // 最坏适配
    }
    
    private final AllocationStrategy strategy;
    
    /**
     * 构造函数
     * @param startAddr 起始地址
     * @param endAddr 结束地址
     */
    public Tree_MemBlock(int startAddr, int endAddr) {
        this(startAddr, endAddr, AllocationStrategy.BEST_FIT);
    }
    
    /**
     * 构造函数
     * @param startAddr 起始地址
     * @param endAddr 结束地址
     * @param strategy 分配策略
     */
    public Tree_MemBlock(int startAddr, int endAddr, AllocationStrategy strategy) {
        super(startAddr, endAddr);
        this.strategy = strategy;
        this.memoryMap = new TreeMap<>();
        this.freeBlocksBySize = new TreeMap<>();
        this.statistics = new Statistics();
        
        // 初始化：添加一个大的空闲块
        MemoryBlock initialFreeBlock = new MemoryBlock(startAddr, size, true);
        memoryMap.put(startAddr, initialFreeBlock);
        freeBlocksBySize.put(size, initialFreeBlock);
    }
    
    /**
     * 分配内存 - 实现父类抽象方法
     * @param size 需要分配的内存大小
     * @return 分配的内存地址，失败返回 -1
     */
    @Override
    public int allocate(int size) {
        if (size <= 0) {
            return -1;
        }
        
        MemoryBlock selectedBlock = null;
        
        // 根据策略选择合适的空闲块
        switch (strategy) {
            case FIRST_FIT:
                selectedBlock = findFirstFit(size);
                break;
            case BEST_FIT:
                selectedBlock = findBestFit(size);
                break;
            case WORST_FIT:
                selectedBlock = findWorstFit(size);
                break;
        }
        
        if (selectedBlock == null) {
            return -1;  // 没有合适的空闲块
        }
        
        // 从空闲索引中移除
        freeBlocksBySize.remove(selectedBlock.size);
        
        int allocatedAddress = selectedBlock.startAddress;
        
        // 如果块大小大于需求，分割块
        if (selectedBlock.size > size) {
            // 创建新的已分配块
            MemoryBlock allocatedBlock = new MemoryBlock(allocatedAddress, size, false);
            
            // 更新原块为剩余的空闲块
            MemoryBlock remainingBlock = new MemoryBlock(
                allocatedAddress + size, 
                selectedBlock.size - size, 
                true
            );
            
            // 更新映射
            memoryMap.remove(allocatedAddress);
            memoryMap.put(allocatedAddress, allocatedBlock);
            memoryMap.put(remainingBlock.startAddress, remainingBlock);
            
            // 将剩余块加入空闲索引
            freeBlocksBySize.put(remainingBlock.size, remainingBlock);
            
            // 检查并合并相邻空闲块
            mergeAdjacentFreeBlocks(remainingBlock);
        } else {
            // 正好匹配，标记为已分配
            selectedBlock.isFree = false;
        }
        
        // 更新统计
        statistics.totalAllocations++;
        statistics.currentAllocations++;
        statistics.totalAllocatedBytes += size;
        if (statistics.currentAllocations > statistics.peakAllocations) {
            statistics.peakAllocations = statistics.currentAllocations;
        }
        if (statistics.totalAllocatedBytes > statistics.peakAllocatedBytes) {
            statistics.peakAllocatedBytes = statistics.totalAllocatedBytes;
        }
        
        // 调用钩子方法
        onAllocation(allocatedAddress, size);
        
        return allocatedAddress;
    }
    
    /**
     * 首次适配算法
     */
    private MemoryBlock findFirstFit(int size) {
        for (MemoryBlock block : memoryMap.values()) {
            if (block.isFree && block.size >= size) {
                return block;
            }
        }
        return null;
    }
    
    /**
     * 最佳适配算法 - 找到大于等于所需大小的最小块
     */
    private MemoryBlock findBestFit(int size) {
        // ceilingEntry 返回大于等于指定键的最小键值对
        var entry = freeBlocksBySize.ceilingEntry(size);
        return (entry != null) ? entry.getValue() : null;
    }
    
    /**
     * 最坏适配算法 - 找到最大的空闲块
     */
    private MemoryBlock findWorstFit(int size) {
        var entry = freeBlocksBySize.lastEntry();
        if (entry != null && entry.getValue().size >= size) {
            return entry.getValue();
        }
        return null;
    }
    
    /**
     * 释放内存 - 实现父类抽象方法
     * @param ptr 要释放的内存地址
     */
    @Override
    public void free(int ptr) {
        if (!isInRange(ptr)) {
            return;
        }
        
        MemoryBlock block = memoryMap.get(ptr);
        if (block == null || block.isFree) {
            return;  // 无效的指针或已经释放
        }
        
        // 标记为空闲
        block.isFree = true;
        freeBlocksBySize.put(block.size, block);
        
        // 更新统计
        statistics.totalFrees++;
        statistics.currentAllocations--;
        statistics.totalAllocatedBytes -= block.size;
        
        // 合并相邻的空闲块
        mergeAdjacentFreeBlocks(block);
    }
    
    /**
     * 合并相邻的空闲块
     */
    private void mergeAdjacentFreeBlocks(MemoryBlock block) {
        // 查找前一个块
        var lowerEntry = memoryMap.lowerEntry(block.startAddress);
        if (lowerEntry != null) {
            MemoryBlock prevBlock = lowerEntry.getValue();
            if (prevBlock.isFree && 
                prevBlock.startAddress + prevBlock.size == block.startAddress) {
                // 合并到前一个块
                freeBlocksBySize.remove(prevBlock.size);
                freeBlocksBySize.remove(block.size);
                
                prevBlock.size += block.size;
                memoryMap.remove(block.startAddress);
                freeBlocksBySize.put(prevBlock.size, prevBlock);
                
                block = prevBlock;  // 继续检查下一个邻居
                statistics.fragmentationCount++;
            }
        }
        
        // 查找后一个块
        var higherEntry = memoryMap.higherEntry(block.startAddress);
        if (higherEntry != null) {
            MemoryBlock nextBlock = higherEntry.getValue();
            if (nextBlock.isFree && 
                block.startAddress + block.size == nextBlock.startAddress) {
                // 合并到下一个块
                freeBlocksBySize.remove(block.size);
                freeBlocksBySize.remove(nextBlock.size);
                
                block.size += nextBlock.size;
                memoryMap.remove(nextBlock.startAddress);
                freeBlocksBySize.put(block.size, block);
                
                statistics.fragmentationCount++;
            }
        }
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
        sb.append("=== Red-Black Tree Memory Allocator Statistics ===\n");
        sb.append(String.format("Memory Range: [0x%X, 0x%X), Size: %d bytes\n", 
            startAddr, endAddr, size));
        sb.append(String.format("Allocation Strategy: %s\n", strategy));
        sb.append(String.format("Total Allocations: %d\n", statistics.totalAllocations));
        sb.append(String.format("Total Frees: %d\n", statistics.totalFrees));
        sb.append(String.format("Current Allocations: %d\n", statistics.currentAllocations));
        sb.append(String.format("Peak Allocations: %d\n", statistics.peakAllocations));
        sb.append(String.format("Total Allocated Bytes: %d\n", statistics.totalAllocatedBytes));
        sb.append(String.format("Peak Allocated Bytes: %d\n", statistics.peakAllocatedBytes));
        sb.append(String.format("Fragmentation Merges: %d\n", statistics.fragmentationCount));
        sb.append(String.format("Free Blocks Count: %d\n", freeBlocksBySize.size()));
        sb.append("=================================================");
        return sb.toString();
    }
    
    /**
     * 打印内存布局（调试用）
     */
    public void printMemoryLayout() {
        System.out.println("Memory Layout:");
        System.out.println("==============");
        for (MemoryBlock block : memoryMap.values()) {
            System.out.println(block);
        }
        System.out.println("==============");
    }
}
