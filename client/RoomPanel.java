package client;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.BufferedReader;
import java.io.PrintWriter;
import java.net.Socket;

public class RoomPanel extends JPanel {
    private static final int ROWS = 5;
    private static final int COLS = 5;
    private static final int TOTAL_SEATS = ROWS * COLS;

    private JLabel broadcastLabel;
    private JPanel seatPanel;
    private JButton[] seatButtons;

    // ✅ 聊天相關組件
    private JTextArea chatArea;
    private JTextField chatInput;
    private JButton sendButton;

    private String currentRoomId;
    private int currentSeat;

    private Socket socket;
    private PrintWriter writer;
    private BufferedReader reader;

    // ✅ 自動刷新 Timer
    private Timer refreshTimer;
    // ✅ 聊天刷新 Timer
    private Timer chatRefreshTimer;

    public RoomPanel(Socket socket, PrintWriter writer, BufferedReader reader) {
        this.socket = socket;
        this.writer = writer;
        this.reader = reader;

        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(8, 8, 8, 8));

        // ------------------------------
        // ① 上方區域（左：離開座位，右：廣播）
        // ------------------------------
        JPanel topArea = new JPanel(new BorderLayout());
        topArea.setPreferredSize(new Dimension(0, 60));
        topArea.setBackground(new Color(245, 245, 245));
        topArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JButton leaveSeatBtn = new JButton("離開座位");
        leaveSeatBtn.addActionListener(e -> leaveSeat());
        topArea.add(leaveSeatBtn, BorderLayout.WEST);

        broadcastLabel = new JLabel("（廣播區）");
        broadcastLabel.setFont(new Font("Microsoft JhengHei", Font.BOLD, 16));
        topArea.add(broadcastLabel, BorderLayout.CENTER);

        add(topArea, BorderLayout.NORTH);

        // ------------------------------
        // ② 中間分為座位區和聊天區
        // ------------------------------
        JPanel centerArea = new JPanel(new GridLayout(1, 2, 5, 0));

        // 座位區
        seatPanel = new JPanel(new GridLayout(ROWS, COLS, 5, 5));
        seatPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        seatButtons = new JButton[TOTAL_SEATS];

        for (int i = 0; i < TOTAL_SEATS; i++) {
            int seatNumber = i + 1;

            JButton seatButton = new JButton("座位 " + seatNumber);
            seatButton.setBackground(Color.LIGHT_GRAY);

            seatButton.addActionListener(e -> tryTakeSeat(seatNumber));

            seatButtons[i] = seatButton;
            seatPanel.add(seatButton);
        }

        // ✅ 聊天區
        JPanel chatPanel = new JPanel(new BorderLayout());
        chatPanel.setBorder(BorderFactory.createTitledBorder("房間聊天"));

