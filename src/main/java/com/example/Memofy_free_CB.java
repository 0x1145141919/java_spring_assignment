package com.example;

// 抽象类强制子类提供区间信息
public abstract class Memofy_free_CB {
    // 受保护的成员变量，子类可以访问
    protected final int startAddr;
    protected final int endAddr;
    protected final int size;  // 总大小
    
    // 构造函数强制要求传入区间参数
    protected Memofy_free_CB(int startAddr, int endAddr) {
        if (startAddr >= endAddr) {
            throw new IllegalArgumentException(
                "Start address must be less than end address"
            );
        }
        this.startAddr = startAddr;
        this.endAddr = endAddr;
        this.size = endAddr - startAddr;
    }
    
    // 抽象方法，子类必须实现具体的分配逻辑
    public abstract int allocate(int size);
    public abstract void free(int ptr);
    
    // 通用方法，所有子类都可以使用
    protected boolean isInRange(int address) {
        return address >= startAddr && address < endAddr;
    }
    
    protected int getRemainingSize() {
        return size - getAllocatedSize();
    }
    
    // 可以被子类覆盖的钩子方法
    protected void onAllocation(int ptr, int size) {
        // 默认空实现，子类可以覆盖添加日志等
    }
    
    // 通用信息方法
    public String getInfo() {
        return String.format("Memory range [0x%X, 0x%X), size: %d bytes",
            startAddr, endAddr, size);
    }
    
    // 抽象方法，子类必须实现具体的内存使用统计
    protected abstract int getAllocatedSize();
}
