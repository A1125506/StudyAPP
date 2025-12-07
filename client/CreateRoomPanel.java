package client;

import javax.swing.*;
import model.RoomManager;
import java.awt.*;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

public class CreateRoomPanel extends JPanel {

    private Socket socket;
    private PrintWriter writer;
    private BufferedReader reader;

    public CreateRoomPanel(RoomManager roomManager, Socket socket) {
        this.socket = socket;

        try {
            writer = new PrintWriter(socket.getOutputStream(), true);
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        } catch (Exception e) {
            e.printStackTrace();
        }

        setLayout(new BorderLayout());

        JPanel formPanel = new JPanel(new GridLayout(4, 2, 5, 5));

        JTextField roomNameField = new JTextField();
        JTextField roomTypeField = new JTextField();
        JTextField creatorField = new JTextField();
        JButton createBtn = new JButton("創建房間");

        formPanel.add(new JLabel("房間名稱:"));
        formPanel.add(roomNameField);
        formPanel.add(new JLabel("房間類型:"));
        formPanel.add(roomTypeField);
        formPanel.add(new JLabel("創建人:"));
        formPanel.add(creatorField);
        formPanel.add(new JLabel());
        formPanel.add(createBtn);

        add(formPanel, BorderLayout.CENTER);

        // ✅ 新增：返回大廳按鈕
        JButton backBtn = new JButton("返回大廳");
        backBtn.addActionListener(e -> {
            StudyClientGUI.instance.showPanel(StudyClientGUI.LOBBY);
        });

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        bottomPanel.add(backBtn);
        add(bottomPanel, BorderLayout.SOUTH);

        createBtn.addActionListener(e -> {
            String name = roomNameField.getText().trim();
            String type = roomTypeField.getText().trim();
            String creator = creatorField.getText().trim();

            if (name.isEmpty() || type.isEmpty() || creator.isEmpty()) {
                JOptionPane.showMessageDialog(this, "所有欄位皆需填寫", "錯誤", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // ✅ 使用 Thread 避免 UI 卡住
            new Thread(() -> {
                try {
                    writer.println("CREATE_ROOM|" + name + "|" + type + "|" + creator);

                    // ✅ 清空 reader 殘留
                    try {
                        while (reader.ready()) reader.readLine();
                    } catch (Exception ignore) {}

                    String response = reader.readLine();

                    SwingUtilities.invokeLater(() -> {
                        if (response.startsWith("CREATE_ROOM_OK")) {
                            JOptionPane.showMessageDialog(this, "房間建立成功！");

                            roomNameField.setText("");
                            roomTypeField.setText("");
                            creatorField.setText("");

                            StudyClientGUI.instance.showPanel(StudyClientGUI.ROOM_LIST);

                        } else {
                            JOptionPane.showMessageDialog(this, "房間建立失敗！", "錯誤", JOptionPane.ERROR_MESSAGE);
                        }
                    });

                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }).start();
        });
    }
}
