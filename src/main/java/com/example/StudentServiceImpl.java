package com.example;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 学生服务实现类
 * 调用 StudentMapper 完成数据库操作
 */
@Service
public class StudentServiceImpl implements StudentService {
    
    @Autowired
    private StudentMapper studentMapper;
    
    @Override
    public void insertStudent(Student student) {
        studentMapper.insert(student);
    }
    
    @Override
    public Student getStudentByRollNumber(int rollNumber) {
        // 根据学号查询学生（遍历所有学生查找匹配的学号）
        List<Student> allStudents = studentMapper.selectAll();
        for (Student student : allStudents) {
            if (student.getRollNumber() == rollNumber) {
                return student;
            }
        }
        return null;
    }
    
    @Override
    public List<Student> getAllStudents() {
        return studentMapper.selectAll();
    }
    
    @Override
    public void updateStudent(Student student) {
        studentMapper.updateById(student);
    }
    
    @Override
    public void deleteStudent(int id) {
        studentMapper.deleteById(id);
    }
    
    @Override
    public List<Student> searchStudentsByName(String name) {
        return studentMapper.selectByName(name);
    }
}
