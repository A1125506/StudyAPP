package client;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.BufferedReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

public class RoomListerPanel extends JPanel {

    private Socket socket;
    private PrintWriter writer;
    private BufferedReader reader;

    // 從 Server 下載後存放的房間資料（純資料模型）
    private List<RoomInfo> rooms = new ArrayList<>();

    public RoomListerPanel(Socket socket, PrintWriter writer, BufferedReader reader) {
        this.socket = socket;
        this.writer = writer;
        this.reader = reader;

        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(8, 8, 8, 8));
    }

    /**
     * 從 Server 下載房間列表（背景 Thread）
     */
    public void refreshRoomList() {
        new Thread(() -> {
            try {
                writer.println("ROOM_LIST");
             // ✅ 清空 reader 裡的殘留資料（快速修）
                try {
                    while (reader.ready()) {
                        reader.readLine(); // 丟掉殘留訊息，例如 LEAVE_ROOM_OK
                    }
                } catch (Exception ignore) {}


                String response = reader.readLine(); // e.g. ROOM_LIST|id,name,type,creator;id,name,type,creator

                if (response == null || !response.startsWith("ROOM_LIST|")) {
                    updateUIWithRooms(new ArrayList<>());
                    return;
                }

                String data = response.substring("ROOM_LIST|".length());
                List<RoomInfo> parsed = parseRoomList(data);

                updateUIWithRooms(parsed);

            } catch (Exception e) {
                e.printStackTrace();
                updateUIWithRooms(new ArrayList<>());
            }
        }).start();
    }

    /**
     * 將 Server 回傳的字串解析成房間列表
     */
    private List<RoomInfo> parseRoomList(String data) {
        List<RoomInfo> list = new ArrayList<>();

        if (data.trim().isEmpty()) return list;

        String[] roomEntries = data.split(";");
        for (String entry : roomEntries) {
            String[] parts = entry.split(",");
            if (parts.length == 4) {
                list.add(new RoomInfo(parts[0], parts[1], parts[2], parts[3]));
            }
        }
        return list;
    }

    /**
     * 在 Swing UI Thread 更新畫面
     */
    private void updateUIWithRooms(List<RoomInfo> newRooms) {
        SwingUtilities.invokeLater(() -> {
            this.rooms = newRooms;

            removeAll();

            if (rooms.isEmpty()) {
                JLabel empty = new JLabel("目前沒有房間。");
                empty.setHorizontalAlignment(SwingConstants.CENTER);
                add(empty, BorderLayout.CENTER);
            } else {
                JPanel listPanel = new JPanel();
                listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
                listPanel.setBorder(new EmptyBorder(4, 4, 4, 4));

                for (RoomInfo room : rooms) {
                    JPanel row = new JPanel(new BorderLayout());
                    row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
                    row.setBorder(new EmptyBorder(4, 4, 4, 4));

                    JLabel info = new JLabel(room.name + " | " + room.type + " | " + room.creator);
                    row.add(info, BorderLayout.WEST);

                    JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
                    JButton enterBtn = new JButton("進入房間");

                    // ✅ ✅ ✅ 改成 Server Authority 的 ENTER_ROOM
                    enterBtn.addActionListener(e -> enterRoomFromServer(room.id));

                    btns.add(enterBtn);
                    row.add(btns, BorderLayout.EAST);

                    listPanel.add(row);
                    listPanel.add(Box.createRigidArea(new Dimension(0, 4)));
                }

                JScrollPane scrollPane = new JScrollPane(
                        listPanel,
                        JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                        JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
                );
                add(scrollPane, BorderLayout.CENTER);
            }

            JButton backBtn = new JButton("返回大廳");
            backBtn.addActionListener(e -> StudyClientGUI.instance.showPanel(StudyClientGUI.LOBBY));
            JPanel bottom = new JPanel(new BorderLayout());
            bottom.add(backBtn, BorderLayout.CENTER);
            bottom.setBorder(new EmptyBorder(6, 0, 0, 0));
            add(bottom, BorderLayout.SOUTH);

            revalidate();
            repaint();
        });
    }

    /**
     * ✅ ✅ ✅ 進入房間（Server Authority）
     */
    private void enterRoomFromServer(String roomId) {
        new Thread(() -> {
            try {
                writer.println("ENTER_ROOM|" + roomId + "|" + UserSession.currentUser);

                String response = reader.readLine(); // ENTER_ROOM_OK|seat

                if (response == null) return;

                if (response.startsWith("ENTER_ROOM_OK|")) {
                    int seat = Integer.parseInt(response.split("\\|")[1]);

                    // ✅ 切換到房間畫面
                    SwingUtilities.invokeLater(() -> {
                        StudyClientGUI.instance.openRoom(roomId, seat);
                    });

                } else {
                    SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(this, "房間已滿或不存在！")
                    );
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    /**
     * 房間資料模型（Client 端用）
     */
    private static class RoomInfo {
        String id;
        String name;
        String type;
        String creator;

        RoomInfo(String id, String name, String type, String creator) {
            this.id = id;
            this.name = name;
            this.type = type;
            this.creator = creator;
        }
    }
}
