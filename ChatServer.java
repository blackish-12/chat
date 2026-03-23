package server;

import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.*;

/**
 * ChatServer - Multi-threaded TCP/IP Chat Server
 * Handles multiple client connections concurrently using thread pool.
 * Supports broadcast messaging, private messaging, and user listing.
 *
 * @author SPC 2206 - Case Study 3
 */
public class ChatServer {

    private static final int DEFAULT_PORT = 5000;
    private static final int THREAD_POOL_SIZE = 20;
    private static final String LOG_FILE = "server_activity.log";

    private int port;
    private ServerSocket serverSocket;
    private ExecutorService threadPool;
    private boolean running;

    // Thread-safe map of username -> ClientHandler
    private final ConcurrentHashMap<String, ClientHandler> connectedClients;

    // Logger for server activities
    private static final Logger logger = Logger.getLogger(ChatServer.class.getName());

    // GUI reference (optional - for Server Console GUI)
    private ServerConsoleGUI consoleGUI;

    public ChatServer(int port) {
        this.port = port;
        this.connectedClients = new ConcurrentHashMap<>();
        this.threadPool = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
        setupLogger();
    }

    /** Configure file-based logger with timestamps */
    private void setupLogger() {
        try {
            FileHandler fileHandler = new FileHandler(LOG_FILE, true);
            fileHandler.setFormatter(new SimpleFormatter());
            logger.addHandler(fileHandler);
            logger.setLevel(Level.ALL);
        } catch (IOException e) {
            System.err.println("Could not set up logger: " + e.getMessage());
        }
    }

    /** Start the server and accept incoming connections */
    public void start() {
        try {
            serverSocket = new ServerSocket(port);
            running = true;
            log("Server started on port " + port);
            log("Waiting for client connections...");

            while (running) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    log("New connection from: " + clientSocket.getInetAddress().getHostAddress());
                    // Assign each client to a ClientHandler thread
                    ClientHandler handler = new ClientHandler(clientSocket, this);
                    threadPool.execute(handler);
                } catch (SocketException e) {
                    if (running) log("Socket error: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            log("Server error: " + e.getMessage());
            logger.severe("Server failed to start: " + e.getMessage());
        } finally {
            shutdown();
        }
    }

    /**
     * Register a newly authenticated client
     * @return false if username is already taken
     */
    public synchronized boolean registerClient(String username, ClientHandler handler) {
        // Validate username: no spaces, no special characters
        if (!username.matches("[a-zA-Z0-9_]{3,20}")) {
            return false;
        }
        if (connectedClients.containsKey(username)) {
            return false; // duplicate username
        }
        connectedClients.put(username, handler);
        log("User registered: " + username + " | Total users: " + connectedClients.size());
        broadcastMessage("SERVER", username + " has joined the chat!", null);
        broadcastUserList();
        return true;
    }

    /** Remove client on disconnect */
    public synchronized void removeClient(String username) {
        if (username != null && connectedClients.remove(username) != null) {
            log("User disconnected: " + username);
            broadcastMessage("SERVER", username + " has left the chat.", null);
            broadcastUserList();
        }
    }

    /** Send a message to ALL connected clients */
    public void broadcastMessage(String sender, String message, String excludeUser) {
        String formatted = formatMessage(sender, message);
        log("[BROADCAST] " + formatted);
        for (Map.Entry<String, ClientHandler> entry : connectedClients.entrySet()) {
            if (!entry.getKey().equals(excludeUser)) {
                entry.getValue().sendMessage(formatted);
            }
        }
        if (consoleGUI != null) consoleGUI.appendLog(formatted);
    }

    /** Send a private message from one user to another */
    public void sendPrivateMessage(String from, String to, String message) {
        ClientHandler recipient = connectedClients.get(to);
        if (recipient != null) {
            String pm = "[PM from " + from + "]: " + message;
            recipient.sendMessage(pm);
            // Echo back to sender
            ClientHandler sender = connectedClients.get(from);
            if (sender != null) sender.sendMessage("[PM to " + to + "]: " + message);
            log("[PRIVATE] " + from + " -> " + to + ": " + message);
        } else {
            ClientHandler sender = connectedClients.get(from);
            if (sender != null) sender.sendMessage("SERVER: User '" + to + "' not found.");
        }
    }

    /** Broadcast updated user list to all clients */
    public void broadcastUserList() {
        StringBuilder sb = new StringBuilder("USERLIST:");
        connectedClients.keySet().forEach(u -> sb.append(u).append(","));
        String list = sb.toString().replaceAll(",$", "");
        for (ClientHandler handler : connectedClients.values()) {
            handler.sendMessage(list);
        }
    }

    /** Get list of connected usernames as a formatted string */
    public String getConnectedUsers() {
        if (connectedClients.isEmpty()) return "No users online.";
        return "Online users: " + String.join(", ", connectedClients.keySet());
    }

    /** Format a chat message with timestamp */
    private String formatMessage(String sender, String message) {
        String timestamp = new SimpleDateFormat("HH:mm:ss").format(new Date());
        return "[" + timestamp + "] " + sender + ": " + message;
    }

    /** Log to console and file */
    public void log(String message) {
        String timestamp = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
        String logEntry = "[" + timestamp + "] " + message;
        System.out.println(logEntry);
        logger.info(message);
        if (consoleGUI != null) consoleGUI.appendLog(logEntry);
    }

    /** Gracefully shut down the server */
    public void shutdown() {
        running = false;
        try {
            broadcastMessage("SERVER", "Server is shutting down. Goodbye!", null);
            threadPool.shutdown();
            if (serverSocket != null && !serverSocket.isClosed()) serverSocket.close();
            log("Server shut down.");
        } catch (IOException e) {
            logger.warning("Error during shutdown: " + e.getMessage());
        }
    }

    public void setConsoleGUI(ServerConsoleGUI gui) {
        this.consoleGUI = gui;
    }

    public int getPort() { return port; }
    public int getClientCount() { return connectedClients.size(); }

    public static void main(String[] args) {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : DEFAULT_PORT;
        ChatServer server = new ChatServer(port);

        // Launch server with GUI
        javax.swing.SwingUtilities.invokeLater(() -> {
            ServerConsoleGUI gui = new ServerConsoleGUI(server);
            server.setConsoleGUI(gui);
            gui.setVisible(true);
        });

        // Start server in background thread
        new Thread(server::start).start();
    }
}
