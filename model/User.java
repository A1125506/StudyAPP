// User.java
package model;

public class User {
    protected String userId;
    protected String userName;
    protected String password;
    protected int points;
    protected int currentRoomId;
    protected int currentSeatId;
    protected boolean micOn;
    protected boolean headsetOn;
    protected String school; // 新增
    protected String type;   // 新增：Teacher / Student / Admin

    public User(String userId, String userName, String password, String school, String type) {
        this.userId = userId;
        this.userName = userName;
        this.password = password;
        this.school = school;
        this.type = type;
        this.points = 0;
        this.currentRoomId = -1;
        this.currentSeatId = -1;
        this.micOn = false;
        this.headsetOn = false;
    }

    public String getUserId() {
        return userId;
    }

    public String getUserName() {
        return userName;
    }

    public String getPassword() {
        return password;
    }

    public String getSchool() {
        return school;
    }

    public String getType() {
        return type;
    }

    public void setMicOn(boolean micOn) {
        this.micOn = micOn;
    }

    public void setHeadsetOn(boolean headsetOn) {
        this.headsetOn = headsetOn;
    }

    public void setCurrentRoomId(int roomId) {
        this.currentRoomId = roomId;
    }

    public void setCurrentSeatId(int seatId) {
        this.currentSeatId = seatId;
    }
}







// Admin.java

