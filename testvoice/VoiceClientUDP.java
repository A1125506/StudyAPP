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
    private volatile boolean micEnabled = true;

    private DatagramSocket socket;
    private InetAddress serverIP;
    private int serverPort = 6000;

    // ✅ 麥克風必須是成員變數，才能在 stopVoice() 關閉
    private TargetDataLine mic;

    public VoiceClientUDP() {
        setTitle("UDP 語音通話（Debug 版）");
        setSize(300, 200);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        startBtn = new JButton("開始通話");
        stopBtn = new JButton("停止通話");
        micBtn = new JButton("關閉麥克風");

        stopBtn.setEnabled(false);
        micBtn.setEnabled(false);

        startBtn.addActionListener(e -> startVoice());
        stopBtn.addActionListener(e -> stopVoice());
        micBtn.addActionListener(e -> toggleMic());

        JPanel panel = new JPanel(new GridLayout(3, 1, 10, 10));
        panel.add(startBtn);
        panel.add(stopBtn);
        panel.add(micBtn);

        add(panel);
    }

    private void toggleMic() {
        micEnabled = !micEnabled;
        micBtn.setText(micEnabled ? "關閉麥克風" : "開啟麥克風");
        System.out.println(micEnabled ? "🎙️ 麥克風開啟" : "🔇 麥克風關閉");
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
            micEnabled = true;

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

        // ✅ 正確停止麥克風（這會讓 mic.read() 丟 exception → thread 結束）
        try {
            if (mic != null) {
                mic.stop();
                mic.close();
            }
        } catch (Exception ignore) {}

        // ✅ 停止 UDP socket
        try {
            if (socket != null) socket.close();
        } catch (Exception ignore) {}

        System.out.println("❌ UDP 語音停止");
    }

    private void recordAndSend() {
        try {
            AudioFormat format = AudioUtils.getFormat();
            mic = AudioSystem.getTargetDataLine(format);
            mic.open(format);
            mic.start();

            byte[] buffer = new byte[1024];

            while (running) {

                int len = mic.read(buffer, 0, buffer.length);
                if (len <= 0) continue;

                if (!micEnabled) continue;

                DatagramPacket packet =
                        new DatagramPacket(buffer, len, serverIP, serverPort);

                socket.send(packet);

                System.out.println("🎤 送出封包：" + len + " bytes");
            }

        } catch (Exception e) {
            if (running) e.printStackTrace();
        } finally {
            try {
                if (mic != null) {
                    mic.stop();
                    mic.close();
                }
            } catch (Exception ignore) {}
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
