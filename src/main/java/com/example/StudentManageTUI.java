package com.example;

import org.springframework.context.ApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Scanner;

/**
 * 学生管理系统 - TUI 界面
 * 基于命令行的学生 CRUD 操作系统
 */
public class StudentManageTUI {
    
    private static StudentService studentService;
    private static Scanner scanner = new Scanner(System.in);
    private static SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
    
    public static void main(String[] args) {
        // 加载 Spring 上下文
        ApplicationContext context = new ClassPathXmlApplicationContext("applicationContext.xml");
        studentService = context.getBean(StudentService.class);
        
        // 显示欢迎信息
        printWelcome();
        
        // 主循环
        boolean running = true;
        while (running) {
            System.out.print("\n请输入命令码: ");
            String input = scanner.nextLine().trim();
            
            try {
                int command = Integer.parseInt(input);
                running = executeCommand(command);
            } catch (NumberFormatException e) {
                System.out.println("❌ 错误：请输入有效的数字命令码！");
            }
        }
        
        System.out.println("\n感谢使用学生管理系统，再见！👋");
        scanner.close();
    }
    
    /**
     * 执行命令
     * @param command 命令码
     * @return 是否继续运行
     */
    private static boolean executeCommand(int command) {
        switch (command) {
            case 1:
                printHelpMenu();
                return true;
            case 2:
                clearScreen();
                return true;
            case 3:
                addStudent();
                return true;
            case 4:
                viewAllStudents();
                return true;
            case 5:
                searchStudent();
                return true;
            case 6:
                updateStudent();
                return true;
            case 7:
                deleteStudent();
                return true;
            case 8:
                return false;
            default:
                System.out.println("❌ 错误：无效的命令码！请输入 1-8 之间的数字。");
                return true;
        }
    }
    
    /**
     * 打印欢迎信息
     */
    private static void printWelcome() {
        System.out.println("╔══════════════════════════════════════════════════════════╗");
        System.out.println("║           学 生 管 理 系 统 - Student Manager            ║");
        System.out.println("║              MyBatis + Spring + MariaDB                  ║");
        System.out.println("╚══════════════════════════════════════════════════════════╝");
        printHelpMenu();
    }
    
    /**
     * 打印帮助菜单
     */
    private static void printHelpMenu() {
        System.out.println("\n┌─────────────────────────────────────────────────────────┐");
        System.out.println("│                    命 令 列 表                           │");
        System.out.println("├─────────────────────────────────────────────────────────┤");
        System.out.println("│  1. 打印帮助菜单                                         │");
        System.out.println("│  2. 清屏                                                 │");
        System.out.println("│  3. 增加学生                                             │");
        System.out.println("│  4. 查看所有学生                                         │");
        System.out.println("│  5. 根据ID/姓名查询学生                                  │");
        System.out.println("│  6. 根据ID更新学生信息                                   │");
        System.out.println("│  7. 根据ID/姓名删除学生                                  │");
        System.out.println("│  8. 退出系统                                             │");
        System.out.println("└─────────────────────────────────────────────────────────┘");
    }
    
    /**
     * 清屏
     */
    private static void clearScreen() {
        System.out.print("\033[H\033[2J");
        System.out.flush();
        printWelcome();
    }
    
    /**
     * 增加学生
     */
    private static void addStudent() {
        System.out.println("\n━━━ 增加新学生 ━━━");
        
        try {
            System.out.print("请输入学号: ");
            int rollNumber = Integer.parseInt(scanner.nextLine().trim());
            
            System.out.print("请输入姓名: ");
            String name = scanner.nextLine().trim();
            
            System.out.print("请输入出生日期 (yyyy-MM-dd): ");
            String birthDateStr = scanner.nextLine().trim();
            Date birthDate = dateFormat.parse(birthDateStr);
            
            System.out.print("请输入性别 (男/女): ");
            String gender = scanner.nextLine().trim();
            
            System.out.print("请输入成绩 (A/B/C/D): ");
            String grade = scanner.nextLine().trim();
            
            System.out.print("请输入家庭地址: ");
            String address = scanner.nextLine().trim();
            
            Student student = new Student();
            student.setRollNumber(rollNumber);
            student.setName(name);
            student.setBirthDate(birthDate);
            student.setGender(gender);
            student.setGrade(grade);
            student.setAddress(address);
            
            studentService.insertStudent(student);
            System.out.println("✅ 学生添加成功！ID: " + student.getId());
            
        } catch (Exception e) {
            System.out.println("❌ 添加失败: " + e.getMessage());
        }
    }
    
