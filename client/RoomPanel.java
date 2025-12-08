package client;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.BufferedReader;
import java.io.PrintWriter;
import java.net.Socket;

// ✅ 語音模組
import testvoice.VoiceClientUDP;

public class RoomPanel extends JPanel {
    private static final int ROWS = 5;
    private static final int COLS = 5;
    private static final int TOTAL_SEATS = ROWS * COLS;

    private JLabel broadcastLabel;
    private JPanel seatPanel;
    private JButton[] seatButtons;

    private String currentRoomId;
    private int currentSeat;

    private Socket socket;
    private PrintWriter writer;
    private BufferedReader reader;

    // ✅ 自動刷新 Timer
    private Timer refreshTimer;

    // ✅ 語音模組
    private VoiceClientUDP voiceClient;
    private JButton voiceBtn;
    private boolean micOn = true; // ✅ 預設開麥

    public RoomPanel(Socket socket, PrintWriter writer, BufferedReader reader) {
        this.socket = socket;
        this.writer = writer;
        this.reader = reader;

        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(8, 8, 8, 8));

        // ------------------------------
        // ① 上方區域（左：離開座位，中：廣播，右：語音）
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

        // ✅ 語音按鈕（只控制麥克風）
        voiceBtn = new JButton("關閉麥克風");
        voiceBtn.addActionListener(e -> toggleMic());
        topArea.add(voiceBtn, BorderLayout.EAST);

        add(topArea, BorderLayout.NORTH);

        // ------------------------------
        // ② 座位區（可點擊）
        // ------------------------------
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

        add(seatPanel, BorderLayout.CENTER);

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

    // ✅ 麥克風開關（語音已在 enterRoom() 啟動）
    private void toggleMic() {
        micOn = !micOn;

        if (voiceClient != null) {
            voiceClient.setMicEnabled(micOn);
        }

        if (micOn) {
            voiceBtn.setText("關閉麥克風");
            setBroadcastMessage("麥克風已開啟");
        } else {
            voiceBtn.setText("開啟麥克風");
            setBroadcastMessage("麥克風已關閉");
        }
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

        // ✅ 進房間前先清掉 TCP 殘留資料（非常重要）
        try {
            while (reader.ready()) reader.readLine();
        } catch (Exception ignore) {}

        // ✅ 先停止舊的 Timer，避免多個 Timer 疊加
        if (refreshTimer != null) {
            refreshTimer.stop();
            refreshTimer = null;
        }

        // ✅ 下載一次最新座位資料
        downloadSeatsFromServer();

        // ✅ 啟動新的 Timer（不會重複）
        startAutoRefresh();

        // ✅ 自動啟動語音（只啟動一次）
        if (voiceClient == null) {
            voiceClient = new VoiceClientUDP();

            new Thread(() -> {
                voiceClient.startVoice();
                voiceClient.setMicEnabled(true); // ✅ 進房間預設開麥
            }).start();

            System.out.println("✅ 已自動啟動語音");
        }
    }


    /**
     * ✅ 自動刷新座位狀態（每 1.5 秒）
     */
    private void startAutoRefresh() {
        if (refreshTimer != null) refreshTimer.stop();

        refreshTimer = new Timer(1500, e -> downloadSeatsFromServer());
        refreshTimer.start();
    }

    private void stopAutoRefresh() {
        if (refreshTimer != null) refreshTimer.stop();
    }

    /**
     * ✅ 點擊座位 → 嘗試選座
     */
    private void tryTakeSeat(int seatNumber) {
        new Thread(() -> {
            try {
                while (reader.ready()) reader.readLine();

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

        // ✅ 停止自動刷新
        stopAutoRefresh();

        // ✅ 停止語音（避免 UDP thread 殘留）
        if (voiceClient != null) {
            voiceClient.stopVoice();
            voiceClient = null;
        }

        // ✅ 確保 TCP 還活著
        try {
            writer.println("LEAVE_ROOM|" + currentRoomId + "|" + UserSession.currentUser);
            writer.flush(); // ✅ 確保真的送出去
            System.out.println("➡️ 已送出 LEAVE_ROOM");
        } catch (Exception e) {
            System.out.println("❌ LEAVE_ROOM 送出失敗：" + e.getMessage());
        }

        // ✅ 清空本地狀態
        currentRoomId = null;
        currentSeat = 0;
        refreshSeatUIEmpty();
        setBroadcastMessage("已離開房間");

        // ✅ 切回大廳
        StudyClientGUI.instance.showPanel(StudyClientGUI.LOBBY);
    }



    public void setBroadcastMessage(String message) {
        broadcastLabel.setText(message);
    }
}
