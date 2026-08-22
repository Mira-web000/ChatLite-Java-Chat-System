package com.chatlite.ui.server;

import com.chatlite.server.ChatLiteServer;
import com.chatlite.server.RoomRegistry;
import com.chatlite.server.UserAccountStore;
import com.chatlite.server.UserSession;

import javax.swing.*;
import javax.swing.border.TitledBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import javax.swing.Timer;

public class ServerConsoleWindow extends JFrame
        implements RoomRegistry.RegistryListener, ChatLiteServer.ServerStatusListener {

    private ChatLiteServer server;
    private RoomRegistry registry;
    private int serverPort = ChatLiteServer.DEFAULT_PORT;
    private final UserAccountStore accountStore = UserAccountStore.getInstance();

    private static final String AUTO_LOG_FILE="server_logs.txt";
    
    private JLabel statusDot = new JLabel("●");
    private JLabel statusLabel = new JLabel("OFFLINE");
    private JLabel portLabel = new JLabel("PORT (TCP): ---");
    private JLabel uptimeLabel = new JLabel("Uptime: 00:00:00");
    private long startTimeMs = 0;
    private Timer uptimeTimer;

    private JTextField addUsernameField = new JTextField();
    private JTextField addPasswordField = new JTextField();
    private JButton btnCreateUser = new JButton("Create User");
    private DefaultListModel<String> existingUsersModel = new DefaultListModel<>();
    private JList<String> existingUsersList = new JList<>(existingUsersModel);
    private JButton btnDeleteUser = new JButton("Delete Selected");
    private JButton btnResetPassword = new JButton("Reset Password");

    private final java.util.List<String> allLogs = new ArrayList<>();

    private String[] sessionCols = {"Username", "Status", "IP Address"};
    private DefaultTableModel sessionsModel = new DefaultTableModel(sessionCols, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private JTable sessionsTable = new JTable(sessionsModel);
    private JButton btnKickUser = new JButton("Kick User");
    private JComboBox<String> broadcastInput = new JComboBox<>();

    private JTextArea systemLogs = new JTextArea(8, 30);
    private JButton btnClearLogs = new JButton("Clear Logs");
    private JButton btnSaveLogs = new JButton("Save Logs to .txt");

    private String[] mailboxCols = {"User", "Inbox", "Sent", "Archy Size"};
    private DefaultTableModel mailboxModel = new DefaultTableModel(mailboxCols, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private JTable mailboxTable = new JTable(mailboxModel);
    private JButton btnForceCleanup = new JButton("Force Cleanup Now (Archive > 30 days)");

    private JComboBox<String> maxMsgSizeBox = new JComboBox<>(
            new String[]{"16 KB", "32 KB", "64 KB", "128 KB"});
    private JComboBox<String> filterBox = new JComboBox<>(
            new String[]{"All", "INFO", "SEND", "AUTH", "ERROR"});
    private JButton btnApplySettings = new JButton("Apply Settings");
    private int maxMessageSizeBytes = 64 * 1024;

    private static final SimpleDateFormat LOG_FMT = new SimpleDateFormat("HH:mm:ss");
    private static final Color COLOR_ONLINE = new Color(0, 180, 0);
    private static final Color COLOR_OFFLINE = new Color(200, 60, 60);

    private static final Color BG_MAIN = Color.WHITE;
    private static final Color BG_PANEL = Color.WHITE;
    private static final Color BG_FIELD = Color.WHITE;
    private static final Color ACCENT = new Color(0, 122, 204);
    private static final Color FG_TEXT = Color.BLACK;
    private static final Color TITLE_RED = new Color(200, 40, 40);
    private static final Color GRID_COLOR = new Color(180, 180, 180);

    public ServerConsoleWindow() {
        super("ChatLite Server Console - [STOPPED]");
        registry = new RoomRegistry();
        registry.setListener(this);

        buildUI();
        applyTheme();
        loadExistingUsers();

        setSize(1000, 680);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { shutdownAndExit(); }
        });
        setLocationRelativeTo(null);
        wireEvents();
    }

    private void buildUI() {
        setLayout(new BorderLayout(0, 0));
        getContentPane().setBackground(BG_MAIN);

        add(buildTopBar(), BorderLayout.NORTH);

        JSplitPane centerRight = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                buildCenterPanel(), buildRightPanel());
        centerRight.setDividerLocation(560);

        JSplitPane leftMain = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                buildLeftPanel(), centerRight);
        leftMain.setDividerLocation(200);

        add(leftMain, BorderLayout.CENTER);
        add(buildBottomLogs(), BorderLayout.SOUTH);
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        bar.setBackground(BG_MAIN);
        bar.setBorder(BorderFactory.createEtchedBorder());

        statusDot.setForeground(COLOR_OFFLINE);
        statusDot.setFont(new Font("SansSerif", Font.BOLD, 16));

        bar.add(new JLabel("SERVER STATUS: "));
        bar.add(statusDot);
        bar.add(statusLabel);
        bar.add(new JSeparator(JSeparator.VERTICAL));
        bar.add(portLabel);
        bar.add(new JSeparator(JSeparator.VERTICAL));
        bar.add(uptimeLabel);
        bar.add(Box.createHorizontalStrut(30));

        JButton btnStart = new JButton("▶ Start Server");
        JButton btnStop = new JButton("■ Stop Server");
        styleButton(btnStart);
        styleDangerButton(btnStop);

        btnStart.addActionListener(e -> startServer());
        btnStop.addActionListener(e -> stopServer());

        bar.add(btnStart);
        bar.add(btnStop);
        return bar;
    }

    private JPanel buildLeftPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setBackground(BG_PANEL);
        panel.setBorder(redTitle("USER MANAGEMENT"));
        panel.setPreferredSize(new Dimension(200, 0));

        JPanel addSection = new JPanel(new GridLayout(5, 1, 2, 2));
        addSection.setBackground(BG_PANEL);
        addSection.add(new JLabel("Username:"));
        addSection.add(addUsernameField);
        addSection.add(new JLabel("Password:"));
        addSection.add(addPasswordField);
        addSection.add(btnCreateUser);

        JPanel existingSection = new JPanel(new BorderLayout(0, 2));
        existingSection.setBackground(BG_PANEL);
        existingSection.setBorder(redTitle("Existing Users:"));
        existingSection.add(new JScrollPane(existingUsersList), BorderLayout.CENTER);

        JPanel delRow = new JPanel(new GridLayout(2, 1, 2, 2));
        delRow.setBackground(BG_PANEL);
        delRow.add(btnDeleteUser);
        delRow.add(btnResetPassword);

        panel.add(addSection, BorderLayout.NORTH);
        panel.add(existingSection, BorderLayout.CENTER);
        panel.add(delRow, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildCenterPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setBackground(BG_PANEL);

        JPanel sessPanel = new JPanel(new BorderLayout(0, 2));
        sessPanel.setBackground(BG_PANEL);
        sessPanel.setBorder(redTitle("ACTIVE SESSIONS & ROSTER"));
        sessionsTable.setFillsViewportHeight(true);
        sessionsTable.getTableHeader().setReorderingAllowed(false);
        sessPanel.add(new JScrollPane(sessionsTable), BorderLayout.CENTER);

        JPanel kickRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        kickRow.setBackground(BG_PANEL);
        kickRow.add(btnKickUser);

        broadcastInput.setEditable(true);
        broadcastInput.addItem("Send Broadcast Msg...");
        broadcastInput.setPreferredSize(new Dimension(200, 24));

        JButton btnBroadcast = new JButton("Send");
        styleButton(btnBroadcast);
        btnBroadcast.addActionListener(e -> broadcastMessage());

        kickRow.add(broadcastInput);
        kickRow.add(btnBroadcast);
        sessPanel.add(kickRow, BorderLayout.SOUTH);

        panel.add(sessPanel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildRightPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setBackground(BG_PANEL);

        JPanel mailboxPanel = new JPanel(new BorderLayout(0, 2));
        mailboxPanel.setBackground(BG_PANEL);
        mailboxPanel.setBorder(redTitle("MAILBOX STATISTICS (Real-Time)"));
        mailboxTable.setFillsViewportHeight(true);
        mailboxPanel.add(new JScrollPane(mailboxTable), BorderLayout.CENTER);
        mailboxPanel.add(btnForceCleanup, BorderLayout.SOUTH);

        JPanel configPanel = new JPanel(new GridLayout(6, 1, 2, 4));
        configPanel.setBackground(BG_PANEL);
        configPanel.setBorder(redTitle("SYSTEM LOGS"));
        configPanel.add(new JLabel("Max Message Size:"));
        maxMsgSizeBox.setSelectedItem("64 KB");
        configPanel.add(maxMsgSizeBox);
        configPanel.add(new JLabel("Filter:"));
        configPanel.add(filterBox);
        configPanel.add(new JLabel(""));
        configPanel.add(btnApplySettings);

        JSplitPane rightSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, mailboxPanel, configPanel);
        rightSplit.setDividerLocation(300);
        rightSplit.setBackground(BG_MAIN);

        panel.add(rightSplit, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildBottomLogs() {
        JPanel panel = new JPanel(new BorderLayout(4, 2));
        panel.setBackground(BG_PANEL);
        panel.setBorder(redTitle("SYSTEM LOGS (Live Stream)"));

        systemLogs.setEditable(false);
        systemLogs.setFont(new Font("Monospaced", Font.PLAIN, 11));
        systemLogs.setBackground(Color.BLACK);
        systemLogs.setForeground(new Color(0, 220, 80));
        panel.add(new JScrollPane(systemLogs), BorderLayout.CENTER);

        JPanel logBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 2));
        logBtns.setBackground(BG_PANEL);
        logBtns.add(btnClearLogs);
        logBtns.add(btnSaveLogs);
        logBtns.add(new JLabel("○ ○ ○"));
        panel.add(logBtns, BorderLayout.SOUTH);

        return panel;
    }
    private void styleDangerButton(JButton b) {
    b.setBackground(new Color(220, 80, 80));
    b.setForeground(Color.WHITE);
    b.setFocusPainted(false);
    b.setOpaque(true);
    b.setBorderPainted(false);
}

    private void applyTheme() {
        getContentPane().setBackground(BG_MAIN);
        styleComponentTree(getContentPane());

        styleButton(btnCreateUser);
        
        styleButton(btnResetPassword);
        
        styleDangerButton(btnClearLogs);
        styleButton(btnSaveLogs);
        styleButton(btnForceCleanup);
        styleButton(btnApplySettings);
        styleDangerButton(btnDeleteUser);
styleDangerButton(btnKickUser);

        styleField(addUsernameField);
        styleField(addPasswordField);

        styleCombo(maxMsgSizeBox);
        styleCombo(filterBox);
        styleCombo(broadcastInput);

        existingUsersList.setBackground(BG_FIELD);
        existingUsersList.setForeground(FG_TEXT);
        existingUsersList.setSelectionBackground(ACCENT);
        existingUsersList.setSelectionForeground(Color.WHITE);

        sessionsTable.setBackground(BG_FIELD);
        sessionsTable.setForeground(FG_TEXT);
        sessionsTable.setGridColor(GRID_COLOR);
        sessionsTable.setSelectionBackground(ACCENT);
        sessionsTable.setSelectionForeground(Color.WHITE);
        sessionsTable.getTableHeader().setBackground(Color.WHITE);
        sessionsTable.getTableHeader().setForeground(FG_TEXT);

        mailboxTable.setBackground(BG_FIELD);
        mailboxTable.setForeground(FG_TEXT);
        mailboxTable.setGridColor(GRID_COLOR);
        mailboxTable.setSelectionBackground(ACCENT);
        mailboxTable.setSelectionForeground(Color.WHITE);
        mailboxTable.getTableHeader().setBackground(Color.WHITE);
        mailboxTable.getTableHeader().setForeground(FG_TEXT);

        systemLogs.setBackground(Color.BLACK);
        systemLogs.setForeground(new Color(0, 220, 80));
        systemLogs.setCaretColor(Color.WHITE);

        statusLabel.setForeground(FG_TEXT);
        portLabel.setForeground(FG_TEXT);
        uptimeLabel.setForeground(FG_TEXT);
    }

    private TitledBorder redTitle(String title) {
        TitledBorder border = new TitledBorder(title);
        border.setTitleColor(TITLE_RED);
        return border;
    }

    private void styleComponentTree(Component c) {
        if (c instanceof JPanel) {
            c.setBackground(BG_MAIN);
            c.setForeground(FG_TEXT);
        }
        if (c instanceof JLabel) {
            c.setForeground(FG_TEXT);
        }
        if (c instanceof JScrollPane) {
            c.setBackground(BG_MAIN);
        }
        if (c instanceof JViewport) {
            c.setBackground(BG_FIELD);
        }
        if (c instanceof JSplitPane) {
            c.setBackground(BG_MAIN);
        }
        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) {
                styleComponentTree(child);
            }
        }
    }

    private void styleButton(JButton b) {
        b.setBackground(ACCENT);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBorderPainted(false);
    }

    private void styleField(JTextField f) {
        f.setBackground(Color.WHITE);
        f.setForeground(Color.BLACK);
        f.setCaretColor(Color.BLACK);
        f.setBorder(BorderFactory.createLineBorder(new Color(160, 160, 160)));
    }

    private void styleCombo(JComboBox<?> c) {
        c.setBackground(Color.WHITE);
        c.setForeground(Color.BLACK);
    }

    private void loadExistingUsers() {
        existingUsersModel.clear();
        for (String username : accountStore.getAllUsernames()) {
            existingUsersModel.addElement(username);
        }
    }

    private void wireEvents() {
        btnCreateUser.addActionListener(e -> {
            String name = addUsernameField.getText().trim();
            String password = addPasswordField.getText().trim();

            if (name.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Username and password are required.");
                return;
            }

            boolean created = accountStore.addUser(name, password);

            if (created) {
                if (!existingUsersModel.contains(name.toLowerCase())) {
                    existingUsersModel.addElement(name.toLowerCase());
                }
                addLog("INFO: Created user account: " + name.toLowerCase());
            } else {
                JOptionPane.showMessageDialog(this, "User already exists.");
                addLog("WARN: User '" + name.toLowerCase() + "' already exists.");
            }

            addUsernameField.setText("");
            addPasswordField.setText("");
        });

        btnDeleteUser.addActionListener(e -> {
            String sel = existingUsersList.getSelectedValue();
            if (sel != null) {
                boolean removed = accountStore.removeUser(sel);
                if (removed) {
                    existingUsersModel.removeElement(sel);
                    addLog("INFO: Deleted user: " + sel);
                } else {
                    JOptionPane.showMessageDialog(this, "Failed to delete user: " + sel);
                }
            }
        });

        btnResetPassword.addActionListener(e -> handleResetPassword());

        btnKickUser.addActionListener(e -> {
            int row = sessionsTable.getSelectedRow();
            if (row >= 0) {
                String username = (String) sessionsModel.getValueAt(row, 0);
                UserSession session = registry.findSession(username);
                if (session != null) {
                    session.send("KICKED You have been removed by the administrator.");
                    session.close();
                    registry.removeSession(username);
                    addLog("INFO: Kicked user: " + username);
                }
            }
        });

        btnClearLogs.addActionListener(e -> {
            allLogs.clear();
            systemLogs.setText("");
        });

        btnSaveLogs.addActionListener(e -> saveLogsToFile());

        btnForceCleanup.addActionListener(e -> addLog("INFO: Archive cleanup triggered."));

        btnApplySettings.addActionListener(e -> {
            String selected = (String) maxMsgSizeBox.getSelectedItem();

            if ("16 KB".equals(selected)) {
                maxMessageSizeBytes = 16 * 1024;
            } else if ("32 KB".equals(selected)) {
                maxMessageSizeBytes = 32 * 1024;
            } else if ("64 KB".equals(selected)) {
                maxMessageSizeBytes = 64 * 1024;
            } else if ("128 KB".equals(selected)) {
                maxMessageSizeBytes = 128 * 1024;
            }

            registry.setMaxMessageSizeBytes(maxMessageSizeBytes);
            applyLogFilter();
            addLog("INFO: Settings applied — MaxMsg: " + selected);
        });

        uptimeTimer = new Timer(1000, e -> {
            if (startTimeMs > 0) {
                long elapsed = (System.currentTimeMillis() - startTimeMs) / 1000;
                long h = elapsed / 3600;
                long m = (elapsed % 3600) / 60;
                long s = elapsed % 60;
                uptimeLabel.setText(String.format("Uptime: %02d:%02d:%02d", h, m, s));
            }
        });
        uptimeTimer.start();

        new Timer(2000, e -> refreshSessionsTable()).start();
    }

    private void startServer() {
        if (server != null && server.isRunning()) {
            JOptionPane.showMessageDialog(this, "Server is already running.");
            return;
        }

        String portStr = JOptionPane.showInputDialog(this, "Enter port:", serverPort);
        if (portStr == null) return;

        try {
            serverPort = Integer.parseInt(portStr.trim());
        } catch (NumberFormatException ignored) {}

        server = new ChatLiteServer(serverPort, registry);
        server.setStatusListener(this);
        server.startInBackground();
    }

    private void stopServer() {
        if (server != null) server.stop();
    }

    private void broadcastMessage() {
        Object item = broadcastInput.getEditor().getItem();
        if (item == null) return;

        String msg = item.toString().trim();
        if (msg.isEmpty()) return;

        registry.broadcastAll(msg);
        addLog("BROADCAST: " + msg);
        broadcastInput.getEditor().setItem("");
    }

    private void refreshSessionsTable() {
        SwingUtilities.invokeLater(() -> {
            sessionsModel.setRowCount(0);
            mailboxModel.setRowCount(0);

            for (UserSession s : registry.getAllSessions()) {
                String statusStr = s.getStatus().name();
                sessionsModel.addRow(new Object[]{
                        s.getUsername(), statusStr, s.getIpAddress()
                });

                long archSize = s.getArchivedBytes();
                String archStr = String.format("%.2f KB", archSize / 1024.0);

                mailboxModel.addRow(new Object[]{
                        s.getUsername(),
                        s.getMessagesReceived(),
                        s.getMessagesSent(),
                        archStr
                });
            }
        });
    }

  private void addLog(String message) {
    SwingUtilities.invokeLater(() -> {
        String time = LOG_FMT.format(new Date());
        String fullLog = "[" + time + "] " + message;

        allLogs.add(fullLog);
        applyLogFilter();

        appendLogToFile(fullLog);
    });
}
  
  
  
  private void appendLogToFile(String logLine) {
    try (java.io.PrintWriter pw = new java.io.PrintWriter(
            new java.io.FileWriter(AUTO_LOG_FILE, true))) {
        pw.println(logLine);
    } catch (java.io.IOException e) {
        systemLogs.append("[ERROR] Could not auto-save log: " + e.getMessage() + "\n");
    }
}

    private void applyLogFilter() {
        String selected = (String) filterBox.getSelectedItem();
        if (selected == null) selected = "All";

        systemLogs.setText("");

        for (String log : allLogs) {
            if ("All".equals(selected) || log.contains(selected + ":")) {
                systemLogs.append(log + "\n");
            }
        }

        systemLogs.setCaretPosition(systemLogs.getDocument().getLength());
    }

    private void saveLogsToFile() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new java.io.File("server_logs.txt"));

        if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            try (java.io.PrintWriter pw =
                         new java.io.PrintWriter(new java.io.FileWriter(chooser.getSelectedFile()))) {
                pw.print(systemLogs.getText());
                addLog("INFO: Logs saved to " + chooser.getSelectedFile().getName());
            } catch (java.io.IOException e) {
                addLog("ERROR: Could not save logs: " + e.getMessage());
            }
        }
    }

    @Override public void onUserJoined(String username, String ip) {
        addLog("AUTH: User '" + username + "' logged in from " + ip);
        refreshSessionsTable();
    }

    @Override public void onUserLeft(String username) {
        addLog("INFO: User '" + username + "' disconnected.");
        refreshSessionsTable();
    }

    @Override public void onMessageRouted(String room, String sender, String text) {
        addLog("SEND: Msg@" + room + " from " + sender + " → " + text);
    }

    @Override public void onPrivateMessage(String from, String to, String text) {
        addLog("SEND: PM from " + from + " → " + to + ": " + text);
    }

    @Override public void onLogEntry(String message) {
        addLog("INFO: " + message);
    }

    @Override public void onServerStarted(int port) {
        SwingUtilities.invokeLater(() -> {
            statusDot.setForeground(COLOR_ONLINE);
            statusLabel.setText("ONLINE");
            portLabel.setText("PORT (TCP): " + port);
            setTitle("ChatLite Server Console - [RUNNING]");
            startTimeMs = System.currentTimeMillis();
            addLog("INFO: Server started on TCP:" + port);
        });
    }

    @Override public void onServerStopped() {
        SwingUtilities.invokeLater(() -> {
            statusDot.setForeground(COLOR_OFFLINE);
            statusLabel.setText("OFFLINE");
            portLabel.setText("PORT (TCP): ---");
            setTitle("ChatLite Server Console - [STOPPED]");
            startTimeMs = 0;
            addLog("INFO: Server stopped.");
        });
    }

    @Override public void onClientAccepted(String ip) {
        addLog("AUTH: Incoming connection from " + ip);
    }

    private void handleResetPassword() {
        String username = existingUsersList.getSelectedValue();

        if (username == null || username.trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select a user first.");
            return;
        }

        String newPassword = JOptionPane.showInputDialog(this,
                "Enter new password for " + username + ":");

        if (newPassword == null) return;

        newPassword = newPassword.trim();
        if (newPassword.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Password cannot be empty.");
            return;
        }

        boolean ok = accountStore.resetPassword(username, newPassword);

        if (ok) {
            JOptionPane.showMessageDialog(this,
                    "Password reset successfully for " + username);
            addLog("INFO: Password reset for user: " + username);
        } else {
            JOptionPane.showMessageDialog(this,
                    "Failed to reset password for " + username);
        }
    }

    private void shutdownAndExit() {
        int confirm = JOptionPane.showConfirmDialog(this,
                "Stop server and exit?", "Confirm Exit", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            if (server != null) server.stop();
            dispose();
            System.exit(0);
        }
    }
    
    @Override
public void onUserStatusChanged(String username, UserSession.Status status) {
    addLog("INFO: Status changed for " + username + " → " + status);

    // 🔥 تحديث الجدول مباشرة
    SwingUtilities.invokeLater(() -> {
        for (int i = 0; i < sessionsModel.getRowCount(); i++) {
            String user = (String) sessionsModel.getValueAt(i, 0);

            if (user.equals(username)) {
                sessionsModel.setValueAt(status.name(), i, 1); // العمود 1 هو status
                break;
            }
        }
    });
}
}