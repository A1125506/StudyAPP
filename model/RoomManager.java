package model;

import java.util.ArrayList;
import java.util.List;

public class RoomManager {
    private static RoomManager instance = new RoomManager();
    private List<Room> rooms = new ArrayList<>();

    private RoomManager() {}

    public static RoomManager getInstance() {
        return instance;
    }

    // create a room
    public Room createRoom(String name, String type, String creator) {
        Room room = new Room(name, type, creator);
        rooms.add(room);
        return room;
    }

    public List<Room> getRooms() {
        return rooms;
    }

    public Room getRoomById(String roomId) {
        for (Room r : rooms) {
            if (r.getRoomId().equals(roomId)) return r;
        }
        return null;
    }

    // modify room info
    public boolean renameRoom(String roomId, String newName) {
        Room r = getRoomById(roomId);
        if (r == null) return false;
        r.setName(newName);
        return true;
    }

    public boolean changeRoomType(String roomId, String newType) {
        Room r = getRoomById(roomId);
        if (r == null) return false;
        r.setRoomType(newType);
        return true;
    }

    // seat operations
    public boolean enterRoom(String roomId, int seatNumber, String username) {
        Room r = getRoomById(roomId);
        if (r == null) return false;
        return r.takeSeat(seatNumber, username);
    }

    public void leaveRoom(String roomId, String username) {
        Room r = getRoomById(roomId);
        if (r != null) {
            r.leaveSeat(username);
        }
    }
}