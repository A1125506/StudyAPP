package model;

public class Seat {
    private int number;
    private String user; // null = empty

    public Seat(int number) {
        this.number = number;
        this.user = null;
    }

    public int getNumber() {
        return number;
    }

    public boolean isTaken() {
        return user != null;
    }

    public String getUser() {
        return user;
    }

    public void setUser(String username) {
        this.user = username;
    }
}
