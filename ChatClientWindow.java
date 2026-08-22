package com.chatlite.ui.client;

import com.chatlite.client.IncomingRouter;
import com.chatlite.client.ServerConnection;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import javax.swing.Timer;

public class ChatClientWindow extends JFrame implements IncomingRouter.ClientEventListener {

    private ServerConnection connection;
    private String myUsername;
    private String connectedHost = "";
    private int    connectedPort = 0;
    private String activeRoom    = null;

    private final Map<String, List<ChatEntry>> roomMessages = new LinkedHashMap<>();

    private DefaultListModel<String> roomListModel  = new DefaultListModel<>();
    private JList<String>            roomList        = new JList<>(roomListModel);
    private DefaultListModel<String> userListModel   = new DefaultListModel<>();
    private JList<String>            userList        = new JList<>(userListModel);
    private JButton                  btnRefreshUsers = new JButton("Refresh Users");

    private ButtonGroup  statusGroup      = new ButtonGroup();
    private JRadioButton rbActive         = new JRadioButton("Active", true);
    private JRadioButton rbBusy           = new JRadioButton("Busy",   false);
    private JRadioButton rbAway           = new JRadioButton("Away",   false);
    private JLabel       currentStatusLbl = new JLabel("Status: Active");

    private JTextPane  chatArea  = new JTextPane();
    private JTextField msgInput  = new JTextField();
    private JButton    btnSend   = new JButton("SEND");
    private JTextField searchBox = new JTextField();

    private JComboBox<String> pmTargetBox   = new JComboBox<>();
    private JTextArea         pmMessageArea = new JTextArea(3, 12);
    private JButton           btnSendPm     = new JButton("SEND");
    private JButton           btnClearPm    = new JButton("CLEAR");
    private JTextArea         pmInbox       = new JTextArea(6, 12);

    private JTextField statusBar = new JTextField("[Disconnected]");

    private JLabel connLabel      = new JLabel("NOT CONNECTED");
    private JComboBox<String> statusSelector = new JComboBox<>(
            new String[]{"Active", "Busy", "Away"});
    private JLabel sessionTimerLbl = new JLabel("Session: 00:00:00");
    private Timer  sessionTimer;
    private long   sessionStartMs  = 0;

    private final Set<String> knownRooms = new LinkedHashSet<>();

    private static final SimpleDateFormat TIME_FMT = new SimpleDateFormat("HH:mm:ss");

    // ===== COLOR PALETTE (Light/White theme like Server Console) =====
    private static final Color COLOR_BG        = new Color(245, 245, 245);  // خلفية رمادية فاتحة
    private static final Color COLOR_WHITE      = Color.WHITE;               // أبيض للبانلات
    private static final Color COLOR_HEADER_BG  = new Color(230, 230, 235); // هيدر رمادي خفيف
    private static final Color COLOR_HEADER_FG  = new Color(180, 30, 30);   // نص الهيدر أحمر (مثل السيرفر)
    private static final Color COLOR_TEXT       = new Color(30, 30, 30);     // نص داكن
    private static final Color COLOR_TEXT_GRAY  = new Color(100, 100, 100);  // نص ثانوي

    // أزرار أزرق (Send, Refresh, Connect, Join...)
    private static final Color COLOR_BTN_BLUE   = new Color(0, 102, 204);
    private static final Color COLOR_BTN_BLUE_H = new Color(0, 80, 170);
    private static final Color COLOR_BTN_FG      = Color.WHITE;

    // أزرار أحمر (Clear, Delete...)
    private static final Color COLOR_BTN_RED    = new Color(180, 30, 30);
    private static final Color COLOR_BTN_RED_H  = new Color(140, 20, 20);

    // حدود
    private static final Color COLOR_BORDER     = new Color(200, 200, 210);

    // ألوان نص Chat Area
    private static final Color COLOR_CHAT_ROOM   = new Color(0, 80, 180);
    private static final Color COLOR_CHAT_SENDER = new Color(0, 130, 60);
    private static final Color COLOR_CHAT_MSG    = new Color(30, 30, 30);
    private static final Color COLOR_CHAT_TIME   = new Color(150, 150, 150);

    private static class ChatEntry {
        final String room, sender, message, time;
        ChatEntry(String room, String sender, String message, String time) {
            this.room = room; this.sender = sender;
            this.message = message; this.time = time;
        }
        boolean matches(String query) {
            return sender.toLowerCase().contains(query) ||
                   message.toLowerCase().contains(query);
        }
    }