    /**
     * 查看所有学生
     */
    private static void viewAllStudents() {
        System.out.println("\n━━━ 所有学生列表 ━━━");
        
        List<Student> students = studentService.getAllStudents();
        
        if (students.isEmpty()) {
            System.out.println("暂无学生数据。");
            return;
        }
        
        printStudentTable(students);
        System.out.println("\n共 " + students.size() + " 名学生。");
    }
    
    /**
     * 查询学生（子 shell）
     */
    private static void searchStudent() {
        System.out.println("\n━━━ 查询学生 ━━━");
        System.out.println("请选择查询方式:");
        System.out.println("  1. 根据 ID 查询");
        System.out.println("  2. 根据姓名模糊查询");
        System.out.print("请输入选项: ");
        
        String option = scanner.nextLine().trim();
        
        if ("1".equals(option)) {
            searchById();
        } else if ("2".equals(option)) {
            searchByName();
        } else {
            System.out.println("❌ 无效选项！");
        }
    }
    
    /**
     * 根据 ID 查询
     */
    private static void searchById() {
        try {
            System.out.print("请输入学生 ID: ");
            int id = Integer.parseInt(scanner.nextLine().trim());
            
            Student student = studentService.getStudentByRollNumber(id);
            // 注意：这里应该用 selectById，但当前接口没有提供
            // 临时使用遍历方式
            
            List<Student> allStudents = studentService.getAllStudents();
            Student found = null;
            for (Student s : allStudents) {
                if (s.getId() == id) {
                    found = s;
                    break;
                }
            }
            
            if (found != null) {
                System.out.println("\n找到学生:");
                printStudentDetail(found);
            } else {
                System.out.println("❌ 未找到 ID 为 " + id + " 的学生。");
            }
        } catch (Exception e) {
            System.out.println("❌ 查询失败: " + e.getMessage());
        }
    }
    
    /**
     * 根据姓名查询
     */
    private static void searchByName() {
        System.out.print("请输入姓名（支持模糊匹配）: ");
        String name = scanner.nextLine().trim();
        
        List<Student> students = studentService.searchStudentsByName(name);
        
        if (students.isEmpty()) {
            System.out.println("❌ 未找到姓名为 \"" + name + "\" 的学生。");
        } else {
            System.out.println("\n找到 " + students.size() + " 名学生:");
            printStudentTable(students);
        }
    }
    
    /**
     * 更新学生信息（子 shell）
     */
    private static void updateStudent() {
        System.out.println("\n━━━ 更新学生信息 ━━━");
        
        try {
            System.out.print("请输入要更新的学生 ID: ");
            int id = Integer.parseInt(scanner.nextLine().trim());
            
            // 查找学生
            List<Student> allStudents = studentService.getAllStudents();
            Student student = null;
            for (Student s : allStudents) {
                if (s.getId() == id) {
                    student = s;
                    break;
                }
            }
            
            if (student == null) {
                System.out.println("❌ 未找到 ID 为 " + id + " 的学生。");
                return;
            }
            
            System.out.println("当前学生信息:");
            printStudentDetail(student);
            System.out.println("\n请直接输入新值（留空则保持不变）:");
            
            System.out.print("学号 [" + student.getRollNumber() + "]: ");
            String rollNumberInput = scanner.nextLine().trim();
            if (!rollNumberInput.isEmpty()) {
                student.setRollNumber(Integer.parseInt(rollNumberInput));
            }
            
            System.out.print("姓名 [" + student.getName() + "]: ");
            String nameInput = scanner.nextLine().trim();
            if (!nameInput.isEmpty()) {
                student.setName(nameInput);
            }
            
            System.out.print("出生日期 [" + dateFormat.format(student.getBirthDate()) + "]: ");
            String birthDateInput = scanner.nextLine().trim();
            if (!birthDateInput.isEmpty()) {
                student.setBirthDate(dateFormat.parse(birthDateInput));
            }
            
            System.out.print("性别 [" + student.getGender() + "]: ");
            String genderInput = scanner.nextLine().trim();
            if (!genderInput.isEmpty()) {
                student.setGender(genderInput);
            }
            
            System.out.print("成绩 [" + student.getGrade() + "]: ");
            String gradeInput = scanner.nextLine().trim();
            if (!gradeInput.isEmpty()) {
                student.setGrade(gradeInput);
            }
            
            System.out.print("地址 [" + student.getAddress() + "]: ");
            String addressInput = scanner.nextLine().trim();
            if (!addressInput.isEmpty()) {
                student.setAddress(addressInput);
            }
            
            studentService.updateStudent(student);
            System.out.println("✅ 学生信息更新成功！");
            
        } catch (Exception e) {
            System.out.println("❌ 更新失败: " + e.getMessage());
        }
    }
    
