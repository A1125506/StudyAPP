package client;
import java.io.PrintWriter;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import javax.swing.*;
import model.RoomManager;
import java.awt.*;
import java.net.Socket;

public class StudyClientGUI {
    private JFrame frame;
    private CardLayout cardLayout;
    private JPanel mainPanel;
    public static StudyClientGUI instance;

    private Socket socket;
    private PrintWriter writer;
    private BufferedReader reader;

    public static final String MAIN_MENU = "MainMenu";
    public static final String LOGIN = "Login";
    public static final String LOBBY = "Lobby";
    public static final String CREATE_ROOM = "CreateRoom";
    public static final String ROOM_LIST = "RoomList";
    public static final String ROOM = "Room";

    private RoomListerPanel roomListerPanel;
    private RoomPanel roomPanel;
    

    public StudyClientGUI() {
        instance = this;

        // ✅ 建立 socket 連線
        try {
        	socket = new Socket("localhost", 5000);
        	writer = new PrintWriter(socket.getOutputStream(), true);
        	reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            System.out.println("Connected to server.");
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "無法連線到伺服器！");
        }

        initFrame();
        initPanels();
    }

    private void initFrame() {
        frame = new JFrame("讀書 APP");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(900, 700);
        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);
        frame.add(mainPanel);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void initPanels() {
        MainMenuPanel menu = new MainMenuPanel(() -> showPanel(LOGIN));
        mainPanel.add(menu, MAIN_MENU);

        // ✅ LoginPanel 改成使用 socket
        LoginPanel login = new LoginPanel(
            socket,
            () -> showPanel(LOBBY),
            () -> showPanel(MAIN_MENU)
        );
        mainPanel.add(login, LOGIN);

        LobbyPanel lobby = new LobbyPanel(() -> showPanel(MAIN_MENU));
        mainPanel.add(lobby, LOBBY);

        RoomManager roomManager = RoomManager.getInstance();
        CreateRoomPanel createRoom = new CreateRoomPanel(roomManager, socket);

        mainPanel.add(createRoom, CREATE_ROOM);

        roomListerPanel = new RoomListerPanel(socket, writer, reader);

        mainPanel.add(roomListerPanel, ROOM_LIST);

        roomPanel = new RoomPanel(socket, writer, reader);

        mainPanel.add(roomPanel, ROOM);

        showPanel(MAIN_MENU);
    }

    public void showPanel(String name) {
        if (ROOM_LIST.equals(name) && roomListerPanel != null) {
            roomListerPanel.refreshRoomList();
        }
        cardLayout.show(mainPanel, name);
    }

    public void openRoom(String roomId, int assignedSeat) {
        roomPanel.enterRoom(roomId, assignedSeat);
        showPanel(ROOM);
    }


    public static void main(String[] args) {
        SwingUtilities.invokeLater(StudyClientGUI::new);
    }
}
