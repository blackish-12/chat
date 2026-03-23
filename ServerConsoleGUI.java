package server;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;

/**
 * ServerConsoleGUI - Swing-based server control panel.
 * Displays connected clients, live logs, and server controls.
 *
 * @author SPC 2206 - Case Study 3
 */
public class ServerConsoleGUI extends JFrame {

    private ChatServer server;
    private JTextArea logArea;
    private JLabel statusLabel;
    private JLabel clientCountLabel;
    private JButton stopButton;
    private JTextField broadcastField;

    public ServerConsoleGUI(ChatServer server) {
        this.server = server;
        initComponents();
    }

    private void initComponents() {
        setTitle("KYU Chat Server - Control Console");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setSize(700, 500);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(5, 5));

        // ── Top: Status Bar ──────────────────────────────────────
        JPanel statusPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        statusPanel.setBackground(new Color(30, 30, 30));

        statusLabel = new JLabel("● SERVER RUNNING  |  Port: " + server.getPort());
        statusLabel.setForeground(new Color(50, 205, 50));
        statusLabel.setFont(new Font("Monospaced", Font.BOLD, 13));

        clientCountLabel = new JLabel("Clients: 0");
        clientCountLabel.setForeground(Color.CYAN);
        clientCountLabel.setFont(new Font("Monospaced", Font.PLAIN, 12));

        statusPanel.add(statusLabel);
        statusPanel.add(Box.createHorizontalStrut(20));
        statusPanel.add(clientCountLabel);
        add(statusPanel, BorderLayout.NORTH);

        // ── Center: Log Area ─────────────────────────────────────
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setBackground(new Color(15, 15, 15));
        logArea.setForeground(new Color(180, 255, 180));
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        logArea.setMargin(new Insets(5, 8, 5, 8));
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);

        JScrollPane scrollPane = new JScrollPane(logArea);
        scrollPane.setBorder(BorderFactory.createTitledBorder(
            BorderFactory.createLineBorder(Color.DARK_GRAY),
            "Server Log", TitledBorder.LEFT, TitledBorder.TOP,
            new Font("SansSerif", Font.BOLD, 11), Color.GRAY
        ));
        add(scrollPane, BorderLayout.CENTER);

        // ── Bottom: Controls ─────────────────────────────────────
        JPanel bottomPanel = new JPanel(new BorderLayout(5, 5));
        bottomPanel.setBorder(new EmptyBorder(5, 5, 5, 5));

        // Broadcast panel
        JPanel broadcastPanel = new JPanel(new BorderLayout(5, 0));
        JLabel broadcastLabel = new JLabel("Broadcast: ");
        broadcastField = new JTextField();
        JButton sendBtn = new JButton("Send");
        sendBtn.setBackground(new Color(0, 120, 215));
        sendBtn.setForeground(Color.WHITE);
        sendBtn.setFocusPainted(false);

        broadcastPanel.add(broadcastLabel, BorderLayout.WEST);
        broadcastPanel.add(broadcastField, BorderLayout.CENTER);
        broadcastPanel.add(sendBtn, BorderLayout.EAST);

        // Stop server button
        stopButton = new JButton("Stop Server");
        stopButton.setBackground(new Color(200, 50, 50));
        stopButton.setForeground(Color.WHITE);
        stopButton.setFocusPainted(false);
        stopButton.setFont(new Font("SansSerif", Font.BOLD, 12));

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnPanel.add(stopButton);

        bottomPanel.add(broadcastPanel, BorderLayout.CENTER);
        bottomPanel.add(btnPanel, BorderLayout.SOUTH);
        add(bottomPanel, BorderLayout.SOUTH);

        // ── Event Listeners ───────────────────────────────────────
        sendBtn.addActionListener(e -> sendBroadcast());
        broadcastField.addActionListener(e -> sendBroadcast());

        stopButton.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to stop the server?",
                "Confirm Stop", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                server.shutdown();
                System.exit(0);
            }
        });

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                int confirm = JOptionPane.showConfirmDialog(ServerConsoleGUI.this,
                    "Stop server and exit?", "Confirm Exit", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    server.shutdown();
                    System.exit(0);
                }
            }
        });

        // Refresh client count every 2 seconds
        Timer timer = new Timer(2000, e ->
            clientCountLabel.setText("Clients: " + server.getClientCount())
        );
        timer.start();
    }

    private void sendBroadcast() {
        String msg = broadcastField.getText().trim();
        if (!msg.isEmpty()) {
            server.broadcastMessage("SERVER-BROADCAST", msg, null);
            broadcastField.setText("");
        }
    }

    /** Thread-safe append to log area, auto-scrolls to bottom */
    public void appendLog(String message) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(message + "\n");
            // Auto scroll to bottom
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }
}
