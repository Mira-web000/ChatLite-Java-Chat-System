package com.chatlite.ui.client;


import com.chatlite.client.IncomingRouter;
import com.chatlite.client.ServerConnection;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.io.IOException;

public class LoginScreen extends JFrame {

    private JTextField  hostField     = new JTextField("localhost", 18);
    private JTextField  portField     = new JTextField("5000", 6);
    private JTextField  usernameField = new JTextField(18);
    private JPasswordField passwordField = new JPasswordField(18);
    private JButton     btnLogin      = new JButton("Connect & Login");
    private JButton     btnCancel     = new JButton("Cancel");
    private JLabel      statusLabel   = new JLabel(" ");
    

    private static final Color BG        = new Color(40, 40, 43);
    private static final Color PANEL_BG  = new Color(50, 50, 53);
    private static final Color ACCENT    = new Color(0, 122, 204);
    private static final Color FG        = new Color(220, 220, 220);
    private static final Color ERR_COLOR = new Color(220, 80, 80);

   public LoginScreen() {
    super("ChatLite — Login");
    buildUI();

    btnLogin.setBackground(new Color(0, 122, 204));
    btnLogin.setForeground(Color.WHITE);
    btnLogin.setFocusPainted(false);
    btnLogin.setOpaque(true);
    btnLogin.setBorderPainted(false);

    btnCancel.setBackground(new Color(220, 80, 80));
    btnCancel.setForeground(Color.WHITE);
    btnCancel.setFocusPainted(false);
    btnCancel.setOpaque(true);
    btnCancel.setBorderPainted(false);

    setResizable(false);
    pack();
    setLocationRelativeTo(null);
    setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

    passwordField.addActionListener(e -> attemptLogin());
    btnLogin.addActionListener(e -> attemptLogin());
    btnCancel.addActionListener(e -> System.exit(0));
}

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(BG);
        root.setBorder(new EmptyBorder(20, 28, 20, 28));

        JLabel title = new JLabel("ChatLite", SwingConstants.CENTER);
        title.setFont(new Font("SansSerif", Font.BOLD, 24));
        title.setForeground(ACCENT);
        title.setBorder(new EmptyBorder(0, 0, 4, 0));

        JLabel subtitle = new JLabel("Real-Time Chat System", SwingConstants.CENTER);
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitle.setForeground(new Color(140, 140, 140));
        subtitle.setBorder(new EmptyBorder(0, 0, 16, 0));