    /**
     * 删除学生
     */
    private static void deleteStudent() {
        System.out.println("\n━━━ 删除学生 ━━━");
        System.out.println("请选择删除方式:");
        System.out.println("  1. 根据 ID 删除");
        System.out.println("  2. 根据姓名删除");
        System.out.print("请输入选项: ");
        
        String option = scanner.nextLine().trim();
        
        if ("1".equals(option)) {
            deleteById();
        } else if ("2".equals(option)) {
            deleteByName();
        } else {
            System.out.println("❌ 无效选项！");
        }
    }
    
    /**
     * 根据 ID 删除
     */
    private static void deleteById() {
        try {
            System.out.print("请输入学生 ID: ");
            int id = Integer.parseInt(scanner.nextLine().trim());
            
            System.out.print("确认删除 ID 为 " + id + " 的学生？(y/n): ");
            String confirm = scanner.nextLine().trim().toLowerCase();
            
            if ("y".equals(confirm) || "yes".equals(confirm)) {
                studentService.deleteStudent(id);
                System.out.println("✅ 删除成功！");
            } else {
                System.out.println("已取消删除。");
            }
        } catch (Exception e) {
            System.out.println("❌ 删除失败: " + e.getMessage());
        }
    }
    
    /**
     * 根据姓名删除
     */
    private static void deleteByName() {
        System.out.print("请输入学生姓名: ");
        String name = scanner.nextLine().trim();
        
        List<Student> students = studentService.searchStudentsByName(name);
        
        if (students.isEmpty()) {
            System.out.println("❌ 未找到姓名为 \"" + name + "\" 的学生。");
            return;
        }
        
        System.out.println("找到以下学生:");
        printStudentTable(students);
        
        System.out.print("\n请输入要删除的学生 ID: ");
        try {
            int id = Integer.parseInt(scanner.nextLine().trim());
            
            // 验证 ID 是否在列表中
            boolean valid = false;
            for (Student s : students) {
                if (s.getId() == id) {
                    valid = true;
                    break;
                }
            }
            
            if (!valid) {
                System.out.println("❌ ID 不在上述列表中！");
                return;
            }
            
            System.out.print("确认删除 ID 为 " + id + " 的学生？(y/n): ");
            String confirm = scanner.nextLine().trim().toLowerCase();
            
            if ("y".equals(confirm) || "yes".equals(confirm)) {
                studentService.deleteStudent(id);
                System.out.println("✅ 删除成功！");
            } else {
                System.out.println("已取消删除。");
            }
        } catch (Exception e) {
            System.out.println("❌ 删除失败: " + e.getMessage());
        }
    }
    
    /**
     * 打印学生表格
     */
    private static void printStudentTable(List<Student> students) {
        System.out.println("\n┌──────┬────────┬──────────┬────────────┬──────┬──────┬────────────────┐");
        System.out.println("│ ID   │ 学号   │ 姓名     │ 出生日期   │ 性别 │ 成绩 │ 地址           │");
        System.out.println("├──────┼────────┼──────────┼────────────┼──────┼──────┼────────────────┤");
        
        for (Student s : students) {
            String birthDateStr = s.getBirthDate() != null ? dateFormat.format(s.getBirthDate()) : "N/A";
            System.out.printf("│ %-4d │ %-6d │ %-8s │ %-10s │ %-4s │ %-4s │ %-14s │%n",
                s.getId(),
                s.getRollNumber(),
                truncateString(s.getName(), 8),
                birthDateStr,
                truncateString(s.getGender(), 4),
                truncateString(s.getGrade(), 4),
                truncateString(s.getAddress(), 14)
            );
        }
        
        System.out.println("└──────┴────────┴──────────┴────────────┴──────┴──────┴────────────────┘");
    }
    
    /**
     * 打印学生详细信息
     */
    private static void printStudentDetail(Student student) {
        System.out.println("┌─────────────────────────────────┐");
        System.out.println("│ 学生详细信息                     │");
        System.out.println("├─────────────────────────────────┤");
        System.out.println("│ ID:       " + student.getId());
        System.out.println("│ 学号:     " + student.getRollNumber());
        System.out.println("│ 姓名:     " + student.getName());
        System.out.println("│ 出生日期: " + (student.getBirthDate() != null ? dateFormat.format(student.getBirthDate()) : "N/A"));
        System.out.println("│ 性别:     " + student.getGender());
        System.out.println("│ 成绩:     " + student.getGrade());
        System.out.println("│ 地址:     " + student.getAddress());
        System.out.println("└─────────────────────────────────┘");
    }
    
    /**
     * 截断字符串
     */
    private static String truncateString(String str, int maxLength) {
        if (str == null) {
            return "";
        }
        if (str.length() <= maxLength) {
            return str;
        }
        return str.substring(0, maxLength - 2) + "..";
    }
}