        chatArea = new JTextArea();
        chatArea.setEditable(false);
        chatArea.setFont(new Font("Microsoft JhengHei", Font.PLAIN, 12));
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);
        JScrollPane chatScroll = new JScrollPane(chatArea);
        chatPanel.add(chatScroll, BorderLayout.CENTER);

        // 聊天輸入區
        JPanel chatInputArea = new JPanel(new BorderLayout(5, 0));
        chatInputArea.setBorder(new EmptyBorder(5, 5, 5, 5));
        chatInput = new JTextField();
        sendButton = new JButton("發送");
        sendButton.addActionListener(e -> sendChatMessage());
        chatInputArea.add(chatInput, BorderLayout.CENTER);
        chatInputArea.add(sendButton, BorderLayout.EAST);
        chatPanel.add(chatInputArea, BorderLayout.SOUTH);

        centerArea.add(seatPanel);
        centerArea.add(chatPanel);
        add(centerArea, BorderLayout.CENTER);

        // ------------------------------
        // ③ 離開房間
        // ------------------------------
        JButton leaveBtn = new JButton("離開房間");
        leaveBtn.addActionListener(e -> leaveRoom());
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(leaveBtn, BorderLayout.CENTER);
        bottom.setBorder(new EmptyBorder(6, 0, 0, 0));
        add(bottom, BorderLayout.SOUTH);
    }

    /**
     * ✅ Server Authority：進入房間
     */
    public void enterRoom(String roomId, int assignedSeat) {
        this.currentRoomId = roomId;
        this.currentSeat = assignedSeat;

        setBroadcastMessage("你已進入房間（座位 " + assignedSeat + "）");

        refreshSeatUIEmpty();
        highlightMySeat(assignedSeat);

        downloadSeatsFromServer();

        // ✅ 啟動自動刷新
        startAutoRefresh();
        // ✅ 啟動聊天刷新
        startChatRefresh();
    }

    /**
     * ✅ 自動刷新座位狀態（每 1.5 秒）
     */
    private void startAutoRefresh() {
        if (refreshTimer != null) refreshTimer.stop();

        refreshTimer = new Timer(1500, e -> downloadSeatsFromServer());
        refreshTimer.start();
    }

    /**
     * ✅ 自動刷新聊天訊息（每 1 秒）
     */
    private void startChatRefresh() {
        if (chatRefreshTimer != null) chatRefreshTimer.stop();

        chatRefreshTimer = new Timer(1000, e -> downloadChatFromServer());
        chatRefreshTimer.start();
    }

    private void stopAutoRefresh() {
        if (refreshTimer != null) refreshTimer.stop();
    }

    private void stopChatRefresh() {
        if (chatRefreshTimer != null) chatRefreshTimer.stop();
    }

    /**
     * ✅ 點擊座位 → 嘗試選座
     */
    private void tryTakeSeat(int seatNumber) {
        new Thread(() -> {
            try {
                // ✅ 清空殘留訊息
                try {
                    while (reader.ready()) reader.readLine();
                } catch (Exception ignore) {}

                writer.println("TAKE_SEAT|" + currentRoomId + "|" + seatNumber + "|" + UserSession.currentUser);

                String response = reader.readLine();
                if (response == null) return;

                if (response.startsWith("TAKE_SEAT_OK")) {
                    currentSeat = seatNumber;

                    SwingUtilities.invokeLater(() ->
                        setBroadcastMessage("你已選擇座位 " + seatNumber)
                    );

                    downloadSeatsFromServer();
                } else {
                    SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(this, "座位已被占用")
                    );
                }

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    /**
     * ✅ 背景 Thread：向 Server 請求座位狀態
     */
    private void downloadSeatsFromServer() {
        new Thread(() -> {
            try {
                writer.println("GET_SEATS|" + currentRoomId);
                String response = reader.readLine();

                if (response == null || !response.startsWith("SEAT_LIST|")) return;

                String data = response.substring("SEAT_LIST|".length());
                updateSeatsFromServer(data);

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    /**
     * ✅ 更新 UI（Swing Thread）
     */
    private void updateSeatsFromServer(String data) {
        SwingUtilities.invokeLater(() -> {
            refreshSeatUIEmpty();
            highlightMySeat(currentSeat);

            if (data.trim().isEmpty()) return;

            String[] entries = data.split(";");
            for (String entry : entries) {
                String[] parts = entry.split(",");
                if (parts.length != 2) continue;

                int seat = Integer.parseInt(parts[0]);
                String user = parts[1];

                if (seat >= 1 && seat <= TOTAL_SEATS) {
                    int idx = seat - 1;

                    if (!user.equals(UserSession.currentUser)) {
                        seatButtons[idx].setText(user);
                        seatButtons[idx].setBackground(new Color(255, 230, 180));
                    }
                }
            }
        });
    }

    private void refreshSeatUIEmpty() {
        for (int i = 0; i < TOTAL_SEATS; i++) {
            seatButtons[i].setText("座位 " + (i + 1));
            seatButtons[i].setBackground(Color.LIGHT_GRAY);
        }
    }

    private void highlightMySeat(int seat) {
        if (seat >= 1 && seat <= TOTAL_SEATS) {
            int idx = seat - 1;
            seatButtons[idx].setText("你（座 " + seat + "）");
            seatButtons[idx].setBackground(new Color(180, 220, 255));
        }
    }

    /**
     * ✅ 離開座位（不離開房間）
     */
    private void leaveSeat() {
        if (currentSeat == 0) {
            JOptionPane.showMessageDialog(this, "你目前沒有座位");
            return;
        }

        int oldSeat = currentSeat;
        int idx = oldSeat - 1;
        seatButtons[idx].setText("座位 " + oldSeat);
        seatButtons[idx].setBackground(Color.LIGHT_GRAY);

        writer.println("LEAVE_SEAT|" + currentRoomId + "|" + UserSession.currentUser);

        currentSeat = 0;

        downloadSeatsFromServer();

        setBroadcastMessage("你已離開座位");
    }

    /**
     * ✅ 離開房間
     */
    private void leaveRoom() {
        stopAutoRefresh(); // ✅ 停止自動刷新
        stopChatRefresh(); // ✅ 停止聊天刷新

        writer.println("LEAVE_ROOM|" + currentRoomId + "|" + UserSession.currentUser);
        StudyClientGUI.instance.showPanel(StudyClientGUI.LOBBY);
    }

    // ✅ 聊天功能
    private void sendChatMessage() {
        String message = chatInput.getText().trim();
        if (message.isEmpty()) {
            JOptionPane.showMessageDialog(this, "訊息不能為空");
            return;
        }

        new Thread(() -> {
            try {
                writer.println("SEND_CHAT|" + currentRoomId + "|" + UserSession.currentUser + "|" + message);
                String response = reader.readLine();
                if (response != null && response.startsWith("SEND_CHAT_OK")) {
                    SwingUtilities.invokeLater(() -> chatInput.setText(""));
                    downloadChatFromServer();
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void downloadChatFromServer() {
        new Thread(() -> {
            try {
                writer.println("GET_CHAT|" + currentRoomId);
                String response = reader.readLine();

                if (response == null || !response.startsWith("CHAT_LIST|")) return;

                String data = response.substring("CHAT_LIST|".length());
                updateChatArea(data);

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void updateChatArea(String data) {
        SwingUtilities.invokeLater(() -> {
            chatArea.setText("");
            if (data.trim().isEmpty()) return;

            String[] messages = data.split(";");
            for (String msg : messages) {
                String[] parts = msg.split(",", 3);
                if (parts.length >= 3) {
                    String username = parts[0];
                    String timestamp = parts[1];
                    String message = parts[2].replace("\\|", "|").replace("\\;", ";");
                    
                    // ✅ 格式化時間戳：只顯示 yyyy-MM-dd HH:mm:ss
                    String formattedTime = formatTimestamp(timestamp);
                    if( username.isEmpty() ) {
						// 系統訊息
						chatArea.append("[" + formattedTime + "] " + message + "\n");
					} else
                    chatArea.append("[" + formattedTime + "] " + username + ": " + message + "\n");
                }
            }

            // ✅ 自動滾動到底部
            chatArea.setCaretPosition(chatArea.getDocument().getLength());
        });
    }
    
    /**
     * ✅ 格式化時間戳：將 2025-12-13T14:05:06.269672300 轉為 2025-12-13 14:05:06
     */
    private String formatTimestamp(String timestamp) {
        try {
            // 移除毫秒部分和 T 字符
            if (timestamp.contains("T")) {
                // 格式：2025-12-13T14:05:06.269672300
                timestamp = timestamp.replace("T", " ");
                // 移除小數點後的部分
                if (timestamp.contains(".")) {
                    timestamp = timestamp.substring(0, timestamp.indexOf("."));
                }
            }
            return timestamp;
        } catch (Exception e) {
            return timestamp;  // 如果格式化失敗，返回原始值
        }
    }

    public void setBroadcastMessage(String message) {
        broadcastLabel.setText(message);
    }
}
