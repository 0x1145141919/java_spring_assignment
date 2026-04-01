package com.example;

import java.util.LinkedList;
import java.util.ListIterator;

/**
 * 基于双向链表的内存块分配器
 * 使用 LinkedList 维护所有内存块
 * 支持首次适配（First Fit）和下次适配（Next Fit）策略
 */
public class LinkListMemBlock extends Memofy_free_CB {
    
    /**
     * 内存块节点
     */
    private static class MemoryNode {
        int startAddress;
        int size;
        boolean isFree;  // true-空闲，false-已分配
        MemoryNode prev;  // 前驱节点
        MemoryNode next;  // 后继节点
        
        public MemoryNode(int start, int size, boolean isFree) {
            this.startAddress = start;
            this.size = size;
            this.isFree = isFree;
            this.prev = null;
            this.next = null;
        }
        
        @Override
        public String toString() {
            return String.format("Node[0x%X, size=%d, %s]", 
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
        int fragmentationMerges = 0;  // 碎片合并次数
        long searchSteps = 0;  // 搜索步数
        
        void reset() {
            totalAllocations = 0;
            totalFrees = 0;
            currentAllocations = 0;
            peakAllocations = 0;
            totalAllocatedBytes = 0;
            peakAllocatedBytes = 0;
            fragmentationMerges = 0;
            searchSteps = 0;
        }
    }
    
    // 链表头尾指针
    private MemoryNode head;
    private MemoryNode tail;
    
    // 下次适配的搜索起点
    private MemoryNode nextFitCursor;
    
    // 统计信息
    private final Statistics statistics;
    
    // 分配策略
    public enum AllocationStrategy {
        FIRST_FIT,    // 首次适配
        NEXT_FIT      // 下次适配（循环首次适配）
    }
    
    private final AllocationStrategy strategy;
    
    /**
     * 构造函数
     * @param startAddr 起始地址
     * @param endAddr 结束地址
     */
    public LinkListMemBlock(int startAddr, int endAddr) {
        this(startAddr, endAddr, AllocationStrategy.FIRST_FIT);
    }
    
    /**
     * 构造函数
     * @param startAddr 起始地址
     * @param endAddr 结束地址
     * @param strategy 分配策略
     */
    public LinkListMemBlock(int startAddr, int endAddr, AllocationStrategy strategy) {
        super(startAddr, endAddr);
        this.strategy = strategy;
        this.statistics = new Statistics();
        
        // 初始化：创建一个大的空闲块
        MemoryNode initialNode = new MemoryNode(startAddr, size, true);
        this.head = initialNode;
        this.tail = initialNode;
        this.nextFitCursor = initialNode;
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
        
        MemoryNode selectedNode = null;
        
        // 根据策略选择合适的空闲块
        switch (strategy) {
            case FIRST_FIT:
                selectedNode = findFirstFit(size);
                break;
            case NEXT_FIT:
                selectedNode = findNextFit(size);
                break;
        }
        
        if (selectedNode == null) {
            return -1;  // 没有合适的空闲块
        }
        
        int allocatedAddress = selectedNode.startAddress;
        
        // 如果块大小大于需求，分割块
        if (selectedNode.size > size) {
            // 创建新的已分配节点
            MemoryNode allocatedNode = new MemoryNode(allocatedAddress, size, false);
            
            // 更新原节点为剩余的空闲块
            selectedNode.startAddress = allocatedAddress + size;
            selectedNode.size -= size;
            
            // 插入新节点到链表中
            insertNodeBefore(selectedNode, allocatedNode);
            
        } else {
            // 正好匹配，标记为已分配
            selectedNode.isFree = false;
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
     * 首次适配算法 - 从链表头部开始查找
     */
    private MemoryNode findFirstFit(int size) {
        long steps = 0;
        MemoryNode current = head;
        
        while (current != null) {
            steps++;
            if (current.isFree && current.size >= size) {
                statistics.searchSteps += steps;
                return current;
            }
            current = current.next;
        }
        
        statistics.searchSteps += steps;
        return null;
    }
    
    /**
     * 下次适配算法 - 从上次位置继续查找
     */
    private MemoryNode findNextFit(int size) {
        long steps = 0;
        
        // 从 cursor 位置开始查找
        MemoryNode current = nextFitCursor;
        
        // 先查找后半部分
        while (current != null) {
            steps++;
            if (current.isFree && current.size >= size) {
                nextFitCursor = current.next;  // 更新 cursor
                statistics.searchSteps += steps;
                return current;
            }
            current = current.next;
        }
        
        // 如果没找到，从头开始查找前半部分
        current = head;
        while (current != nextFitCursor) {
            steps++;
            if (current.isFree && current.size >= size) {
                nextFitCursor = current.next;  // 更新 cursor
                statistics.searchSteps += steps;
                return current;
            }
            current = current.next;
        }
        
        statistics.searchSteps += steps;
        return null;
    }
    
    /**
     * 在指定节点前插入新节点
     */
    private void insertNodeBefore(MemoryNode target, MemoryNode newNode) {
        if (target.prev == null) {
            // 插入到头部
            newNode.next = target;
            target.prev = newNode;
            head = newNode;
        } else {
            // 插入到中间
            newNode.prev = target.prev;
            newNode.next = target;
            target.prev.next = newNode;
            target.prev = newNode;
        }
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
        
        MemoryNode node = findNodeByAddress(ptr);
        if (node == null || node.isFree) {
            return;  // 无效的指针或已经释放
        }
        
        // 标记为空闲
        node.isFree = true;
        
        // 更新统计
        statistics.totalFrees++;
        statistics.currentAllocations--;
        statistics.totalAllocatedBytes -= node.size;
        
        // 合并相邻的空闲块
        mergeAdjacentFreeBlocks(node);
    }
    
    /**
     * 根据地址查找节点
     */
    private MemoryNode findNodeByAddress(int address) {
        MemoryNode current = head;
        while (current != null) {
            if (current.startAddress == address) {
                return current;
            }
            current = current.next;
        }
        return null;
    }
    
    /**
     * 合并相邻的空闲块
     */
    private void mergeAdjacentFreeBlocks(MemoryNode node) {
        // 检查并合并前一个节点
        if (node.prev != null && node.prev.isFree) {
            node.prev.size += node.size;
            removeNode(node);
            node = node.prev;  // 更新当前节点
            statistics.fragmentationMerges++;
        }
        
        // 检查并合并后一个节点
        while (node.next != null && node.next.isFree) {
            node.size += node.next.size;
            removeNode(node.next);
            statistics.fragmentationMerges++;
        }
    }
    
    /**
     * 从链表中移除节点
     */
    private void removeNode(MemoryNode node) {
        if (node.prev != null) {
            node.prev.next = node.next;
        } else {
            // 移除的是头节点
            head = node.next;
        }
        
        if (node.next != null) {
            node.next.prev = node.prev;
        } else {
            // 移除的是尾节点
            tail = node.prev;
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
        sb.append("=== Linked List Memory Allocator Statistics ===\n");
        sb.append(String.format("Memory Range: [0x%X, 0x%X), Size: %d bytes\n", 
            startAddr, endAddr, size));
        sb.append(String.format("Allocation Strategy: %s\n", strategy));
        sb.append(String.format("Total Allocations: %d\n", statistics.totalAllocations));
        sb.append(String.format("Total Frees: %d\n", statistics.totalFrees));
        sb.append(String.format("Current Allocations: %d\n", statistics.currentAllocations));
        sb.append(String.format("Peak Allocations: %d\n", statistics.peakAllocations));
        sb.append(String.format("Total Allocated Bytes: %d\n", statistics.totalAllocatedBytes));
        sb.append(String.format("Peak Allocated Bytes: %d\n", statistics.peakAllocatedBytes));
        sb.append(String.format("Fragmentation Merges: %d\n", statistics.fragmentationMerges));
        sb.append(String.format("Average Search Steps: %.2f\n", 
            statistics.totalAllocations > 0 ? 
            (double)statistics.searchSteps / statistics.totalAllocations : 0));
        sb.append("===============================================");
        return sb.toString();
    }
    
    /**
     * 打印内存布局（调试用）
     */
    public void printMemoryLayout() {
        System.out.println("Memory Layout:");
        System.out.println("==============");
        MemoryNode current = head;
        while (current != null) {
            System.out.println(current);
            current = current.next;
        }
        System.out.println("==============");
    }
}
