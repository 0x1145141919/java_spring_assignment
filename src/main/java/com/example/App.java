package com.example;

import org.springframework.context.ApplicationContext;
import org.springframework.context.support.ClassPathXmlApplicationContext;

/**
 * Spring Setter 注入演示 - 主程序类
 */
public class App {
    
    public static void main(String[] args) {
        // 加载 Spring ApplicationContext 从 XML 文件
        ApplicationContext context = new ClassPathXmlApplicationContext("applicationContext.xml");
        
        // 从容器中获取 Student bean
        Student student = (Student) context.getBean("student");
        
        // 调用 displayInfo 方法输出学生信息
        student.displayInfo();
    }
}
