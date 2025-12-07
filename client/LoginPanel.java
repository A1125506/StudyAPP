package client;

import javax.swing.*;
import java.awt.*;
import java.io.*;
import java.net.Socket;

public class LoginPanel extends JPanel {

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;

    public LoginPanel(Socket socket, Runnable loginSuccess, Runnable backToMenu) {
        this.socket = socket;

        try {
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            writer = new PrintWriter(socket.getOutputStream(), true);
        } catch (Exception e) {
            e.printStackTrace();
        }

        setLayout(new BorderLayout());

        JPanel panel = new JPanel(new GridLayout(6, 2, 5, 5));

        JTextField accountField = new JTextField();
        JPasswordField passwordField = new JPasswordField();
        JButton loginButton = new JButton("登入");
        JButton registerButton = new JButton("註冊");
        JButton backButton = new JButton("返回主畫面");

        panel.add(new JLabel("帳號: "));
        panel.add(accountField);
        panel.add(new JLabel("密碼: "));
        panel.add(passwordField);
        panel.add(loginButton);
        panel.add(registerButton);
        panel.add(backButton);

        add(panel, BorderLayout.CENTER);

        // ✅ 登入（送到 Server）
        loginButton.addActionListener(e -> {
            String acc = accountField.getText();
            String pwd = new String(passwordField.getPassword());

            writer.println("LOGIN|" + acc + "|" + pwd);

            try {
                String response = reader.readLine();
                if ("LOGIN_OK".equals(response)) {

                    // ✅ 記住目前登入者（全域）
                    UserSession.currentUser = acc;
                   

                    JOptionPane.showMessageDialog(this, "登入成功！");
                    loginSuccess.run();

                } else {
                    JOptionPane.showMessageDialog(this, "帳號或密碼錯誤！", "錯誤", JOptionPane.ERROR_MESSAGE);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        });

        // ✅ 註冊（送到 Server）
        registerButton.addActionListener(e -> {
            String acc = accountField.getText();
            String pwd = new String(passwordField.getPassword());

            new Thread(() -> {
                try {
                    writer.println("SIGNUP|" + acc + "|" + pwd);

                    String response = reader.readLine();

                    SwingUtilities.invokeLater(() -> {
                        if ("SIGNUP_OK".equals(response)) {
                            JOptionPane.showMessageDialog(this, "註冊成功！請重新登入");
                        } else {
                            JOptionPane.showMessageDialog(this, "帳號已存在！", "錯誤", JOptionPane.ERROR_MESSAGE);
                        }
                    });

                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }).start();
        });

        // 返回主畫面
        backButton.addActionListener(e -> backToMenu.run());
    }
}
