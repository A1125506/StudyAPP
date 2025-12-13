package server;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.*;
import java.util.Iterator;

import model.Room;
import model.Seat;

public class NioStudyServer {

    private Selector selector;
    private ServerSocketChannel serverChannel;
    private static final int PORT = 5000;

    private UserManager userManager = new UserManager();
    private RoomManager roomManager = new RoomManager();

    public void start() throws IOException {
        selector = Selector.open();
        serverChannel = ServerSocketChannel.open();
        serverChannel.configureBlocking(false);
        serverChannel.bind(new InetSocketAddress(PORT));
        serverChannel.register(selector, SelectionKey.OP_ACCEPT);

        System.out.println("NIO Server started on port " + PORT);

        while (true) {
            selector.select();
            Iterator<SelectionKey> iterator = selector.selectedKeys().iterator();

            while (iterator.hasNext()) {
                SelectionKey key = iterator.next();
                iterator.remove();

                if (key.isAcceptable()) {
                    handleAccept(key);

                } else if (key.isReadable()) {
                    handleRead(key);
                }
            }
        }
    }

    private void handleAccept(SelectionKey key) throws IOException {
        ServerSocketChannel server = (ServerSocketChannel) key.channel();
        SocketChannel client = server.accept();
        client.configureBlocking(false);
        client.register(selector, SelectionKey.OP_READ);
        System.out.println("Client connected: " + client.getRemoteAddress());
    }

    private void handleRead(SelectionKey key) {
        SocketChannel client = (SocketChannel) key.channel();
        ByteBuffer buffer = ByteBuffer.allocate(1024);

        try {
            int read = client.read(buffer);

            if (read == -1) {
                System.out.println("Client disconnected normally");
                client.close();
                key.cancel();
                return;
            }

            buffer.flip();
            String msg = new String(buffer.array(), 0, buffer.limit());
            System.out.println("Received: " + msg);

            String response = processCommand(msg.trim());
            ByteBuffer out = ByteBuffer.wrap((response + "\n").getBytes());
            client.write(out);

        } catch (IOException e) {
            System.out.println("Client disconnected unexpectedly: " + e.getMessage());
            try { client.close(); } catch (Exception ignore) {}
            key.cancel();
        }
    }

