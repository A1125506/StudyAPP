// Student.java
package model;

public class Student extends User {
    public Student(String userId, String userName, String password, String school) {
        super(userId, userName, password, school, "Student");
    }
}