# Spring Setter-Based Dependency Injection Demo

这是一个简单的 Spring 应用程序，演示了如何使用 XML 配置实现基于 Setter 的依赖注入。项目包含 Address 和 Student 两个类，通过 applicationContext.xml 配置文件完成 Bean 的装配和依赖注入。

## 功能特性

- ✅ 仅使用 XML 配置（无注解）
- ✅ Setter 注入基本类型值（name）
- ✅ Setter 注入对象引用（Address）
- ✅ Spring 5.3.23

## 运行方式

```bash
mvn exec:java -Dexec.mainClass="com.example.App"
```

## 输出示例

```
Student Information:
Name: John Doe
City: Beijing
```
