package client;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * ClientGUI - Full-featured Swing chat client interface.
 * Features: message area, online users panel, private messaging,
 * file transfer, chat history saving, status indicator.
 *
 * @author SPC 2206 - Case Study 3
 */
public class ClientGUI extends JFrame implements ChatClient.MessageListener {

    private ChatClient chatClient;

    // UI Components
    private JTextPane chatArea;
    private JTextField messageField;
    private JButton sendButton;
    private JButton connectButton;
    private JList<String> userList;
    private DefaultListModel<String> userListModel;
    private JLabel statusLabel;
    private JLabel connectionIndicator;
    private JTextField serverIPField;
    private JTextField portField;
    private JTextField usernameField;

    // Chat history
    private StringBuilder chatHistory;
    private boolean connected = false;

    // Colors for message styling
    private static final Color MY_MSG_COLOR    = new Color(0, 100, 200);
    private static final Color OTHER_MSG_COLOR = new Color(40, 40, 40);
    private static final Color SERVER_COLOR    = new Color(150, 0, 150);
    private static final Color PM_COLOR        = new Color(180, 100, 0);
    private static final Color BG_DARK         = new Color(245, 247, 250);

    public ClientGUI() {
        chatHistory = new StringBuilder();
        initComponents();
    }

    private void initComponents() {
        setTitle("KYU Chat - Kirinyaga University Messenger");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(850, 600);
        setMinimumSize(new Dimension(700, 500));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(0, 0));

