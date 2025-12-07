package server;

import java.util.*;
import model.Room;  // ✅ 使用你貼的 Room

public class RoomManager {

    private Map<String, Room> rooms = new HashMap<>();

    public synchronized String createRoom(String name, String type, String creator) {

        // ✅ 房名不可重複
        for (Room r : rooms.values()) {
            if (r.getName().equals(name)) {
                return null;
            }
        }

        // ✅ 使用你的 Room 建構子（會自動產生 roomId）
        Room room = new Room(name, type, creator);

        // ✅ 用 Room 自己的 roomId 當 key
        rooms.put(room.getRoomId(), room);

        return room.getRoomId();
    }

    public synchronized Room getRoom(String roomId) {
        return rooms.get(roomId);
    }

    public synchronized Collection<Room> getAllRooms() {
        return rooms.values();
    }
}