    private String processCommand(String msg) {
        String[] parts = msg.split("\\|");
        String cmd = parts[0];

        if (cmd.equals("LOGIN")) {
            String id = parts[1];
            String pwd = parts[2];
            return userManager.login(id, pwd) ? "LOGIN_OK" : "LOGIN_FAIL";
        }

        if (cmd.equals("SIGNUP")) {
            String id = parts[1];
            String pwd = parts[2];
            return userManager.register(id, pwd) ? "SIGNUP_OK" : "SIGNUP_DUPLICATE";
        }

        // ✅ ✅ LEAVE_SEAT（離開座位但不離開房間）
        if (cmd.equals("LEAVE_SEAT")) {
            String roomId = parts[1];
            String username = parts[2];
            Room room = roomManager.getRoom(roomId);
            if (room != null) {
                room.leaveSeat(username);
            }
            return "LEAVE_SEAT_OK";
        }

        // ✅ CREATE_ROOM
        if (cmd.equals("CREATE_ROOM")) {
            String name = parts[1];
            String type = parts[2];
            String creator = parts[3];

            String roomId = roomManager.createRoom(name, type, creator);
            if (roomId != null) {
                return "CREATE_ROOM_OK|" + roomId;
            } else {
                return "CREATE_ROOM_FAIL|DUPLICATE_NAME";
            }
        }

        // ✅ ROOM_LIST
        if (cmd.equals("ROOM_LIST")) {
            StringBuilder sb = new StringBuilder("ROOM_LIST|");
            for (Room r : roomManager.getAllRooms()) {
                sb.append(r.getRoomId()).append(",")
                        .append(r.getName()).append(",")
                        .append(r.getRoomType()).append(",")
                        .append(r.getCreator()).append(";");
            }
            return sb.toString();
        }

        // ✅ ✅ ENTER_ROOM（分配座位）
        if (cmd.equals("ENTER_ROOM")) {
            String roomId = parts[1];
            String username = parts[2];

            Room room = roomManager.getRoom(roomId);
            if (room == null) return "ENTER_ROOM_FAIL|NO_SUCH_ROOM";

            // 找空位
            for (int i = 1; i <= room.getMaxUsers(); i++) {
                if (room.takeSeat(i, username)) {
                    // ✅ 添加系統訊息：使用者進入
                    room.addChatMessage("", username + " 加入了房間");
                    return "ENTER_ROOM_OK|" + i;
                }
            }
            return "ENTER_ROOM_FAIL|FULL";
        }

        // ✅ ✅ TAKE_SEAT（自由選座）
     // ✅ ✅ TAKE_SEAT（自由選座）
        if (cmd.equals("TAKE_SEAT")) {
            String roomId = parts[1];
            int seatNumber = Integer.parseInt(parts[2]);
            String username = parts[3];

            Room room = roomManager.getRoom(roomId);
            if (room == null) return "TAKE_SEAT_FAIL|NO_SUCH_ROOM";

            // ✅ 先檢查新座位是否可用
            Seat targetSeat = room.getSeats().get(seatNumber - 1);
            if (targetSeat.isTaken()) {
                return "TAKE_SEAT_FAIL|TAKEN";
            }

            // ✅ 新座位可用 → 先釋放舊座位
            room.leaveSeat(username);

            // ✅ 再占用新座位
            room.takeSeat(seatNumber, username);

            return "TAKE_SEAT_OK";
        }


        // ✅ ✅ GET_SEATS（回傳座位狀態）
        if (cmd.equals("GET_SEATS")) {
            String roomId = parts[1];
            Room room = roomManager.getRoom(roomId);
            if (room == null) return "SEAT_LIST|";

            StringBuilder sb = new StringBuilder("SEAT_LIST|");
            room.getSeats().forEach(seat -> {
                if (seat.isTaken()) {
                    sb.append(seat.getNumber()).append(",")
                            .append(seat.getUser()).append(";");
                }
            });

            return sb.toString();
        }

        // ✅ ✅ LEAVE_ROOM（釋放座位）
        if (cmd.equals("LEAVE_ROOM")) {
            String roomId = parts[1];
            String username = parts[2];

            Room room = roomManager.getRoom(roomId);
            if (room != null) {
                // ✅ 添加系統訊息：使用者離開
                room.addChatMessage("", username + " 離開了房間");
                room.leaveSeat(username);
            }

            return "LEAVE_ROOM_OK";
        }

        // ✅ SEND_CHAT（發送聊天訊息）
        if (cmd.equals("SEND_CHAT")) {
            String roomId = parts[1];
            String username = parts[2];
            String message = parts.length > 3 ? String.join("|", java.util.Arrays.copyOfRange(parts, 3, parts.length)) : "";

            Room room = roomManager.getRoom(roomId);
            if (room != null) {
                room.addChatMessage(username, message);
                return "SEND_CHAT_OK";
            }
            return "SEND_CHAT_FAIL|NO_SUCH_ROOM";
        }

        // ✅ GET_CHAT（獲取聊天訊息）
        if (cmd.equals("GET_CHAT")) {
            String roomId = parts[1];
            Room room = roomManager.getRoom(roomId);
            if (room == null) return "CHAT_LIST|";

            StringBuilder sb = new StringBuilder("CHAT_LIST|");
            for (Room.ChatMessage chatMsg : room.getChatMessages()) {
                // 轉義特殊字符，避免分隔符衝突
                String encodedMsg = chatMsg.getMessage().replace("|", "\\|").replace(";", "\\;");
                sb.append(chatMsg.getUsername()).append(",")
                  .append(chatMsg.getTimestamp()).append(",")
                  .append(encodedMsg).append(";");
            }
            return sb.toString();
        }

        // ✅ GET_TIME_LOGS（獲取使用者時間記錄）
        if (cmd.equals("GET_TIME_LOGS")) {
            String roomId = parts[1];
            Room room = roomManager.getRoom(roomId);
            if (room == null) return "TIME_LOGS|";

            StringBuilder sb = new StringBuilder("TIME_LOGS|");
            for (Room.ChatMessage chatMsg : room.getChatMessages()) {
                // 系統訊息顯示加入和離開
                if (chatMsg.getUsername().equals("")) {
                    String encodedMsg = chatMsg.getMessage().replace("|", "\\|").replace(";", "\\;");
                    sb.append(",")
                      .append(chatMsg.getTimestamp()).append(",")
                      .append(encodedMsg).append(";");
                }
            }
            return sb.toString();
        }

        return "UNKNOWN_CMD";
    }

    public static void main(String[] args) {
        try {
            new NioStudyServer().start();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
