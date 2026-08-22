package com.chatlite.server;


import java.io.*;
import java.net.Socket;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class UserSession {

    public enum Status { ACTIVE, BUSY, AWAY }

    private final Socket socket;
    private final PrintWriter writer;
    private final BufferedReader reader;

    private String username;
    private Status status = Status.ACTIVE;
    private final Set<String> joinedRooms = Collections.synchronizedSet(new HashSet<>());

    private int messagesSent = 0;
    private int messagesReceived = 0;
 
private long archivedBytes = 0;

    public UserSession(Socket socket) throws IOException {
        this.socket = socket;
        this.writer  = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
        this.reader  = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
    }


    public String readLine() throws IOException {
        return reader.readLine();
    }

    public synchronized void send(String line) {
        writer.println(line);
    }

    public String getUsername()  { return username; }
    public void setUsername(String n) { this.username = n; }

    public Status getStatus()    { return status; }
    public void setStatus(Status s) { this.status = s; }

    public String getIpAddress() { return socket.getInetAddress().getHostAddress(); }

    public boolean isConnected() { return socket != null && !socket.isClosed(); }

    public void joinRoom(String room)  { joinedRooms.add(room); }
    public void leaveRoom(String room) { joinedRooms.remove(room); }
    public Set<String> getJoinedRooms() { return Collections.unmodifiableSet(joinedRooms); }

    public int getMessagesSent()     { return messagesSent; }
    public int getMessagesReceived() { return messagesReceived; }
    public void incrementSent()      { messagesSent++; }
    public void incrementReceived() {
    messagesReceived++;
}
    public long getArchivedBytes() {
    return archivedBytes;
}

public void addArchivedBytes(long bytes) {
    archivedBytes += bytes;
}

    public void close() {
        try { socket.close(); } catch (IOException ignored) {}
    }
}