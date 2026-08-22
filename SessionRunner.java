package com.chatlite.server;

import com.chatlite.protocol.ChatProtocol;
import com.chatlite.protocol.MessageBuilder;

import java.io.IOException;

public class SessionRunner implements Runnable {

    private final UserSession session;
    private final RoomRegistry registry;

    public SessionRunner(UserSession session, RoomRegistry registry) {
        this.session  = session;
        this.registry = registry;
    }

    @Override
    public void run() {
        try {
            if (!performHandshake()) return;

            String line;
            while ((line = session.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                processCommand(line);
            }
        } catch (IOException e) {
        } finally {
            cleanup();
        }
    }

    private boolean performHandshake() throws IOException {
        String line = session.readLine();
        if (line == null) return false;
        line = line.trim();

        String[] parts = MessageBuilder.tokenize(line, 3);
        if (parts.length < 2 || !parts[0].equalsIgnoreCase(ChatProtocol.CMD_HELLO)) {
            session.send(ChatProtocol.ERR_UNKNOWN_CMD);
            session.close();
            return false;
        }

        String requestedName = parts[1].trim();
        String password      = parts.length >= 3 ? parts[2].trim() : "";

        UserAccountStore store = UserAccountStore.getInstance();
        if (!store.validate(requestedName, password)) {
            session.send("403 AUTH_FAILED");
            session.close();
            return false;
        }

        if (!registry.registerSession(requestedName, session)) {
            session.send(ChatProtocol.ERR_NAME_TAKEN);
            session.close();
            return false;
        }

        session.setUsername(requestedName);
        session.send(ChatProtocol.RES_WELCOME);
        return true;
    }

    private void processCommand(String line) {
        String[] parts = MessageBuilder.tokenize(line, 3);
        String cmd = parts[0].toUpperCase();

        switch (cmd) {
            case ChatProtocol.CMD_JOIN:
                handleJoin(parts);
                break;
            case ChatProtocol.CMD_MSG:
                handleMsg(parts);
                break;
            case ChatProtocol.CMD_PM:
                handlePm(parts);
                break;
            case ChatProtocol.CMD_USERS:
                handleUsers();
                break;
            case ChatProtocol.CMD_ROOMS:
                handleRooms();
                break;
            case ChatProtocol.CMD_LEAVE:
                handleLeave(parts);
                break;

            // 🔥 دعم تغيير الحالة
            case ChatProtocol.CMD_STATUS:
                handleStatus(parts);
                break;

            case ChatProtocol.CMD_QUIT:
                handleQuit();
                break;

            default:
                session.send(ChatProtocol.ERR_UNKNOWN_CMD);
        }
    }

    // 🔥🔥🔥 الميثود الجديدة
    private void handleStatus(String[] parts) {
        if (parts.length < 2) {
            session.send(ChatProtocol.ERR_UNKNOWN_CMD);
            return;
        }

        try {
            UserSession.Status newStatus =
                    UserSession.Status.valueOf(parts[1].toUpperCase());

            // تخزين الحالة
            session.setStatus(newStatus);

            // إرسال التغيير للسيرفر (عشان ال UI)
            registry.notifyStatusChange(session.getUsername(), newStatus);

        } catch (IllegalArgumentException e) {
            session.send(ChatProtocol.ERR_UNKNOWN_CMD);
        }
    }

    private void handleJoin(String[] parts) {
        if (parts.length < 2) { 
            session.send(ChatProtocol.ERR_UNKNOWN_CMD); 
            return; 
        }
        String room = parts[1];
        registry.joinRoom(session.getUsername(), room);
        session.send(ChatProtocol.RES_JOINED + " " + room);
    }

    private void handleMsg(String[] parts) {
        if (parts.length < 3) {
            session.send(ChatProtocol.ERR_UNKNOWN_CMD);
            return;
        }

        String room = parts[1];
        String message = parts[2];

        long bytes = message.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
        if (bytes > registry.getMaxMessageSizeBytes()) {
            session.send("413 MESSAGE_TOO_LARGE");
            return;
        }

        boolean ok = registry.routeRoomMessage(session.getUsername(), room, message);

        if (ok) {
            session.incrementSent();
            session.addArchivedBytes(bytes);
            session.send(ChatProtocol.RES_SENT);
        } else {
            session.send(ChatProtocol.ERR_NOT_IN_ROOM);
        }
    }

    private void handlePm(String[] parts) {
        if (parts.length < 3) {
            session.send(ChatProtocol.ERR_UNKNOWN_CMD);
            return;
        }

        String[] full = MessageBuilder.tokenize(
                String.join(" ", java.util.Arrays.copyOfRange(parts, 1, parts.length)), 2);

        String target = full[0];
        String message = full.length > 1 ? full[1] : "";

        long bytes = message.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
        if (bytes > registry.getMaxMessageSizeBytes()) {
            session.send("413 MESSAGE_TOO_LARGE");
            return;
        }

        boolean ok = registry.routePrivateMessage(session.getUsername(), target, message);

        if (ok) {
            session.incrementSent();
            session.addArchivedBytes(bytes);

            UserSession targetSession = registry.findSession(target);
            if (targetSession != null) {
                targetSession.incrementReceived();
                targetSession.addArchivedBytes(bytes);
            }

            session.send(ChatProtocol.RES_PRIVATE_SENT);
        } else {
            session.send("404 USER_NOT_FOUND");
        }
    }

    private void handleUsers() {
    java.util.Collection<UserSession> sessions = registry.getAllSessions();
    session.send(ChatProtocol.RES_USERS_ENTRY + " " + sessions.size());

    for (UserSession s : sessions) {
        String username = s.getUsername();
        String status = s.getStatus().name();   // ACTIVE / BUSY / AWAY
        session.send(ChatProtocol.RES_USERS_ENTRY + "U " + username + "|" + status);
    }

    session.send(ChatProtocol.RES_USERS_END);
}

    private void handleRooms() {
        for (com.chatlite.server.ChatRoom room : registry.getAllRooms()) {
            session.send(ChatProtocol.RES_ROOM_ENTRY + " " + room.getRoomName());
        }
    }

    private void handleLeave(String[] parts) {
        if (parts.length < 2) { 
            session.send(ChatProtocol.ERR_UNKNOWN_CMD); 
            return; 
        }
        String room = parts[1];
        boolean ok = registry.leaveRoom(session.getUsername(), room);
        session.send(ok ? ChatProtocol.RES_LEFT : ChatProtocol.ERR_NOT_IN_ROOM);
    }

    private void handleQuit() {
        session.send(ChatProtocol.RES_BYE);
        cleanup();
    }

    private void cleanup() {
        String name = session.getUsername();
        if (name != null) registry.removeSession(name);
        session.close();
    }
}