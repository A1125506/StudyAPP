package client;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.io.BufferedReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * ✅ 時間記錄面板 - 用於查看房間內使用者的進出紀錄（通過聊天訊息顯示）
 */
public class TimeLogPanel extends JPanel {
    private JTextArea logArea;
    private JButton refreshButton;
    
    private String currentRoomId;
    private Socket socket;
    private PrintWriter writer;
    private BufferedReader reader;

    public TimeLogPanel(Socket socket, PrintWriter writer, BufferedReader reader) {
        this.socket = socket;
        this.writer = writer;
        this.reader = reader;

        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(10, 10, 10, 10));

        // 標題
        JLabel titleLabel = new JLabel("房間使用者進出記錄");
        titleLabel.setFont(new Font("Microsoft JhengHei", Font.BOLD, 16));
        add(titleLabel, BorderLayout.NORTH);

        // 文本區
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Courier New", Font.PLAIN, 11));
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        JScrollPane scrollPane = new JScrollPane(logArea);
        add(scrollPane, BorderLayout.CENTER);

        // 按鈕區
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        
        refreshButton = new JButton("刷新");
        refreshButton.addActionListener(e -> refreshTimeLogs());
        
        buttonPanel.add(refreshButton);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    public void setCurrentRoomId(String roomId) {
        this.currentRoomId = roomId;
        refreshTimeLogs();
    }

    private void refreshTimeLogs() {
        new Thread(() -> {
            try {
                writer.println("GET_TIME_LOGS|" + currentRoomId);
                String response = reader.readLine();

                if (response == null || !response.startsWith("TIME_LOGS|")) return;

                String data = response.substring("TIME_LOGS|".length());
                updateLogArea(data);

            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void updateLogArea(String data) {
        SwingUtilities.invokeLater(() -> {
            logArea.setText("房間使用者進出記錄\n" + "=".repeat(60) + "\n\n");
            
            if (data.trim().isEmpty()) {
                logArea.append("(無進出紀錄)");
                return;
            }

            String[] records = data.split(";");
            for (String record : records) {
                String[] parts = record.split(",", 3);
                if (parts.length >= 3) {
                    String timestamp = parts[1];
                    String message = parts[2].replace("\\|", "|").replace("\\;", ";");

                    logArea.append("[" + timestamp + "] " + message + "\n");
                }
            }
        });
    }
}

