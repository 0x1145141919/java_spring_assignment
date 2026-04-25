package com.example;

import java.io.Serializable;
import java.util.Date;

/**
 * 学生信息表实体类
 * @date 2026-04-25
 */
public class Student implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /**
     * 主键ID
     */
    private Integer id;
    
    /**
     * 学号/准考证号
     */
    private Integer rollNumber;
    
    /**
     * 学生姓名
     */
    private String name;
    
    /**
     * 出生日期
     */
    private Date birthDate;
    
    /**
     * 性别
     */
    private String gender;
    
    /**
     * 成绩
     */
    private String grade;
    
    /**
     * 家庭地址
     */
    private String address;
    
    
    // 无参构造方法
    public Student() {
    }
    
    // 全参构造方法
    public Student(Integer id, Integer rollNumber, String name, Date birthDate, 
                   String gender, String grade, String address, Date createdAt, Date updatedAt) {
        this.id = id;
        this.rollNumber = rollNumber;
        this.name = name;
        this.birthDate = birthDate;
        this.gender = gender;
        this.grade = grade;
        this.address = address;
    }
    
    // Getter 和 Setter 方法
    public Integer getId() {
        return id;
    }
    
    public void setId(Integer id) {
        this.id = id;
    }
    
    public Integer getRollNumber() {
        return rollNumber;
    }
    
    public void setRollNumber(Integer rollNumber) {
        this.rollNumber = rollNumber;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public Date getBirthDate() {
        return birthDate;
    }
    
    public void setBirthDate(Date birthDate) {
        this.birthDate = birthDate;
    }
    
    public String getGender() {
        return gender;
    }
    
    public void setGender(String gender) {
        this.gender = gender;
    }
    
    public String getGrade() {
        return grade;
    }
    
    public void setGrade(String grade) {
        this.grade = grade;
    }
    
    public String getAddress() {
        return address;
    }
    
    public void setAddress(String address) {
        this.address = address;
    }
    

    
    @Override
    public String toString() {
        return "Student{" +
                "id=" + id +
                ", rollNumber=" + rollNumber +
                ", name='" + name + '\'' +
                ", birthDate=" + birthDate +
                ", gender='" + gender + '\'' +
                ", grade='" + grade + '\'' +
                ", address='" + address + '\'' +
                '}';
    }
}