    public ChatClientWindow(ServerConnection conn, String username, String host, int port) {
        super("ChatLite Client - [" + username + "]");
        this.connection    = conn;
        this.myUsername    = username;
        this.connectedHost = host;
        this.connectedPort = port;

        IncomingRouter router = new IncomingRouter(this);
        conn.replaceHandler(router);

        buildUI();
        applyLightTheme();
        setSize(900, 620);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { exitGracefully(); }
        });
        setLocationRelativeTo(null);
        startSessionTimer();
        onWelcome();
    }


    public ChatClientWindow() {
        super("ChatLite Client");
        buildUI();
        applyLightTheme();
        setSize(900, 620);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) { exitGracefully(); }
        });
        setLocationRelativeTo(null);
        startSessionTimer();
    }


    private void startSessionTimer() {
        sessionStartMs = System.currentTimeMillis();
        sessionTimer = new Timer(1000, e -> {
            long elapsed = (System.currentTimeMillis() - sessionStartMs) / 1000;
            long h = elapsed / 3600, m = (elapsed % 3600) / 60, s = elapsed % 60;
            sessionTimerLbl.setText(String.format("Session: %02d:%02d:%02d", h, m, s));
        });
        sessionTimer.start();
    }


    private void buildUI() {
        setLayout(new BorderLayout(0, 0));
        add(buildTopBar(), BorderLayout.NORTH);

        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                buildLeftPanel(), buildCenterPanel());
        mainSplit.setDividerLocation(180);
        mainSplit.setDividerSize(4);

        JSplitPane outerSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                mainSplit, buildRightPanel());
        outerSplit.setDividerLocation(680);
        outerSplit.setDividerSize(4);

        add(outerSplit, BorderLayout.CENTER);
        add(buildStatusBar(), BorderLayout.SOUTH);
        wireEvents();
    }

    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(COLOR_WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, COLOR_BORDER),
            BorderFactory.createEmptyBorder(4, 8, 4, 8)
        ));

        JPanel leftInfo = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        leftInfo.setOpaque(false);
        connLabel.setFont(new Font("Monospaced", Font.PLAIN, 12));
        connLabel.setForeground(COLOR_TEXT);
        leftInfo.add(connLabel);
        sessionTimerLbl.setFont(new Font("Monospaced", Font.PLAIN, 11));
        sessionTimerLbl.setForeground(new Color(0, 130, 60));
        leftInfo.add(Box.createHorizontalStrut(14));
        leftInfo.add(sessionTimerLbl);
        bar.add(leftInfo, BorderLayout.WEST);

        JPanel rightBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightBar.setOpaque(false);
        rightBar.add(new JLabel("Status:"));
        statusSelector.setEnabled(false);
        statusSelector.setToolTipText("Use radio buttons in left panel to change status");
        rightBar.add(statusSelector);
        JButton btnConnect = new JButton("Connect...");
        styleBlueButton(btnConnect);
        btnConnect.addActionListener(e -> showConnectDialog());
        rightBar.add(btnConnect);
        bar.add(rightBar, BorderLayout.EAST);

        return bar;
    }

    private JPanel buildLeftPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(COLOR_WHITE);
        panel.setPreferredSize(new Dimension(180, 0));

        JPanel roomsSection = new JPanel(new BorderLayout());
        roomsSection.setBackground(COLOR_WHITE);
        roomsSection.add(headerLabel("CHAT ROOMS"), BorderLayout.NORTH);
        roomList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        roomList.setCellRenderer(new RoomCellRenderer());
        roomList.setBackground(COLOR_WHITE);
        roomList.setForeground(COLOR_TEXT);
        JScrollPane roomScroll = new JScrollPane(roomList);
        roomScroll.setBorder(BorderFactory.createLineBorder(COLOR_BORDER));
        roomsSection.add(roomScroll, BorderLayout.CENTER);

        JPanel usersSection = new JPanel(new BorderLayout());
        usersSection.setBackground(COLOR_WHITE);
        usersSection.add(headerLabel("ONLINE USERS"), BorderLayout.NORTH);
        userList.setCellRenderer(new UserCellRenderer());
        userList.setBackground(COLOR_WHITE);
        userList.setForeground(COLOR_TEXT);
        JScrollPane userScroll = new JScrollPane(userList);
        userScroll.setBorder(BorderFactory.createLineBorder(COLOR_BORDER));
        usersSection.add(userScroll, BorderLayout.CENTER);
        styleBlueButton(btnRefreshUsers);
        usersSection.add(btnRefreshUsers, BorderLayout.SOUTH);

        JPanel statusSection = new JPanel();
        statusSection.setBackground(COLOR_WHITE);
        statusSection.setLayout(new BoxLayout(statusSection, BoxLayout.Y_AXIS));
        statusSection.add(headerLabel("USER STATUS"));

        statusGroup.add(rbActive);
        statusGroup.add(rbBusy);
        statusGroup.add(rbAway);

        for (JRadioButton rb : new JRadioButton[]{rbActive, rbBusy, rbAway}) {
            rb.setFont(new Font("SansSerif", Font.PLAIN, 12));
            rb.setOpaque(false);
            rb.setFocusPainted(false);
            rb.setForeground(COLOR_TEXT);
            rb.setBorder(new EmptyBorder(2, 10, 2, 4));
            statusSection.add(rb);
        }
        currentStatusLbl.setFont(new Font("SansSerif", Font.ITALIC, 11));
        currentStatusLbl.setForeground(new Color(0, 130, 60));
        currentStatusLbl.setBorder(new EmptyBorder(2, 12, 4, 4));
        statusSection.add(currentStatusLbl);

        ActionListener radioAction = e -> {
    String sel = rbActive.isSelected() ? "ACTIVE" :
                 rbBusy.isSelected()   ? "BUSY"   : "AWAY";

    statusSelector.setSelectedItem(sel.substring(0,1) + sel.substring(1).toLowerCase());
    currentStatusLbl.setText("Status: " + sel);

    appendStatus("Status changed to: " + sel);

    // 🔥🔥🔥 هون الحل
    if (connection != null && connection.isConnected()) {
        connection.sendRaw("STATUS " + sel);
    }
};
        rbActive.addActionListener(radioAction);
        rbBusy.addActionListener(radioAction);
        rbAway.addActionListener(radioAction);

        JSplitPane leftSplit1 = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                roomsSection, usersSection);
        leftSplit1.setDividerLocation(200);
        leftSplit1.setBackground(COLOR_WHITE);

        JSplitPane leftSplit2 = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                leftSplit1, statusSection);
        leftSplit2.setDividerLocation(400);
        leftSplit2.setBackground(COLOR_WHITE);

        panel.add(leftSplit2, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildCenterPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setBackground(COLOR_WHITE);
        panel.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));

        JPanel msgPanel = new JPanel(new BorderLayout());
        msgPanel.setBackground(COLOR_WHITE);
        msgPanel.add(headerLabel("CHAT MESSAGES"), BorderLayout.NORTH);
        chatArea.setEditable(false);
        chatArea.setBackground(COLOR_WHITE);
        chatArea.setForeground(COLOR_TEXT);
        JScrollPane chatScroll = new JScrollPane(chatArea);
        chatScroll.setBorder(BorderFactory.createLineBorder(COLOR_BORDER));
        msgPanel.add(chatScroll, BorderLayout.CENTER);

        JPanel inputPanel = new JPanel(new BorderLayout());
        inputPanel.setBackground(COLOR_WHITE);
        inputPanel.add(headerLabel("MESSAGE INPUT"), BorderLayout.NORTH);
        msgInput.setToolTipText("Type message here...");
        msgInput.setBackground(COLOR_WHITE);
        msgInput.setForeground(COLOR_TEXT);
        msgInput.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(COLOR_BORDER),
            BorderFactory.createEmptyBorder(3, 5, 3, 5)
        ));

        styleBlueButton(btnSend);

        JPanel inputRow = new JPanel(new BorderLayout(4, 0));
        inputRow.setOpaque(false);
        inputRow.add(msgInput, BorderLayout.CENTER);
        inputRow.add(btnSend, BorderLayout.EAST);
        inputPanel.add(inputRow, BorderLayout.CENTER);

        JPanel searchPanel = new JPanel(new BorderLayout(4, 0));
        searchPanel.setOpaque(false);
        searchPanel.add(new JLabel("SEARCH:"), BorderLayout.WEST);
        searchBox.setToolTipText("Find by user/message...");
        searchBox.setBackground(COLOR_WHITE);
        searchBox.setForeground(COLOR_TEXT);
        searchBox.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(COLOR_BORDER),
            BorderFactory.createEmptyBorder(3, 5, 3, 5)
        ));
        searchPanel.add(searchBox, BorderLayout.CENTER);
        searchPanel.add(new JLabel("\uD83D\uDD0D"), BorderLayout.EAST);
        inputPanel.add(searchPanel, BorderLayout.SOUTH);

        JSplitPane centerSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                msgPanel, inputPanel);
        centerSplit.setDividerLocation(380);
        centerSplit.setBackground(COLOR_WHITE);
        panel.add(centerSplit, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildRightPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setBackground(COLOR_WHITE);
        panel.setPreferredSize(new Dimension(200, 0));
        panel.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 4));
        panel.add(headerLabel("PRIVATE MSG"), BorderLayout.NORTH);

        JPanel compose = new JPanel(new BorderLayout(0, 2));
        compose.setBackground(COLOR_WHITE);
        JPanel toRow = new JPanel(new BorderLayout(4, 0));
        toRow.setOpaque(false);
        toRow.add(new JLabel("To: "), BorderLayout.WEST);
        pmTargetBox.setEditable(true);
        pmTargetBox.setBackground(COLOR_WHITE);
        toRow.add(pmTargetBox, BorderLayout.CENTER);
        compose.add(toRow, BorderLayout.NORTH);

        JPanel msgLabelRow = new JPanel(new BorderLayout());
        msgLabelRow.setOpaque(false);
        msgLabelRow.add(new JLabel("Message:"), BorderLayout.NORTH);
        pmMessageArea.setLineWrap(true);
        pmMessageArea.setWrapStyleWord(true);
        pmMessageArea.setBackground(COLOR_WHITE);
        pmMessageArea.setForeground(COLOR_TEXT);
        pmMessageArea.setBorder(BorderFactory.createLineBorder(COLOR_BORDER));
        msgLabelRow.add(new JScrollPane(pmMessageArea), BorderLayout.CENTER);
        compose.add(msgLabelRow, BorderLayout.CENTER);

        styleBlueButton(btnSendPm);
        styleRedButton(btnClearPm);

        JPanel pmBtns = new JPanel(new GridLayout(1, 2, 4, 0));
        pmBtns.setOpaque(false);
        pmBtns.add(btnSendPm);
        pmBtns.add(btnClearPm);
        compose.add(pmBtns, BorderLayout.SOUTH);

        JPanel inboxPanel = new JPanel(new BorderLayout());
        inboxPanel.setBackground(COLOR_WHITE);
        inboxPanel.add(headerLabel("RECEIVED PMs"), BorderLayout.NORTH);
        pmInbox.setEditable(false);
        pmInbox.setLineWrap(true);
        pmInbox.setWrapStyleWord(true);
        pmInbox.setBackground(COLOR_WHITE);
        pmInbox.setForeground(COLOR_TEXT);
        JScrollPane inboxScroll = new JScrollPane(pmInbox);
        inboxScroll.setBorder(BorderFactory.createLineBorder(COLOR_BORDER));
        inboxPanel.add(inboxScroll, BorderLayout.CENTER);

        JSplitPane rightSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, compose, inboxPanel);
        rightSplit.setDividerLocation(220);
        rightSplit.setBackground(COLOR_WHITE);
        panel.add(rightSplit, BorderLayout.CENTER);
        return panel;
    }

    private JPanel buildStatusBar() {
        JPanel bar = new JPanel(new BorderLayout(4, 0));
        bar.setBackground(COLOR_HEADER_BG);
        bar.setBorder(new EmptyBorder(2, 6, 2, 6));
        statusBar.setEditable(false);
        statusBar.setFont(new Font("Monospaced", Font.PLAIN, 11));
        statusBar.setBackground(COLOR_HEADER_BG);
        statusBar.setForeground(COLOR_TEXT);
        statusBar.setBorder(BorderFactory.createEmptyBorder(0, 4, 0, 4));
        bar.add(statusBar, BorderLayout.CENTER);
        JLabel dots = new JLabel("\u25CB \u25CB \u25CB");
        dots.setForeground(COLOR_TEXT_GRAY);
        bar.add(dots, BorderLayout.EAST);
        return bar;
    }

    private void wireEvents() {
        ActionListener sendAction = e -> sendCurrentMessage();
        msgInput.addActionListener(sendAction);
        btnSend.addActionListener(sendAction);

        roomList.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    String sel = roomList.getSelectedValue();
                    if (sel != null) joinRoom(sel.split(" ")[0]);
                }
            }
        });

        roomList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                String sel = roomList.getSelectedValue();
                if (sel != null) switchRoomView(sel.split(" ")[0]);
            }
        });

        userList.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    String u = userList.getSelectedValue();
                    if (u != null) {
                       String cleanUser = u.replace("\u25CF ", "").trim();

int idx = cleanUser.indexOf(" (");
if (idx != -1) {
    cleanUser = cleanUser.substring(0, idx).trim();
}

pmTargetBox.setSelectedItem(cleanUser);
pmMessageArea.requestFocus();
                        pmMessageArea.requestFocus();
                    }
                }
            }
        });

        btnRefreshUsers.addActionListener(e -> {
            if (connection != null) {
                connection.requestUsers();
                connection.requestRooms();
            }
        });

        btnSendPm.addActionListener(e -> sendPrivateMessage());
        btnClearPm.addActionListener(e -> pmMessageArea.setText(""));

        searchBox.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e)  { applySearch(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e)  { applySearch(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { applySearch(); }
        });
    }

    private void sendCurrentMessage() {
        if (connection == null || !connection.isConnected()) {
            appendStatus("Cannot send message: Not connected to server.");
            return;
        }
        String text = msgInput.getText().trim();
        if (text.isEmpty()) return;
        if (activeRoom == null) {
            appendStatus("Join a room first (double-click a room name).");
            return;
        }
        connection.sendRoomMessage(activeRoom, text);
        msgInput.setText("");
        storeChatEntry(activeRoom, myUsername, text);
    }

    private void sendPrivateMessage() {
        String target = (String) pmTargetBox.getSelectedItem();
        if (target != null) target = target.trim();
        String text = pmMessageArea.getText().trim();
        if (target == null || target.isEmpty() || text.isEmpty() || connection == null) return;

        if (target.equalsIgnoreCase(myUsername)) {
            appendStatus("Cannot send a private message to yourself.");
            return;
        }

        connection.sendPrivateMessage(target, text);
        appendPmInbox("[You \u2192 " + target + "]: " + text);
        pmMessageArea.setText("");
    }

    private void joinRoom(String roomName) {
        if (connection == null) return;
        activeRoom = roomName;
        connection.sendJoin(roomName);
        setTitle("ChatLite Client - [" + myUsername + "] - " + roomName);
        appendStatus("Joining room: " + roomName);
        switchRoomView(roomName);
    }

    private void storeChatEntry(String room, String sender, String message) {
        String time = TIME_FMT.format(new Date());
        ChatEntry entry = new ChatEntry(room, sender, message, time);
        roomMessages.computeIfAbsent(room, k -> new ArrayList<>()).add(entry);

        boolean shouldRenderNow = room.equals(activeRoom) || "SERVER".equalsIgnoreCase(sender);

        if (shouldRenderNow) {
            String query = searchBox.getText().trim().toLowerCase();
            if (query.isEmpty() || entry.matches(query)) {
                renderEntry(entry);
            }
        }
    }

    private void storeBroadcastMessage(String message) {
        storeChatEntry("Broadcast", "SERVER", message);
    }

    private void switchRoomView(String roomName) {
        clearChatArea();
        String query = searchBox.getText().trim().toLowerCase();
        List<ChatEntry> history = roomMessages.getOrDefault(roomName, Collections.emptyList());
        for (ChatEntry e : history) {
            if (query.isEmpty() || e.matches(query)) renderEntry(e);
        }
    }

    private void rebuildChatArea(String query) {
        if (activeRoom == null) return;
        clearChatArea();
        List<ChatEntry> history = roomMessages.getOrDefault(activeRoom, Collections.emptyList());
        for (ChatEntry e : history) {
            if (query.isEmpty() || e.matches(query)) renderEntry(e);
        }
    }

    private void clearChatArea() {
        try {
            Document doc = chatArea.getDocument();
            doc.remove(0, doc.getLength());
        } catch (BadLocationException ignored) {}
    }

    private void applySearch() {
        String query = searchBox.getText().trim().toLowerCase();
        rebuildChatArea(query);
        if (!query.isEmpty()) appendStatus("Searching: \"" + query + "\"");
    }

    @Override public void onWelcome() {
        SwingUtilities.invokeLater(() -> {
            String info = connectedHost.isEmpty() ? "CONNECTED"
                    : "CONNECTED TO: " + connectedHost + ":" + connectedPort;
            connLabel.setText(info + "  |  " + myUsername);
            appendStatus("Welcome, " + myUsername + "!");
            if (connection != null) {
                connection.requestRooms();
                connection.requestUsers();
            }
        });
    }

    @Override public void onAuthFailed() {
        SwingUtilities.invokeLater(() -> {
            connLabel.setText("AUTH FAILED — NOT CONNECTED");
            appendStatus("Authentication failed.");
        });
    }

    @Override public void onJoined(String room) {
        SwingUtilities.invokeLater(() -> appendStatus("Joined room: " + room));
    }

    @Override public void onRoomMessage(String room, String senderName, String message) {
        SwingUtilities.invokeLater(() -> storeChatEntry(room, senderName, message));
    }

    @Override public void onPrivateMessage(String fromUser, String message) {
        SwingUtilities.invokeLater(() -> {
            appendPmInbox("[" + fromUser + " \u2192 You]: " + message);
            appendStatus("Private message from " + fromUser);
        });
    }

    @Override public void onUserJoinedRoom(String room, String username) {
        SwingUtilities.invokeLater(() -> {
            appendStatus(username + " joined " + room);
            if (connection != null) connection.requestUsers();
        });
    }

    @Override public void onUserLeftRoom(String room, String username) {
        SwingUtilities.invokeLater(() -> {
            appendStatus(username + " left " + room);
            if (connection != null) connection.requestUsers();
        });
    }

   @Override
