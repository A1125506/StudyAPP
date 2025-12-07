package client;

import javax.swing.*;
import java.awt.*;

public class RoomWindow extends JFrame {

    private static final int ROWS = 5;
    private static final int COLS = 5;
    private static final int TOTAL_SEATS = ROWS * COLS;

    private JLabel broadcastLabel;     // 最上方廣播欄
    private JPanel seatPanel;          // 座位面板

    public RoomWindow() {
        setTitle("Room");
        setSize(650, 700);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        // ------------------------------
        // ① 上方廣播欄
        // ------------------------------
        JPanel broadcastArea = new JPanel();
        broadcastArea.setPreferredSize(new Dimension(0, 60));   // 預留空間
        broadcastArea.setBackground(new Color(245, 245, 245));  // 淺灰
        broadcastArea.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        broadcastLabel = new JLabel("（廣播區：重要訊息會顯示在這裡…）");
        broadcastLabel.setFont(new Font("Microsoft JhengHei", Font.BOLD, 16));
        broadcastArea.add(broadcastLabel);

        add(broadcastArea, BorderLayout.NORTH);

        // ------------------------------
        // ② 座位區（中間）
        // ------------------------------
        seatPanel = new JPanel(new GridLayout(ROWS, COLS, 5, 5));
        seatPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        for (int i = 0; i < TOTAL_SEATS; i++) {
            JButton seatButton = new JButton("Seat " + (i + 1));
            seatButton.setBackground(Color.LIGHT_GRAY);

            int seatIndex = i;
            seatButton.addActionListener(e ->
                JOptionPane.showMessageDialog(this, "你點了座位 " + (seatIndex + 1))
            );

            seatPanel.add(seatButton);
        }

        add(seatPanel, BorderLayout.CENTER);

        setVisible(true);
    }

    // ------------------------------
    // ✨ 供外部呼叫的廣播 API
    // ------------------------------
    public void setBroadcastMessage(String message) {
        broadcastLabel.setText(message);
    }

    // 測試用 main
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            RoomWindow window = new RoomWindow();
            window.setBroadcastMessage("📢 房間已開啟，請選擇座位！");
        });
    }
}
