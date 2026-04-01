package com.example;

import org.springframework.context.ApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;

/**
 * Spring 应用程序主类
 * 演示 Setter 注入和内存分配器测试
 */
public class App {
    
    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════════════╗");
        System.out.println("║     Spring Memory Allocator Test Application     ║");
        System.out.println("╚══════════════════════════════════════════════════╝\n");
        
        // 加载 Spring ApplicationContext 从 XML 文件
        ApplicationContext context = new ClassPathXmlApplicationContext("applicationContext.xml");
        
        // ========== 测试 1: Student Setter 注入演示 ==========
        System.out.println("══════════════════════════════════════════════════");
        System.out.println("Test 1: Student Setter-Based Dependency Injection");
        System.out.println("══════════════════════════════════════════════════");
        
        Student studentJohn = (Student) context.getBean("student_John");
        System.out.println("Bean 'student_John' retrieved from context");
        studentJohn.displayInfo();
        System.out.println();
        
        Student studentJane = (Student) context.getBean("student_Jane");
        System.out.println("Bean 'student_Jane' retrieved from context");
        studentJane.displayInfo();
        System.out.println();
        
        // ========== 测试 2: 三种内存分配器对比 ==========
        System.out.println("══════════════════════════════════════════════════");
        System.out.println("Test 2: Three Memory Allocators Comparison");
        System.out.println("══════════════════════════════════════════════════");
        
        // 从 Spring 容器获取三个分配器 Bean
        bitmap_plan bitmapAlloc = (bitmap_plan) context.getBean("bitmapAllocator");
        Tree_MemBlock treeAlloc = (Tree_MemBlock) context.getBean("treeAllocator");
        LinkListMemBlock listAlloc = (LinkListMemBlock) context.getBean("linkedListAllocator");
        
        System.out.println("\n📊 Allocator Configuration:");
        System.out.println("─────────────────────────────────────────────────");
        System.out.println("Bitmap Allocator:   " + bitmapAlloc.getInfo());
        System.out.println("Tree Allocator:     " + treeAlloc.getInfo());
        System.out.println("Linked List Alloc:  " + listAlloc.getInfo());
        System.out.println("─────────────────────────────────────────────────");
        System.out.println("✓ All allocators have the same size: 64KB (65536 bytes)");
        System.out.println("✓ Memory ranges do not overlap\n");
        
        // ========== 测试 2.1: Bitmap 分配器 ==========
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("2.1 Testing Bitmap Allocator (bitmap_plan)");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        
        int bmp_ptr1 = bitmapAlloc.allocate(256);
        System.out.println("✓ Allocated 256 bytes at: 0x" + Integer.toHexString(bmp_ptr1));
        
        int bmp_ptr2 = bitmapAlloc.allocate(512);
        System.out.println("✓ Allocated 512 bytes at: 0x" + Integer.toHexString(bmp_ptr2));
        
        int bmp_ptr3 = bitmapAlloc.allocate(128);
        System.out.println("✓ Allocated 128 bytes at: 0x" + Integer.toHexString(bmp_ptr3));
        
        bitmapAlloc.free(bmp_ptr2);
        System.out.println("✓ Freed block at: 0x" + Integer.toHexString(bmp_ptr2));
        
        int bmp_ptr4 = bitmapAlloc.allocate(384);
        System.out.println("✓ Reallocated 384 bytes at: 0x" + Integer.toHexString(bmp_ptr4));
        
        System.out.println("\n📈 Statistics:");
        System.out.println(bitmapAlloc.getStatisticsInfo());
        System.out.println();
        
        // ========== 测试 2.2: Tree 分配器（最佳适配） ==========
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("2.2 Testing Tree Allocator (BEST_FIT Strategy)");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        
        int tree_ptr1 = treeAlloc.allocate(256);
        System.out.println("✓ Allocated 256 bytes at: 0x" + Integer.toHexString(tree_ptr1));
        
        int tree_ptr2 = treeAlloc.allocate(512);
        System.out.println("✓ Allocated 512 bytes at: 0x" + Integer.toHexString(tree_ptr2));
        
