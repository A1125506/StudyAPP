package client;

import javax.swing.*;
import java.awt.*;

public class MainMenuPanel extends JPanel {
    public MainMenuPanel(Runnable goLoginScreen) {
        setLayout(new BorderLayout());

        JLabel title = new JLabel("讀書 APP", SwingConstants.CENTER);
        title.setFont(new Font("Microsoft JhengHei", Font.BOLD, 26));
        add(title, BorderLayout.NORTH);

        JButton enter = new JButton("前往登入");
        enter.addActionListener(e -> goLoginScreen.run());

        JPanel center = new JPanel();
        center.add(enter);
        add(center, BorderLayout.CENTER);
    }
}
