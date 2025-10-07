package com.rmit.healthcare.model;

import java.io.Serializable;

/**
 * Base class for all persons in the system.
 * Demonstrates encapsulation and inheritance principles.
 * Design Decision: Abstract class to enforce common attributes while preventing direct instantiation.
 */
public abstract class Person implements Serializable {
    private static final long serialVersionUID = 1L;
    
    private String id;
    private String name;
    private int age;
    private String gender; // "M" or "F"
    
    public Person(String id, String name, int age, String gender) {
        this.id = id;
        this.name = name;
        this.age = age;
        setGender(gender); // Validation in setter
    }
    
    // Getters
    public String getId() { return id; }
    public String getName() { return name; }
    public int getAge() { return age; }
    public String getGender() { return gender; }
    
    // Setters with validation
    public void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name cannot be empty");
        }
        this.name = name;
    }
    
    public void setAge(int age) {
        if (age < 0 || age > 150) {
            throw new IllegalArgumentException("Invalid age");
        }
        this.age = age;
    }
    
    public void setGender(String gender) {
        if (!"M".equals(gender) && !"F".equals(gender)) {
            throw new IllegalArgumentException("Gender must be 'M' or 'F'");
        }
        this.gender = gender;
    }
    
    @Override
    public String toString() {
        return String.format("%s[ID=%s, Name=%s, Age=%d, Gender=%s]", 
            getClass().getSimpleName(), id, name, age, gender);
    }
    
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Person person = (Person) obj;
        return id.equals(person.id);
    }
    
    @Override
    public int hashCode() {
        return id.hashCode();
    }
}