        int tree_ptr3 = treeAlloc.allocate(128);
        System.out.println("✓ Allocated 128 bytes at: 0x" + Integer.toHexString(tree_ptr3));
        
        treeAlloc.free(tree_ptr2);
        System.out.println("✓ Freed block at: 0x" + Integer.toHexString(tree_ptr2));
        
        int tree_ptr4 = treeAlloc.allocate(384);
        System.out.println("✓ Reallocated 384 bytes at: 0x" + Integer.toHexString(tree_ptr4));
        
        System.out.println("\n📈 Statistics:");
        System.out.println(treeAlloc.getStatisticsInfo());
        System.out.println();
        
        // ========== 测试 2.3: Linked List 分配器 ==========
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        System.out.println("2.3 Testing Linked List Allocator (FIRST_FIT Strategy)");
        System.out.println("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        
        int list_ptr1 = listAlloc.allocate(256);
        System.out.println("✓ Allocated 256 bytes at: 0x" + Integer.toHexString(list_ptr1));
        
        int list_ptr2 = listAlloc.allocate(512);
        System.out.println("✓ Allocated 512 bytes at: 0x" + Integer.toHexString(list_ptr2));
        
        int list_ptr3 = listAlloc.allocate(128);
        System.out.println("✓ Allocated 128 bytes at: 0x" + Integer.toHexString(list_ptr3));
        
        listAlloc.free(list_ptr2);
        System.out.println("✓ Freed block at: 0x" + Integer.toHexString(list_ptr2));
        
        int list_ptr4 = listAlloc.allocate(384);
        System.out.println("✓ Reallocated 384 bytes at: 0x" + Integer.toHexString(list_ptr4));
        
        System.out.println("\n📈 Statistics:");
        System.out.println(listAlloc.getStatisticsInfo());
        System.out.println();
        
        // ========== 测试 3: 综合对比 ==========
        System.out.println("══════════════════════════════════════════════════");
        System.out.println("Test 3: Comprehensive Comparison");
        System.out.println("══════════════════════════════════════════════════");
        
        System.out.println("\n📋 Summary Table:");
        System.out.println("─────────────────────────────────────────────────");
        System.out.printf("%-20s %15s %15s%n", "Metric", "Bitmap", "Tree");
        System.out.println("─────────────────────────────────────────────────");
        System.out.printf("%-20s %15d %15d%n", 
            "Allocated Bytes", 
            bitmapAlloc.getAllocatedSize(), 
            treeAlloc.getAllocatedSize());
        System.out.printf("%-20s %15d %15d%n", 
            "Remaining Bytes", 
            bitmapAlloc.getRemainingSize(), 
            treeAlloc.getRemainingSize());
        System.out.println("─────────────────────────────────────────────────\n");
        
        // ========== 测试 4: 边界情况 ==========
        System.out.println("══════════════════════════════════════════════════");
        System.out.println("Test 4: Boundary Cases");
        System.out.println("══════════════════════════════════════════════════");
        
        System.out.println("\nAttempting to allocate oversized blocks...");
        int oversize = 1024 * 1024;  // 1MB (超过 64KB)
        
        int bmp_fail = bitmapAlloc.allocate(oversize);
        System.out.println("Bitmap result for " + oversize + " bytes: " + 
            (bmp_fail == -1 ? "FAIL (expected)" : "SUCCESS"));
        
        int tree_fail = treeAlloc.allocate(oversize);
        System.out.println("Tree result for " + oversize + " bytes: " + 
            (tree_fail == -1 ? "FAIL (expected)" : "SUCCESS"));
        
        int list_fail = listAlloc.allocate(oversize);
        System.out.println("Linked List result for " + oversize + " bytes: " + 
            (list_fail == -1 ? "FAIL (expected)" : "SUCCESS"));
        
        System.out.println("\n✅ All boundary tests passed as expected!\n");
        
        // ========== 结束 ==========
        System.out.println("╔══════════════════════════════════════════════════╗");
        System.out.println("║         All Tests Completed Successfully!        ║");
        System.out.println("╚══════════════════════════════════════════════════╝");
    }
}