public void onUserList(List<String> users) {
    SwingUtilities.invokeLater(() -> {
        userListModel.clear();
        pmTargetBox.removeAllItems();

        for (String entry : users) {
            if (entry == null || entry.trim().isEmpty()) continue;

            String[] parts = entry.split("\\|");
            String username = parts[0].trim();
            String status = (parts.length > 1) ? parts[1].trim() : "ACTIVE";

            if (myUsername != null && username.equalsIgnoreCase(myUsername)) {
                continue;
            }

            String prettyStatus =
                    status.equalsIgnoreCase("BUSY") ? "Busy" :
                    status.equalsIgnoreCase("AWAY") ? "Away" : "Active";

            userListModel.addElement("● " + username + " (" + prettyStatus + ")");
            pmTargetBox.addItem(username);   // هون نحط الاسم فقط للـ PM
        }
    });
}

    @Override public void onRoomList(List<String> rooms) {
        SwingUtilities.invokeLater(() -> {
            for (String r : rooms) {
                if (!knownRooms.contains(r)) {
                    knownRooms.add(r);
                    roomListModel.addElement(r);
                }
            }
        });
    }

    @Override public void onMessageSent() {}

    @Override public void onDisconnected() {
        SwingUtilities.invokeLater(() -> {
            connLabel.setText("DISCONNECTED");
            appendStatus("Disconnected from server.");
        });
    }

    @Override public void onStatusLine(String rawLine) {
        SwingUtilities.invokeLater(() -> appendStatus(rawLine));
    }

    @Override public void onError(String code) {
        SwingUtilities.invokeLater(() -> appendStatus("Error: " + code));
    }

    private void renderEntry(ChatEntry e) {
        StyledDocument doc = (StyledDocument) chatArea.getDocument();
        try {
            SimpleAttributeSet a = new SimpleAttributeSet();

            StyleConstants.setForeground(a, COLOR_CHAT_ROOM);
            StyleConstants.setBold(a, true);
            doc.insertString(doc.getLength(), "[" + e.room + "] ", a);

            StyleConstants.setForeground(a, COLOR_CHAT_SENDER);
            doc.insertString(doc.getLength(), e.sender + ": ", a);

            StyleConstants.setForeground(a, COLOR_CHAT_MSG);
            StyleConstants.setBold(a, false);
            doc.insertString(doc.getLength(), e.message, a);

            StyleConstants.setForeground(a, COLOR_CHAT_TIME);
            doc.insertString(doc.getLength(), "  " + e.time + "\n", a);

            chatArea.setCaretPosition(doc.getLength());
        } catch (BadLocationException ex) {}
    }

    private void appendPmInbox(String line) {
        String time = TIME_FMT.format(new Date());
        pmInbox.append(time + " " + line + "\n");
        pmInbox.setCaretPosition(pmInbox.getDocument().getLength());
    }

    private void appendStatus(String msg) {
        String time = TIME_FMT.format(new Date());
        statusBar.setText("[" + time + "] " + msg);
    }

    private void showConnectDialog() {
        JPanel form = new JPanel(new GridLayout(4, 2, 6, 6));
        JTextField  hostField = new JTextField("localhost");
        JTextField  portField = new JTextField("5000");
        JTextField  nameField = new JTextField("Student" + (int)(Math.random() * 100));
        JPasswordField passField = new JPasswordField();

        form.add(new JLabel("Server Host:")); form.add(hostField);
        form.add(new JLabel("Port:"));        form.add(portField);
        form.add(new JLabel("Username:"));    form.add(nameField);
        form.add(new JLabel("Password:"));    form.add(passField);

        int r = JOptionPane.showConfirmDialog(this, form,
                "Connect to ChatLite Server", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (r != JOptionPane.OK_OPTION) return;

        String host = hostField.getText().trim();
        int port;
        try { port = Integer.parseInt(portField.getText().trim()); }
        catch (NumberFormatException ex) { port = 5000; }
        String name = nameField.getText().trim();
        String pass = new String(passField.getPassword());
        if (name.isEmpty()) { JOptionPane.showMessageDialog(this, "Name cannot be empty."); return; }
        connectToServer(host, port, name, pass);
    }

    private void connectToServer(String host, int port, String name, String pass) {
        myUsername    = name;
        connectedHost = host;
        connectedPort = port;
        IncomingRouter router = new IncomingRouter(this);
        connection = new ServerConnection(router);
        try {
            connection.connect(host, port, name, pass);
            appendStatus("Connecting to " + host + ":" + port + " as " + name + "...");
        } catch (java.io.IOException e) {
            JOptionPane.showMessageDialog(this, "Could not connect: " + e.getMessage(),
                    "Connection Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ===== HEADER LABEL (مثل الإطارات في واجهة السيرفر) =====
    private JLabel headerLabel(String text) {
        JLabel lbl = new JLabel("  " + text);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 11));
        lbl.setOpaque(true);
        lbl.setBackground(COLOR_HEADER_BG);
        lbl.setForeground(COLOR_HEADER_FG);
        lbl.setBorder(new EmptyBorder(3, 2, 3, 2));
        return lbl;
    }

    // ===== أزرار زرقاء (Send, Refresh, Connect...) =====
    private void styleBlueButton(JButton btn) {
        btn.setBackground(COLOR_BTN_BLUE);
        btn.setForeground(COLOR_BTN_FG);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setBackground(COLOR_BTN_BLUE_H); }
            public void mouseExited(MouseEvent e)  { btn.setBackground(COLOR_BTN_BLUE);   }
        });
    }

    // ===== أزرار حمراء (Clear, Delete...) =====
    private void styleRedButton(JButton btn) {
        btn.setBackground(COLOR_BTN_RED);
        btn.setForeground(COLOR_BTN_FG);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setBackground(COLOR_BTN_RED_H); }
            public void mouseExited(MouseEvent e)  { btn.setBackground(COLOR_BTN_RED);   }
        });
    }

    private void applyLightTheme() {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
        catch (Exception ignored) {}
        getContentPane().setBackground(COLOR_BG);
    }

    private void exitGracefully() {
        if (sessionTimer != null) sessionTimer.stop();
        if (connection != null) connection.disconnect();
        dispose();
        System.exit(0);
    }

    private static class RoomCellRenderer extends DefaultListCellRenderer {
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            setText("\u22df " + value);
            setFont(getFont().deriveFont(Font.PLAIN, 12f));
            if (!isSelected) {
                setBackground(Color.WHITE);
                setForeground(new Color(30, 30, 30));
            }
            return this;
        }
    }

    private static class UserCellRenderer extends DefaultListCellRenderer {
        public Component getListCellRendererComponent(JList<?> list, Object value,
                int index, boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            setFont(getFont().deriveFont(Font.PLAIN, 12f));
            if (!isSelected) {
                setBackground(Color.WHITE);
                setForeground(new Color(30, 30, 30));
            }
            return this;
        }
    }
}