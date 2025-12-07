package model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Room {
    private String roomId;
    private String name;
    private List<Seat> seats;
    private int maxUsers = 25;
    private int currentUsers;
    private String roomType; // e.g., "study", "chat", "private"
    private String creator;  // username of room creator
    


    public Room(String name, String roomType, String creator) {
        this.roomId = UUID.randomUUID().toString();
        this.name = name;
        this.roomType = roomType;
        this.creator = creator;
        this.currentUsers = 0;
        this.seats = new ArrayList<>();
        for (int i = 1; i <= maxUsers; i++) {
            seats.add(new Seat(i));
        }
    }

    public String getRoomId() {
        return roomId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<Seat> getSeats() {
        return seats;
    }

    public int getMaxUsers() {
        return maxUsers;
    }

    public int getCurrentUsers() {
        return currentUsers;
    }

    public void incrementUsers() {
        if (currentUsers < maxUsers) {
            currentUsers++;
        }
    }

    public void decrementUsers() {
        if (currentUsers > 0) {
            currentUsers--;
        }
    }

    public String getRoomType() {
        return roomType;
    }

    public void setRoomType(String type) {
        this.roomType = type;
    }

    public String getCreator() {
        return creator;
    }

    // seat assignment
    public boolean takeSeat(int seatNumber, String username) {
        if (seatNumber < 1 || seatNumber > maxUsers) return false;
        Seat seat = seats.get(seatNumber - 1);
        if (seat.isTaken()) return false;
        seat.setUser(username);
        incrementUsers();
        return true;
    }

    public void leaveSeat(String username) {
        for (Seat s : seats) {
            if (username.equals(s.getUser())) {
                s.setUser(null);
                decrementUsers();
                break;
            }
        }
    }
}