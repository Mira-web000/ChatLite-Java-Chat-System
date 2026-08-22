package com.chatlite.client;


import com.chatlite.protocol.ChatProtocol;
import com.chatlite.protocol.MessageBuilder;

public class IncomingRouter implements ServerConnection.ResponseHandler {

    public interface ClientEventListener {
        void onWelcome();
        void onAuthFailed();        
        void onJoined(String room);
        void onRoomMessage(String room, String senderName, String message);
        void onPrivateMessage(String fromUser, String message);
        void onUserJoinedRoom(String room, String username);
        void onUserLeftRoom(String room, String username);
        void onUserList(java.util.List<String> users);
        void onRoomList(java.util.List<String> rooms);
        void onMessageSent();
        void onDisconnected();
        void onStatusLine(String rawLine);
        void onError(String code);
    }

    private final ClientEventListener listener;

    private boolean collectingUsers = false;
    private java.util.List<String> userBuffer = new java.util.ArrayList<>();

    private boolean collectingRooms = false;
    private java.util.List<String> roomBuffer = new java.util.ArrayList<>();

    public IncomingRouter(ClientEventListener listener) {
        this.listener = listener;
    }

    @Override
    public void onLine(String line) {
        if (line == null || line.isEmpty()) return;

        String[] parts = MessageBuilder.tokenize(line, 3);
        String first   = parts[0];

        switch (first) {
            case ChatProtocol.PUSH_MSG: {
                String[] p = MessageBuilder.tokenize(line, 4);
                if (p.length >= 4) listener.onRoomMessage(p[1], p[2], p[3]);
                return;
            }
            case ChatProtocol.PUSH_PM: {
                String[] p = MessageBuilder.tokenize(line, 3);
                if (p.length >= 3) listener.onPrivateMessage(p[1], p[2]);
                return;
            }
            case ChatProtocol.PUSH_JOIN: {
                String[] p = MessageBuilder.tokenize(line, 3);
                if (p.length >= 3) listener.onUserJoinedRoom(p[1], p[2]);
                return;
            }
            case ChatProtocol.PUSH_LEAVE: {
                String[] p = MessageBuilder.tokenize(line, 3);
                if (p.length >= 3) listener.onUserLeftRoom(p[1], p[2]);
                return;
            }
        }

        if (line.equals(ChatProtocol.RES_WELCOME)) {
            listener.onWelcome();
        } else if (line.startsWith(ChatProtocol.RES_JOINED)) {
            String[] p = MessageBuilder.tokenize(line, 3);
            if (p.length == 3) listener.onJoined(p[2]);
        } else if (line.equals(ChatProtocol.RES_SENT)) {
            listener.onMessageSent();
        } else if (line.equals(ChatProtocol.RES_PRIVATE_SENT)) {
            listener.onMessageSent();
        } else if (line.equals(ChatProtocol.RES_BYE)) {
            listener.onDisconnected();

        } else if (line.startsWith("213U ")) {
            userBuffer.add(line.substring(5).trim());
        } else if (line.equals(ChatProtocol.RES_USERS_END)) {
            listener.onUserList(new java.util.ArrayList<>(userBuffer));
            userBuffer.clear();
            collectingUsers = false;
        } else if (line.startsWith("213 ") && !line.equals(ChatProtocol.RES_USERS_END)) {
            userBuffer.clear();
            collectingUsers = true;

        } else if (line.startsWith("214 ")) {
            roomBuffer.add(line.substring(4).trim());
            flushRoomsIfNeeded();

        } else if (line.equals(ChatProtocol.RES_LEFT)) {
            listener.onStatusLine("Left room.");
        } else if (line.equals(ChatProtocol.ERR_AUTH_FAILED) || line.startsWith("403")) {
            listener.onAuthFailed();
        } else if (line.equals("413 MESSAGE_TOO_LARGE")) {
    listener.onError("Message is too large. Please reduce its size.");
    listener.onStatusLine("Message is too large. Please reduce its size.");
} else if (line.startsWith("4")) {
    listener.onError(line);
    listener.onStatusLine("Error: " + line);
}
         else {
            listener.onStatusLine(line);
        }
    }

    private void flushRoomsIfNeeded() {
        listener.onRoomList(new java.util.ArrayList<>(roomBuffer));
    }

    @Override
    public void onDisconnected() {
        listener.onDisconnected();
    }
}