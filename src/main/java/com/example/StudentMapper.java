package com.example;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * Student对象的增删查改接口，对接mybatis的接口文件
 */
@Mapper
public interface StudentMapper {
    
    /**
     * 根据ID查询学生
     * @param id 学生ID
     * @return 学生对象
     */
    Student selectById(Integer id);
    
    /**
     * 查询所有学生
     * @return 学生列表
     */
    List<Student> selectAll();
    
    /**
     * 根据姓名模糊查询学生
     * @param name 学生姓名（支持模糊匹配）
     * @return 学生列表
     */
    List<Student> selectByName(@Param("name") String name);
    
    /**
     * 插入学生信息
     * @param student 学生对象
     * @return 影响的行数
     */
    int insert(Student student);
    
    /**
     * 根据ID更新学生信息
     * @param student 学生对象
     * @return 影响的行数
     */
    int updateById(Student student);
    
    /**
     * 根据ID删除学生
     * @param id 学生ID
     * @return 影响的行数
     */
    int deleteById(Integer id);
}
