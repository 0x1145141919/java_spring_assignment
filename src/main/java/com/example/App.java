package com.example;

import org.springframework.context.ApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;

import java.util.Date;
import java.util.List;
import java.util.Scanner;

/**
 * Spring 应用程序主类
 * 提供两种运行模式：测试模式和 TUI 模式
 */
public class App {
    
    public static void main(String[] args) {
        System.out.println("╔══════════════════════════════════════════════════╗");
        System.out.println("║     Spring + MyBatis Application                 ║");
        System.out.println("╚══════════════════════════════════════════════════╝\n");
        
        System.out.println("请选择运行模式:");
        System.out.println("  1. 测试模式（自动执行 CRUD 测试）");
        System.out.println("  2. TUI 模式（交互式学生管理系统）");
        System.out.print("请输入选项 (1/2): ");
        
        Scanner scanner = new Scanner(System.in);
        String choice = scanner.nextLine().trim();
        
        if ("2".equals(choice)) {
            // 启动 TUI 模式
            System.out.println("\n正在启动学生管理系统...\n");
            StudentManageTUI.main(new String[]{});
        } else {
            // 默认测试模式
            runTestMode();
        }
        
        scanner.close();
    }
    
    /**
     * 测试模式 - 自动执行 CRUD 操作
     */
    private static void runTestMode() {
        // 加载 Spring ApplicationContext 从 XML 文件
        ApplicationContext context = new ClassPathXmlApplicationContext("applicationContext.xml");
        
        // 获取 StudentMapper Bean
        StudentMapper studentMapper = context.getBean(StudentMapper.class);
        
        System.out.println("========== 1. 查询所有学生 ==========");
        List<Student> allStudents = studentMapper.selectAll();
        for (Student student : allStudents) {
            System.out.println(student);
        }
        
        System.out.println("\n========== 2. 根据ID查询学生 ==========");
        Student student = studentMapper.selectById(1);
        if (student != null) {
            System.out.println(student);
        } else {
            System.out.println("未找到ID为1的学生");
        }
        
        System.out.println("\n========== 3. 根据姓名模糊查询 ==========");
        List<Student> studentsByName = studentMapper.selectByName("张");
        for (Student s : studentsByName) {
            System.out.println(s);
        }
        
        System.out.println("\n========== 4. 插入新学生 ==========");
        Student newStudent = new Student();
        newStudent.setRollNumber(1006);
        newStudent.setName("周八");
        newStudent.setBirthDate(new Date());
        newStudent.setGender("男");
        newStudent.setGrade("A");
        newStudent.setAddress("成都市武侯区");
        
        int insertResult = studentMapper.insert(newStudent);
        System.out.println("插入结果: " + (insertResult > 0 ? "成功" : "失败"));
        System.out.println("新生成的ID: " + newStudent.getId());
        
        System.out.println("\n========== 5. 更新学生信息 ==========");
        newStudent.setName("周八（已更新）");
        newStudent.setAddress("成都市高新区");
        int updateResult = studentMapper.updateById(newStudent);
        System.out.println("更新结果: " + (updateResult > 0 ? "成功" : "失败"));
        
        System.out.println("\n========== 6. 删除学生 ==========");
        int deleteResult = studentMapper.deleteById(newStudent.getId());
        System.out.println("删除结果: " + (deleteResult > 0 ? "成功" : "失败"));
        
        System.out.println("\n========== 7. 验证删除后的数据 ==========");
        List<Student> remainingStudents = studentMapper.selectAll();
        System.out.println("剩余学生数量: " + remainingStudents.size());
        for (Student s : remainingStudents) {
            System.out.println(s);
        }
        
        System.out.println("\n测试完成！");
    }
}
