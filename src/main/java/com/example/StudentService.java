package com.example;

import java.util.List;

/**
 * 学生服务接口
 * 定义学生管理的业务逻辑方法
 */
public interface StudentService {
    
    /**
     * 插入学生
     * @param student 学生对象
     */
    void insertStudent(Student student);
    
    /**
     * 根据学号查询学生
     * @param rollNumber 学号
     * @return 学生对象，未找到返回 null
     */
    Student getStudentByRollNumber(int rollNumber);
    
    /**
     * 查询所有学生
     * @return 学生列表
     */
    List<Student> getAllStudents();
    
    /**
     * 更新学生信息
     * @param student 学生对象
     */
    void updateStudent(Student student);
    
    /**
     * 根据ID删除学生
     * @param id 学生ID
     */
    void deleteStudent(int id);
    
    /**
     * 根据姓名模糊查询学生
     * @param name 学生姓名
     * @return 学生列表
     */
    List<Student> searchStudentsByName(String name);
}
