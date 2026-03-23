package client;

import java.io.*;
import java.net.*;
import java.util.logging.*;

/**
 * ChatClient - Manages TCP socket connection to the ChatServer.
 * Runs a background listener thread for incoming messages.
 * Communicates with ClientGUI via MessageListener callback interface.
 *
 * @author SPC 2206 - Case Study 3
 */
public class ChatClient {

    private String serverIP;
    private int serverPort;
    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;
    private String username;
    private boolean connected;
    private Thread listenerThread;

    // Callback interface to notify GUI of events
    private MessageListener messageListener;

    private static final Logger logger = Logger.getLogger(ChatClient.class.getName());

    /**
     * Callback interface implemented by ClientGUI
     */
    public interface MessageListener {
        void onMessageReceived(String message);
        void onUserListUpdated(String[] users);
        void onConnected(String username);
        void onDisconnected(String reason);
        void onAuthFailed(String reason);
    }

    public ChatClient(String serverIP, int serverPort) {
        this.serverIP = serverIP;
        this.serverPort = serverPort;
        this.connected = false;
    }

    /**
     * Attempt to connect and authenticate with the server.
     * Runs in a background thread to avoid blocking GUI.
     */
    public void connect(String username, MessageListener listener) {
        this.username = username;
        this.messageListener = listener;

        new Thread(() -> {
            try {
                socket = new Socket();
                socket.connect(new InetSocketAddress(serverIP, serverPort), 5000); // 5s timeout
                reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);

                // Read server welcome prompt
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("WELCOME:")) {
                        // Server is asking for username — send it
                        sendRaw(username);
                    } else if (line.startsWith("AUTH_SUCCESS:")) {
                        connected = true;
                        startListenerThread();
                        if (messageListener != null) messageListener.onConnected(username);
                        return;
                    } else if (line.startsWith("AUTH_FAIL:")) {
                        if (messageListener != null) messageListener.onAuthFailed(line.substring(10).trim());
                        closeConnection();
                        return;
                    }
                }
            } catch (ConnectException e) {
                if (messageListener != null) messageListener.onDisconnected("Connection refused. Is the server running?");
                logger.warning("Connection refused: " + e.getMessage());
            } catch (SocketTimeoutException e) {
                if (messageListener != null) messageListener.onDisconnected("Connection timed out. Check server IP/port.");
                logger.warning("Connection timeout: " + e.getMessage());
            } catch (UnknownHostException e) {
                if (messageListener != null) messageListener.onDisconnected("Unknown host: " + serverIP);
                logger.warning("Unknown host: " + e.getMessage());
            } catch (IOException e) {
                if (messageListener != null) messageListener.onDisconnected("Network error: " + e.getMessage());
                logger.severe("IO error during connect: " + e.getMessage());
            }
        }, "ConnectThread").start();
    }

    /** Background thread that continuously reads messages from server */
    private void startListenerThread() {
        listenerThread = new Thread(() -> {
            try {
                String line;
                while (connected && (line = reader.readLine()) != null) {
                    final String msg = line;
                    if (msg.startsWith("USERLIST:")) {
                        // Parse user list update
                        String usersRaw = msg.substring(9);
                        String[] users = usersRaw.isEmpty() ? new String[0] : usersRaw.split(",");
                        if (messageListener != null) messageListener.onUserListUpdated(users);
                    } else {
                        if (messageListener != null) messageListener.onMessageReceived(msg);
                    }
                }
            } catch (SocketException e) {
                if (connected) {
                    if (messageListener != null) messageListener.onDisconnected("Connection lost.");
                }
            } catch (IOException e) {
                if (connected) {
                    logger.warning("Listener IO error: " + e.getMessage());
                    if (messageListener != null) messageListener.onDisconnected("Network error.");
                }
            } finally {
                closeConnection();
            }
        }, "ListenerThread");
        listenerThread.setDaemon(true);
        listenerThread.start();
    }

    /** Send a regular chat message */
    public void sendMessage(String message) {
        if (connected && writer != null) {
            sendRaw(message);
        }
    }

    /** Send a private message: /msg username text */
    public void sendPrivateMessage(String targetUser, String message) {
        sendMessage("/msg " + targetUser + " " + message);
    }

    /** Request list of online users */
    public void requestUserList() {
        sendMessage("/list");
    }

    /** Gracefully disconnect */
    public void disconnect() {
        if (connected) {
            sendRaw("/quit");
            connected = false;
            closeConnection();
        }
    }

    /** Send raw string to server */
    private void sendRaw(String text) {
        if (writer != null) writer.println(text);
    }

    /** Close all resources */
    private void closeConnection() {
        connected = false;
        try {
            if (reader != null) reader.close();
            if (writer != null) writer.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException e) {
            logger.warning("Error closing client: " + e.getMessage());
        }
    }

    public boolean isConnected() { return connected; }
    public String getUsername() { return username; }
    public String getServerIP() { return serverIP; }
    public int getServerPort() { return serverPort; }
}
