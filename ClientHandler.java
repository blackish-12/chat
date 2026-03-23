package server;

import java.io.*;
import java.net.*;
import java.util.logging.*;

/**
 * ClientHandler - Handles a single client connection on the server.
 * Each connected client gets its own ClientHandler thread.
 * Processes commands: /msg, /list, /quit, and regular broadcast messages.
 *
 * @author SPC 2206 - Case Study 3
 */
public class ClientHandler implements Runnable {

    private Socket socket;
    private ChatServer server;
    private BufferedReader reader;
    private PrintWriter writer;
    private String username;
    private boolean authenticated;

    private static final Logger logger = Logger.getLogger(ClientHandler.class.getName());

    public ClientHandler(Socket socket, ChatServer server) {
        this.socket = socket;
        this.server = server;
        this.authenticated = false;
    }

    @Override
    public void run() {
        try {
            // Set up I/O streams
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            writer = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true);

            // Step 1: Authenticate (get username)
            if (!authenticate()) {
                closeConnection();
                return;
            }

            // Step 2: Process incoming messages
            String message;
            while ((message = reader.readLine()) != null) {
                handleMessage(message.trim());
            }

        } catch (SocketException e) {
            server.log("Client disconnected abruptly: " + username);
        } catch (IOException e) {
            server.log("I/O error with client " + username + ": " + e.getMessage());
            logger.warning("IOException for client " + username + ": " + e.getMessage());
        } finally {
            closeConnection();
        }
    }

    /** Negotiate username with client; reject duplicates or invalid names */
    private boolean authenticate() throws IOException {
        sendMessage("WELCOME: Enter your username (3-20 chars, letters/numbers/_):");
        int attempts = 0;
        while (attempts < 3) {
            String input = reader.readLine();
            if (input == null) return false;
            username = input.trim();

            if (server.registerClient(username, this)) {
                sendMessage("AUTH_SUCCESS: Welcome, " + username + "!");
                sendMessage("SERVER: Commands: /msg <user> <text>  |  /list  |  /quit");
                authenticated = true;
                return true;
            } else {
                if (!username.matches("[a-zA-Z0-9_]{3,20}")) {
                    sendMessage("AUTH_FAIL: Invalid username. Use 3-20 alphanumeric chars or _. Try again:");
                } else {
                    sendMessage("AUTH_FAIL: Username '" + username + "' is already taken. Try again:");
                }
                attempts++;
            }
        }
        sendMessage("AUTH_FAIL: Too many failed attempts. Disconnecting.");
        return false;
    }

    /** Route incoming message to appropriate handler */
    private void handleMessage(String message) {
        if (message.isEmpty()) return;

        if (message.startsWith("/msg ")) {
            handlePrivateMessage(message);
        } else if (message.equals("/list")) {
            sendMessage(server.getConnectedUsers());
        } else if (message.equals("/quit")) {
            sendMessage("SERVER: Goodbye, " + username + "!");
            closeConnection();
        } else if (message.startsWith("/")) {
            sendMessage("SERVER: Unknown command. Use /msg <user> <text>, /list, or /quit");
        } else {
            // Regular broadcast message
            server.broadcastMessage(username, message, null);
        }
    }

    /** Parse and forward private message: /msg <username> <message> */
    private void handlePrivateMessage(String input) {
        // Format: /msg targetUser messageText
        String[] parts = input.substring(5).split(" ", 2);
        if (parts.length < 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
            sendMessage("SERVER: Usage: /msg <username> <message>");
            return;
        }
        String targetUser = parts[0];
        String msgText = parts[1];

        if (targetUser.equals(username)) {
            sendMessage("SERVER: You cannot send a message to yourself.");
            return;
        }
        server.sendPrivateMessage(username, targetUser, msgText);
    }

    /** Send a message to this specific client */
    public synchronized void sendMessage(String message) {
        if (writer != null && !socket.isClosed()) {
            writer.println(message);
        }
    }

    /** Clean up resources and notify server */
    private void closeConnection() {
        try {
            if (authenticated) server.removeClient(username);
            if (reader != null) reader.close();
            if (writer != null) writer.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException e) {
            logger.warning("Error closing connection for " + username + ": " + e.getMessage());
        }
    }

    public String getUsername() { return username; }
    public String getClientAddress() {
        return socket.getInetAddress().getHostAddress();
    }
}
