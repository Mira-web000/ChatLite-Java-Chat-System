package com.chatlite.server;

import com.chatlite.protocol.ChatProtocol;
import com.chatlite.protocol.MessageBuilder;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class RoomRegistry {

    private final Map<String, UserSession> activeSessions = new ConcurrentHashMap<>();
    private final Map<String, ChatRoom> rooms = new ConcurrentHashMap<>();

    private RegistryListener listener;
    private int maxMessageSizeBytes = 64 * 1024;

    // 🔥 عدلنا الانترفيس
    public interface RegistryListener {
        void onUserJoined(String username, String ip);
        void onUserLeft(String username);
        void onMessageRouted(String room, String sender, String text);
        void onPrivateMessage(String from, String to, String text);
        void onLogEntry(String message);

        // 🔥🔥🔥 الجديد
        void onUserStatusChanged(String username, UserSession.Status status);
    }

    public synchronized void setMaxMessageSizeBytes(int maxMessageSizeBytes) {
        this.maxMessageSizeBytes = maxMessageSizeBytes;
    }

    public synchronized int getMaxMessageSizeBytes() {
        return maxMessageSizeBytes;
    }

    public RoomRegistry() {
        for (String name : ChatProtocol.DEFAULT_ROOMS) {
            rooms.put(name, new ChatRoom(name));
        }
    }

    public void setListener(RegistryListener l) {
        this.listener = l;
    }

    public boolean registerSession(String username, UserSession session) {
        if (activeSessions.containsKey(username)) return false;
        activeSessions.put(username, session);
        if (listener != null) listener.onUserJoined(username, session.getIpAddress());
        log("User connected: " + username + " from " + session.getIpAddress());
        return true;
    }

    public void removeSession(String username) {
        UserSession session = activeSessions.remove(username);
        if (session != null) {
            for (ChatRoom room : rooms.values()) {
                if (room.hasMember(username)) {
                    room.removeMember(username);
                    broadcastToRoom(room.getRoomName(), null,
                            MessageBuilder.userLeave(room.getRoomName(), username));
                }
            }
            if (listener != null) listener.onUserLeft(username);
            log("User disconnected: " + username);
        }
    }

    public UserSession findSession(String username) {
        return activeSessions.get(username);
    }

    public Collection<UserSession> getAllSessions() {
        return Collections.unmodifiableCollection(activeSessions.values());
    }

    public Set<String> getOnlineUsernames() {
        return Collections.unmodifiableSet(activeSessions.keySet());
    }

    public boolean joinRoom(String username, String roomName) {
        ChatRoom room = rooms.computeIfAbsent(roomName, ChatRoom::new);
        boolean added = room.addMember(username);
        if (added) {
            UserSession session = activeSessions.get(username);
            if (session != null) session.joinRoom(roomName);
            broadcastToRoom(roomName, username,
                    MessageBuilder.userJoin(roomName, username));
        }
        return true;
    }

    public boolean leaveRoom(String username, String roomName) {
        ChatRoom room = rooms.get(roomName);
        if (room == null || !room.hasMember(username)) return false;
        room.removeMember(username);
        UserSession session = activeSessions.get(username);
        if (session != null) session.leaveRoom(roomName);
        broadcastToRoom(roomName, username,
                MessageBuilder.userLeave(roomName, username));
        return true;
    }

    public Collection<ChatRoom> getAllRooms() {
        return Collections.unmodifiableCollection(rooms.values());
    }

    public ChatRoom findRoom(String roomName) {
        return rooms.get(roomName);
    }

    public boolean routeRoomMessage(String senderName, String roomName, String text) {
        ChatRoom room = rooms.get(roomName);
        if (room == null || !room.hasMember(senderName)) return false;

        String payload = MessageBuilder.broadcast(roomName, senderName, text);
        broadcastToRoom(roomName, senderName, payload);

        if (listener != null) listener.onMessageRouted(roomName, senderName, text);
        return true;
    }

    public boolean routePrivateMessage(String fromName, String toName, String text) {
        UserSession target = activeSessions.get(toName);
        if (target == null) return false;

        target.send(MessageBuilder.privMsg(fromName, text));

        if (listener != null) listener.onPrivateMessage(fromName, toName, text);
        log("PM: " + fromName + " → " + toName + ": " + text);
        return true;
    }

    // 🔥🔥🔥 أهم ميثود
    public void notifyStatusChange(String username, UserSession.Status status) {
        if (listener != null) {
            listener.onUserStatusChanged(username, status);
        }
        log("Status changed: " + username + " → " + status);
    }

    public void broadcastAll(String message) {
        for (UserSession s : activeSessions.values()) {
            s.send(MessageBuilder.broadcast("Server", "SERVER", message));
        }
        log("Broadcast: " + message);
    }

    private void broadcastToRoom(String roomName, String skipUser, String line) {
        ChatRoom room = rooms.get(roomName);
        if (room == null) return;

        for (String member : room.getMembers()) {
            if (member.equals(skipUser)) continue;

            UserSession s = activeSessions.get(member);
            if (s != null) {
                s.send(line);

                String[] parts = com.chatlite.protocol.MessageBuilder.tokenize(line, 4);
                if (parts.length >= 4) {
                    String message = parts[3];
                    long bytes = message.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
                    s.addArchivedBytes(bytes);
                    s.incrementReceived();
                }
            }
        }
    }

    private void log(String msg) {
        if (listener != null) listener.onLogEntry(msg);
    }
}