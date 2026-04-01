package com.example;

public class Student {
    private String name;
    private Address address;
    
    public void setName(String name) {
        this.name = name;
    }
    
    public String getName() {
        return name;
    }
    
    public void setAddress(Address address) {
        this.address = address;
    }
    
    public Address getAddress() {
        return address;
    }
    
    // 输出姓名和城市信息的方法
    public void displayInfo() {
        System.out.println("Student Information:");
        System.out.println("Name: " + name);
        System.out.println("City: " + (address != null ? address.getCity() : "N/A"));
    }
}
