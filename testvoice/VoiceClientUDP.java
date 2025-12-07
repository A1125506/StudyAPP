package testvoice;

import javax.sound.sampled.*;
import javax.swing.*;
import java.awt.*;
import java.net.*;

public class VoiceClientUDP extends JFrame {

    private JButton startBtn;
    private JButton stopBtn;
    private JButton micBtn;

    private volatile boolean running = false;
    private volatile boolean micEnabled = true; // ✅ 新增：麥克風開關

    private DatagramSocket socket;
    private InetAddress serverIP;
    private int serverPort = 6000;

    public VoiceClientUDP() {
        setTitle("UDP 語音通話（Debug 版）");
        setSize(300, 200);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        startBtn = new JButton("開始通話");
        stopBtn = new JButton("停止通話");
        micBtn = new JButton("關閉麥克風"); // ✅ 新增按鈕

        stopBtn.setEnabled(false);
        micBtn.setEnabled(false);

        startBtn.addActionListener(e -> startVoice());
        stopBtn.addActionListener(e -> stopVoice());
        micBtn.addActionListener(e -> toggleMic()); // ✅ 新增事件

        JPanel panel = new JPanel(new GridLayout(3, 1, 10, 10));
        panel.add(startBtn);
        panel.add(stopBtn);
        panel.add(micBtn);

        add(panel);
    }

    // ✅ 麥克風開關
    private void toggleMic() {
        micEnabled = !micEnabled;

        if (micEnabled) {
            micBtn.setText("關閉麥克風");
            System.out.println("🎙️ 麥克風已開啟");
        } else {
            micBtn.setText("開啟麥克風");
            System.out.println("🔇 麥克風已關閉");
        }
    }
    public void setMicEnabled(boolean enabled) {
        this.micEnabled = enabled;
        System.out.println(enabled ? "🎙️ 麥克風開啟" : "🔇 麥克風關閉");
    }


    public void startVoice() {
        try {
            serverIP = InetAddress.getByName("127.0.0.1");
            socket = new DatagramSocket();

            running = true;
            micEnabled = true; // ✅ 預設開麥

            startBtn.setEnabled(false);
            stopBtn.setEnabled(true);
            micBtn.setEnabled(true);

            System.out.println("✅ UDP 語音開始");

            new Thread(this::playAudio).start();
            new Thread(this::recordAndSend).start();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void stopVoice() {
        running = false;

        startBtn.setEnabled(true);
        stopBtn.setEnabled(false);
        micBtn.setEnabled(false);

        if (socket != null) socket.close();

        System.out.println("❌ UDP 語音停止");
    }

    private void recordAndSend() {
        try {
            AudioFormat format = AudioUtils.getFormat();
            TargetDataLine mic = AudioSystem.getTargetDataLine(format);
            mic.open(format);
            mic.start();

            byte[] buffer = new byte[1024];

            while (running) {

                int len = mic.read(buffer, 0, buffer.length);

                // ✅ 如果 mic 關閉 → 不送封包（但仍然讀取，避免 blocking）
                if (!micEnabled) {
                    continue;
                }

                DatagramPacket packet =
                        new DatagramPacket(buffer, len, serverIP, serverPort);

                socket.send(packet);

                System.out.println("🎤 送出封包：" + len + " bytes");
            }

            mic.stop();
            mic.close();

        } catch (Exception e) {
            if (running) e.printStackTrace();
        }
    }

    private void playAudio() {
        try {
            AudioFormat format = AudioUtils.getFormat();
            SourceDataLine speaker = AudioSystem.getSourceDataLine(format);
            speaker.open(format);
            speaker.start();

            byte[] buffer = new byte[1024];

            while (running) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);

                System.out.println("🔊 收到封包：" + packet.getLength() + " bytes");

                speaker.write(packet.getData(), 0, packet.getLength());
            }

            speaker.stop();
            speaker.close();

        } catch (Exception e) {
            if (running) e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new VoiceClientUDP().setVisible(true));
    }
}