        // ── Top: Connection Bar ───────────────────────────────────
        JPanel connectionBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        connectionBar.setBackground(new Color(28, 42, 74));
        connectionBar.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));

        connectionIndicator = new JLabel("●");
        connectionIndicator.setForeground(Color.RED);
        connectionIndicator.setFont(new Font("Dialog", Font.BOLD, 16));

        JLabel ipLabel  = makeLabel("Server IP:", Color.LIGHT_GRAY);
        serverIPField   = makeTextField("localhost", 10);
        JLabel portLabel = makeLabel("Port:", Color.LIGHT_GRAY);
        portField       = makeTextField("5000", 5);
        JLabel userLabel = makeLabel("Username:", Color.LIGHT_GRAY);
        usernameField   = makeTextField("", 10);

        connectButton = new JButton("Connect");
        styleButton(connectButton, new Color(46, 204, 113), Color.WHITE);

        connectionBar.add(connectionIndicator);
        connectionBar.add(ipLabel);
        connectionBar.add(serverIPField);
        connectionBar.add(portLabel);
        connectionBar.add(portField);
        connectionBar.add(userLabel);
        connectionBar.add(usernameField);
        connectionBar.add(connectButton);
        add(connectionBar, BorderLayout.NORTH);

        // ── Center: Chat Area ─────────────────────────────────────
        chatArea = new JTextPane();
        chatArea.setEditable(false);
        chatArea.setBackground(Color.WHITE);
        chatArea.setFont(new Font("SansSerif", Font.PLAIN, 13));
        chatArea.setMargin(new Insets(8, 10, 8, 10));

        JScrollPane chatScroll = new JScrollPane(chatArea);
        chatScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        chatScroll.setBorder(BorderFactory.createEmptyBorder());

        // ── Right: Online Users ───────────────────────────────────
        userListModel = new DefaultListModel<>();
        userList = new JList<>(userListModel);
        userList.setFont(new Font("SansSerif", Font.PLAIN, 13));
        userList.setBackground(new Color(250, 250, 255));
        userList.setSelectionBackground(new Color(200, 220, 255));
        userList.setCellRenderer(new UserListCellRenderer());

        JScrollPane userScroll = new JScrollPane(userList);
        userScroll.setPreferredSize(new Dimension(160, 0));

        JPanel usersPanel = new JPanel(new BorderLayout());
        usersPanel.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(new Color(180, 190, 220)),
            "Online Users", TitledBorder.CENTER, TitledBorder.TOP,
            new Font("SansSerif", Font.BOLD, 11), new Color(60, 80, 140)
        ));
        usersPanel.add(userScroll, BorderLayout.CENTER);

        // Private message button
        JButton pmButton = new JButton("Private Msg");
        styleButton(pmButton, new Color(100, 149, 237), Color.WHITE);
        pmButton.setFont(new Font("SansSerif", Font.PLAIN, 11));
        usersPanel.add(pmButton, BorderLayout.SOUTH);
        pmButton.addActionListener(e -> openPrivateMessageDialog());

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, chatScroll, usersPanel);
        splitPane.setResizeWeight(0.80);
        splitPane.setDividerSize(4);
        add(splitPane, BorderLayout.CENTER);

        // ── Bottom: Input Bar ─────────────────────────────────────
        JPanel bottomPanel = new JPanel(new BorderLayout(5, 0));
        bottomPanel.setBorder(new EmptyBorder(6, 8, 6, 8));
        bottomPanel.setBackground(BG_DARK);

        messageField = new JTextField();
        messageField.setFont(new Font("SansSerif", Font.PLAIN, 13));
        messageField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(180, 190, 210)),
            new EmptyBorder(5, 8, 5, 8)
        ));
        messageField.setEnabled(false);
        messageField.setToolTipText("Type a message... Use /msg <user> <text> for private | /list | /quit");

        sendButton = new JButton("Send ▶");
        styleButton(sendButton, new Color(28, 42, 74), Color.WHITE);
        sendButton.setEnabled(false);

        JButton saveButton = new JButton("💾 Save Chat");
        saveButton.setFont(new Font("SansSerif", Font.PLAIN, 11));
        saveButton.addActionListener(e -> saveChatHistory());

        JButton fileButton = new JButton("📎 Send File");
        fileButton.setFont(new Font("SansSerif", Font.PLAIN, 11));
        fileButton.addActionListener(e -> openFileTransfer());

        JPanel actionBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        actionBtns.setOpaque(false);
        actionBtns.add(fileButton);
        actionBtns.add(saveButton);

        statusLabel = new JLabel("Not connected");
        statusLabel.setFont(new Font("SansSerif", Font.ITALIC, 11));
        statusLabel.setForeground(Color.GRAY);

        bottomPanel.add(actionBtns, BorderLayout.WEST);
        bottomPanel.add(messageField, BorderLayout.CENTER);
        bottomPanel.add(sendButton, BorderLayout.EAST);

        JPanel statusBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        statusBar.setBackground(new Color(235, 237, 242));
        statusBar.add(statusLabel);
        bottomPanel.add(statusBar, BorderLayout.SOUTH);

        add(bottomPanel, BorderLayout.SOUTH);

        // ── Event Listeners ───────────────────────────────────────
        connectButton.addActionListener(e -> toggleConnection());
        sendButton.addActionListener(e -> sendMessage());
        messageField.addActionListener(e -> sendMessage());

        // Double-click user to PM
        userList.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) openPrivateMessageDialog();
            }
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (connected) {
                    int confirm = JOptionPane.showConfirmDialog(ClientGUI.this,
                        "Disconnect and exit?", "Confirm Exit", JOptionPane.YES_NO_OPTION);
                    if (confirm != JOptionPane.YES_OPTION) return;
                }
                if (chatClient != null) chatClient.disconnect();
                System.exit(0);
            }
        });
    }

    /** Connect or disconnect based on current state */
    private void toggleConnection() {
        if (connected) {
            if (chatClient != null) chatClient.disconnect();
        } else {
            String ip       = serverIPField.getText().trim();
            String portStr  = portField.getText().trim();
            String username = usernameField.getText().trim();

            if (ip.isEmpty() || portStr.isEmpty() || username.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                    "Please fill in Server IP, Port, and Username.", "Missing Info",
                    JOptionPane.WARNING_MESSAGE);
                return;
            }

            int port;
            try {
                port = Integer.parseInt(portStr);
                if (port < 1 || port > 65535) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Port must be a number (1-65535).");
                return;
            }

            setStatus("Connecting to " + ip + ":" + port + "...");
            connectButton.setEnabled(false);
            chatClient = new ChatClient(ip, port);
            chatClient.connect(username, this);
        }
    }

    /** Send message from input field */
    private void sendMessage() {
        String msg = messageField.getText().trim();
        if (msg.isEmpty() || !connected) return;
        chatClient.sendMessage(msg);
        messageField.setText("");
    }

    /** Open dialog to send a private message */
    private void openPrivateMessageDialog() {
        String selectedUser = userList.getSelectedValue();
        if (selectedUser == null || selectedUser.equals(chatClient.getUsername())) {
            JOptionPane.showMessageDialog(this,
                "Select another user from the list first.", "Private Message",
                JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String msg = JOptionPane.showInputDialog(this,
            "Private message to " + selectedUser + ":", "Private Message",
            JOptionPane.PLAIN_MESSAGE);

        if (msg != null && !msg.trim().isEmpty()) {
            chatClient.sendPrivateMessage(selectedUser, msg.trim());
        }
    }

    /** Save chat history to a .txt file */
    private void saveChatHistory() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("chat_history_" +
            new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date()) + ".txt"));
        int result = chooser.showSaveDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            try (PrintWriter pw = new PrintWriter(new FileWriter(chooser.getSelectedFile()))) {
                pw.print(chatHistory.toString());
                JOptionPane.showMessageDialog(this, "Chat history saved successfully!");
            } catch (IOException e) {
                JOptionPane.showMessageDialog(this, "Failed to save: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /** Open file transfer dialog (simulated) */
    private void openFileTransfer() {
        if (!connected) { JOptionPane.showMessageDialog(this, "Connect first."); return; }
        String target = userList.getSelectedValue();
        if (target == null) {
            JOptionPane.showMessageDialog(this, "Select a user to send file to.");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File file = chooser.getSelectedFile();
            // Simulate file transfer notification
            chatClient.sendMessage("/msg " + target + " [FILE TRANSFER REQUEST]: " + file.getName() +
                " (" + (file.length() / 1024) + " KB)");
            appendMessage("You sent file transfer request for: " + file.getName(), MY_MSG_COLOR, false);
        }
    }

    // ── MessageListener Callbacks ─────────────────────────────────

    @Override
    public void onConnected(String username) {
        SwingUtilities.invokeLater(() -> {
            connected = true;
            connectButton.setText("Disconnect");
            connectButton.setEnabled(true);
            connectionIndicator.setForeground(new Color(46, 204, 113));
            messageField.setEnabled(true);
            sendButton.setEnabled(true);
            serverIPField.setEnabled(false);
            portField.setEnabled(false);
            usernameField.setEnabled(false);
            setStatus("Connected as: " + username);
            setTitle("KYU Chat - " + username);
            appendMessage("Connected to server. Welcome, " + username + "!", SERVER_COLOR, false);
            appendMessage("Commands: /msg <user> <text>  |  /list  |  /quit", SERVER_COLOR, false);
        });
    }

    @Override
    public void onDisconnected(String reason) {
        SwingUtilities.invokeLater(() -> {
            connected = false;
            connectButton.setText("Connect");
            connectButton.setEnabled(true);
            connectionIndicator.setForeground(Color.RED);
            messageField.setEnabled(false);
            sendButton.setEnabled(false);
            serverIPField.setEnabled(true);
            portField.setEnabled(true);
            usernameField.setEnabled(true);
            userListModel.clear();
            setStatus("Disconnected: " + reason);
            appendMessage("Disconnected: " + reason, Color.RED, false);
        });
    }

    @Override
    public void onAuthFailed(String reason) {
        SwingUtilities.invokeLater(() -> {
            connectButton.setEnabled(true);
            JOptionPane.showMessageDialog(this, reason, "Authentication Failed",
                JOptionPane.ERROR_MESSAGE);
            setStatus("Authentication failed.");
        });
    }

    @Override
    public void onMessageReceived(String message) {
        SwingUtilities.invokeLater(() -> {
            Color color;
            boolean bold = false;
            String myName = chatClient != null ? chatClient.getUsername() : "";

            if (message.contains("SERVER") || message.startsWith("[")) {
                if (message.contains("[PM")) {
                    color = PM_COLOR;
                } else if (message.contains(myName + ":")) {
                    color = MY_MSG_COLOR;
                    bold = true;
                } else {
                    color = OTHER_MSG_COLOR;
                }
            } else {
                color = SERVER_COLOR;
            }
            appendMessage(message, color, bold);
        });
    }

    @Override
    public void onUserListUpdated(String[] users) {
        SwingUtilities.invokeLater(() -> {
            userListModel.clear();
            for (String user : users) {
                if (!user.isEmpty()) userListModel.addElement(user);
            }
        });
    }

    // ── Helper Methods ────────────────────────────────────────────

    /** Append a styled message to the chat pane */
    private void appendMessage(String message, Color color, boolean bold) {
        StyledDocument doc = chatArea.getStyledDocument();
        Style style = chatArea.addStyle("style", null);
        StyleConstants.setForeground(style, color);
        StyleConstants.setBold(style, bold);
        StyleConstants.setFontSize(style, 13);
        try {
            doc.insertString(doc.getLength(), message + "\n", style);
        } catch (BadLocationException e) {
            e.printStackTrace();
        }
        // Auto scroll
        chatArea.setCaretPosition(doc.getLength());
        chatHistory.append(message).append("\n");
    }

    private void setStatus(String text) {
        statusLabel.setText(text);
    }

    private JLabel makeLabel(String text, Color fg) {
        JLabel lbl = new JLabel(text);
        lbl.setForeground(fg);
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
        return lbl;
    }

    private JTextField makeTextField(String defaultText, int cols) {
        JTextField field = new JTextField(defaultText, cols);
        field.setFont(new Font("SansSerif", Font.PLAIN, 12));
        return field;
    }

    private void styleButton(JButton btn, Color bg, Color fg) {
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    /** Custom cell renderer for online users list */
    private static class UserListCellRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean isSelected, boolean cellHasFocus) {
            JLabel label = (JLabel) super.getListCellRendererComponent(
                list, value, index, isSelected, cellHasFocus);
            label.setText("● " + value);
            label.setForeground(isSelected ? Color.WHITE : new Color(30, 130, 30));
            label.setBorder(new EmptyBorder(3, 8, 3, 8));
            return label;
        }
    }

    public static void main(String[] args) {
        // Set system look and feel
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            ClientGUI gui = new ClientGUI();
            gui.setVisible(true);
        });
    }
}
