package testvoice;

import java.net.*;
import java.util.*;

public class VoiceServerUDP {

    private static final int PORT = 6000;
    private static final int BUFSIZE = 1024;

    private static final Set<SocketAddress> clients = Collections.synchronizedSet(new HashSet<>());

    public static void main(String[] args) throws Exception {
        DatagramSocket socket = new DatagramSocket(PORT);
        System.out.println("✅ UDP Voice Server started on port " + PORT);

        byte[] buffer = new byte[BUFSIZE];

        while (true) {
            DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
            socket.receive(packet);

            SocketAddress sender = packet.getSocketAddress();

            System.out.println("📥 Server 收到封包：" + packet.getLength() +
                    " bytes 來自 " + sender);

            clients.add(sender);

            synchronized (clients) {
                for (SocketAddress addr : clients) {

                    // ✅ 不回傳給自己（避免回音 + 爆 ping）
                    if (addr.equals(sender)) {
                        continue;
                    }

                    DatagramPacket outPacket =
                            new DatagramPacket(packet.getData(), packet.getLength(), addr);

                    socket.send(outPacket);

                    System.out.println("📤 Server 廣播給：" + addr);
                }
            }
        }
    }
}
