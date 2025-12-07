package model;

public class Admin extends User {
    public Admin(String userId, String userName, String password, String school) {
        super(userId, userName, password, school, "Admin");
    }
}