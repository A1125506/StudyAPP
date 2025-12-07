// Teacher.java
package model;
public class Teacher extends User {
    public Teacher(String userId, String userName, String password, String school) {
        super(userId, userName, password, school, "Teacher");
    }
}