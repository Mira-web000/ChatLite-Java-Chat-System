package com.chatlite.run;

import com.chatlite.ui.client.LoginScreen;
import com.chatlite.ui.server.ServerConsoleWindow;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class Launcher {

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        String mode = args.length > 0 ? args[0].toLowerCase() : "";

        switch (mode) {
            case "server":
                launchServer();
                break;
            case "client":
                launchClient();
                break;
            default:
                SwingUtilities.invokeLater(Launcher::showModeChooser);
        }
    }

    private static void showModeChooser() {
        JDialog dialog = new JDialog((Frame) null, "ChatLite Launcher", true);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        Color bg = new Color(32, 34, 40);
        Color panelBg = new Color(44, 47, 54);
        Color accent = new Color(0, 122, 204);
        Color accent2 = new Color(90, 90, 100);
        Color text = new Color(235, 235, 235);

        JPanel main = new JPanel(new BorderLayout(12, 12));
        main.setBackground(bg);
        main.setBorder(new EmptyBorder(18, 18, 18, 18));

        JLabel title = new JLabel("ChatLite — What would you like to launch?");
        title.setHorizontalAlignment(SwingConstants.CENTER);
        title.setForeground(text);
        title.setFont(new Font("SansSerif", Font.BOLD, 16));

        JPanel centerPanel = new JPanel(new BorderLayout());
        centerPanel.setBackground(panelBg);
        centerPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(70, 70, 75)),
                new EmptyBorder(18, 18, 18, 18)
        ));

        JPanel btnPanel = new JPanel(new GridLayout(1, 3, 10, 0));
        btnPanel.setBackground(panelBg);

        JButton btnServer = new JButton("Start Server Console");
        JButton btnClient = new JButton("Open Chat Client");
        JButton btnBoth = new JButton("Both (Demo Mode)");

        styleButton(btnServer, accent);
        styleButton(btnClient, accent);
        styleButton(btnBoth, accent2);

        btnPanel.add(btnServer);
        btnPanel.add(btnClient);
        btnPanel.add(btnBoth);

        centerPanel.add(btnPanel, BorderLayout.CENTER);

        main.add(title, BorderLayout.NORTH);
        main.add(centerPanel, BorderLayout.CENTER);

        dialog.setContentPane(main);
        dialog.setSize(560, 170);
        dialog.setLocationRelativeTo(null);
        dialog.setResizable(false);

        btnServer.addActionListener(e -> {
            dialog.dispose();
            launchServer();
        });

        btnClient.addActionListener(e -> {
            dialog.dispose();
            launchClient();
        });

        btnBoth.addActionListener(e -> {
            dialog.dispose();
            launchServer();
            launchClient();
        });

        dialog.setVisible(true);

        if (!dialog.isDisplayable()) {
            return;
        }
        System.exit(0);
    }

    private static void styleButton(JButton button, Color bgColor) {
        button.setBackground(bgColor);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setPreferredSize(new Dimension(150, 38));
    }

    public static void launchServer() {
        SwingUtilities.invokeLater(() -> {
            ServerConsoleWindow console = new ServerConsoleWindow();
            console.setVisible(true);
        });
    }

    public static void launchClient() {
        SwingUtilities.invokeLater(() -> {
            LoginScreen login = new LoginScreen();
            login.setVisible(true);
        });
    }
}