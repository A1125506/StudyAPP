package client;

import javax.swing.*;
import java.awt.*;

public class LobbyPanel extends JPanel {
    public LobbyPanel(Runnable backToMain) {
        setLayout(new BorderLayout());

        JLabel title = new JLabel("大廳", SwingConstants.CENTER);
        title.setFont(new Font("Microsoft JhengHei", Font.BOLD, 24));
        add(title, BorderLayout.NORTH);

        JPanel buttonPanel = new JPanel(new GridLayout(1, 2, 10, 0));
        JButton roomListBtn = new JButton("房間列表");
        JButton createRoomBtn = new JButton("新增房間");
        buttonPanel.add(roomListBtn);
        buttonPanel.add(createRoomBtn);
        add(buttonPanel, BorderLayout.CENTER);

        JButton backBtn = new JButton("返回主畫面");
        add(backBtn, BorderLayout.SOUTH);
        backBtn.addActionListener(e -> backToMain.run());

        // Lambda callback，需在 StudyClientGUI 初始化時設定 showPanel
        roomListBtn.addActionListener(e -> StudyClientGUI.instance.showPanel(StudyClientGUI.ROOM_LIST));
        createRoomBtn.addActionListener(e -> StudyClientGUI.instance.showPanel(StudyClientGUI.CREATE_ROOM));
    }
}