        JPanel titlePanel = new JPanel(new BorderLayout());
        titlePanel.setBackground(BG);
        titlePanel.add(title, BorderLayout.CENTER);
        titlePanel.add(subtitle, BorderLayout.SOUTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(PANEL_BG);
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(70, 70, 75), 1),
                new EmptyBorder(18, 20, 18, 20)));

        GridBagConstraints lc = new GridBagConstraints();
        lc.anchor = GridBagConstraints.WEST;
        lc.insets = new Insets(5, 0, 5, 10);
        lc.gridx = 0; lc.gridy = 0;

        GridBagConstraints fc = new GridBagConstraints();
        fc.fill = GridBagConstraints.HORIZONTAL;
        fc.insets = new Insets(5, 0, 5, 0);
        fc.gridx = 1; fc.gridy = 0;
        fc.weightx = 1.0;

        addFormRow(form, "Server Host:", hostField, lc, fc, 0);
        addFormRow(form, "Port:",        portField, lc, fc, 1);
        addFormRow(form, "Username:",    usernameField, lc, fc, 2);
        addFormRow(form, "Password:",    passwordField, lc, fc, 3);

        styleField(hostField);
        styleField(portField);
        styleField(usernameField);
        styleField(passwordField);

        JPanel btnPanel = new JPanel(new GridLayout(1, 2, 8, 0));
        btnPanel.setBackground(PANEL_BG);

        btnLogin.setBackground(ACCENT);
        btnLogin.setForeground(Color.WHITE);
        btnLogin.setFocusPainted(false);
        btnLogin.setFont(new Font("SansSerif", Font.BOLD, 13));

        btnCancel.setForeground(FG);
        btnCancel.setFocusPainted(false);

        btnPanel.add(btnLogin);
        btnPanel.add(btnCancel);

        GridBagConstraints bc = new GridBagConstraints();
        bc.gridx = 0; bc.gridy = 4; bc.gridwidth = 2;
        bc.fill = GridBagConstraints.HORIZONTAL;
        bc.insets = new Insets(12, 0, 0, 0);
        form.add(btnPanel, bc);

        statusLabel.setForeground(ERR_COLOR);
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));

        root.add(titlePanel, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);
        root.add(statusLabel, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void addFormRow(JPanel form, String labelText, JComponent field,
            GridBagConstraints lc, GridBagConstraints fc, int row) {
        JLabel lbl = new JLabel(labelText);
        lbl.setForeground(FG);
        lbl.setFont(new Font("SansSerif", Font.PLAIN, 12));

        GridBagConstraints l2 = (GridBagConstraints) lc.clone();
        GridBagConstraints f2 = (GridBagConstraints) fc.clone();
        l2.gridy = row; f2.gridy = row;

        form.add(lbl, l2);
        form.add(field, f2);
    }

    private void styleField(JComponent f) {
        f.setBackground(new Color(30, 30, 33));
        f.setForeground(FG);
        f.setFont(new Font("Monospaced", Font.PLAIN, 13));
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(80, 80, 90), 1),
                new EmptyBorder(3, 6, 3, 6)));
        if (f instanceof JTextField) ((JTextField) f).setCaretColor(FG);
    }

    private void attemptLogin() {
        String host     = hostField.getText().trim();
        String portStr  = portField.getText().trim();
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (host.isEmpty())     { showError("Host cannot be empty."); return; }
        if (username.isEmpty()) { showError("Username cannot be empty."); return; }
        if (username.contains(" ")) { showError("Username must not contain spaces."); return; }

        int port;
        try { port = Integer.parseInt(portStr); }
        catch (NumberFormatException ex) { showError("Port must be a number."); return; }

        setLoginEnabled(false);
        showStatus("Connecting to " + host + ":" + port + " ...", false);

        final int finalPort = port;
        new Thread(() -> performConnect(host, finalPort, username, password), "LoginThread").start();
    }

    private void performConnect(String host, int port, String username, String password) {
        final ServerConnection[] connHolder = new ServerConnection[1];
        final boolean[] authFailed = {false};

        IncomingRouter.ClientEventListener tempListener = new IncomingRouter.ClientEventListener() {
            @Override public void onWelcome() {
                SwingUtilities.invokeLater(() -> openMainWindow(connHolder[0], username, host, port));
            }
            @Override public void onAuthFailed() {
    SwingUtilities.invokeLater(() -> {
        authFailed[0] = true;
        showError("Wrong username or password.");
        setLoginEnabled(true);
    });
}
            @Override public void onJoined(String r) {}
            @Override public void onRoomMessage(String r, String s, String m) {}
            @Override public void onPrivateMessage(String f, String m) {}
            @Override public void onUserJoinedRoom(String r, String u) {}
            @Override public void onUserLeftRoom(String r, String u) {}
            @Override public void onUserList(java.util.List<String> u) {}
            @Override public void onRoomList(java.util.List<String> r) {}
            @Override public void onMessageSent() {}
           @Override public void onDisconnected() {
    SwingUtilities.invokeLater(() -> {
        if (!authFailed[0]) {
            showError("Disconnected from server.");
        }
        setLoginEnabled(true);
    });
}
            @Override public void onStatusLine(String l) {}
            @Override public void onError(String c) {
                SwingUtilities.invokeLater(() -> {
                    showError("Server error: " + c);
                    setLoginEnabled(true);
                });
            }
        };

        IncomingRouter router = new IncomingRouter(tempListener);
        ServerConnection conn = new ServerConnection(router);
        connHolder[0] = conn;

        try {
            conn.connect(host, port, username, password);
        } catch (IOException e) {
            SwingUtilities.invokeLater(() -> {
                showError("Cannot connect: " + e.getMessage());
                setLoginEnabled(true);
            });
        }
    }

    private void openMainWindow(ServerConnection conn, String username, String host, int port) {
        if (conn == null) return;
        ChatClientWindow mainWindow = new ChatClientWindow(conn, username, host, port);
        mainWindow.setVisible(true);
        dispose();
    }

    private void showError(String msg) {
        statusLabel.setForeground(ERR_COLOR);
        statusLabel.setText(msg);
        setLoginEnabled(true);
    }

    private void showStatus(String msg, boolean isError) {
        statusLabel.setForeground(isError ? ERR_COLOR : new Color(100, 200, 100));
        statusLabel.setText(msg);
    }

    private void setLoginEnabled(boolean enabled) {
        btnLogin.setEnabled(enabled);
        usernameField.setEnabled(enabled);
        passwordField.setEnabled(enabled);
        hostField.setEnabled(enabled);
        portField.setEnabled(enabled);
    }
}