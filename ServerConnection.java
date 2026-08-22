package com.chatlite.client;

import com.chatlite.protocol.ChatProtocol;
import com.chatlite.protocol.MessageBuilder;

import java.io.*;
import java.net.Socket;

public class ServerConnection {

    public interface ResponseHandler {
        void onLine(String line);
        void onDisconnected();
    }

    private Socket socket;
    private PrintWriter writer;
    private BufferedReader reader;
    private ResponseHandler handler;
    private volatile boolean connected = false;

    public ServerConnection(ResponseHandler handler) {
        this.handler = handler;
    }

    public void connect(String host, int port, String username, String password) throws IOException {
        socket = new Socket(host, port);
        writer  = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
        reader  = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
        connected = true;

        sendRaw(MessageBuilder.helloAuth(username, password));

        Thread readerThread = new Thread(this::readLoop, "ClientReaderThread");
        readerThread.setDaemon(true);
        readerThread.start();
    }

    public void connect(String host, int port, String username) throws IOException {
        connect(host, port, username, "");
    }

    private void readLoop() {
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                final String finalLine = line;
                if (handler != null) handler.onLine(finalLine);
            }
        } catch (IOException e) {
        } finally {
            connected = false;
            if (handler != null) handler.onDisconnected();
        }
    }

    public void replaceHandler(ResponseHandler newHandler) {
        this.handler = newHandler;
    }

    public synchronized void sendRaw(String line) {
        if (writer != null) writer.println(line);
    }

    public void sendJoin(String room)                      { sendRaw(MessageBuilder.join(room)); }
    public void sendRoomMessage(String room, String msg)   { sendRaw(MessageBuilder.msg(room, msg)); }
    public void sendPrivateMessage(String user, String msg){ sendRaw(MessageBuilder.pm(user, msg)); }
    public void sendLeave(String room)                     { sendRaw(MessageBuilder.leave(room)); }
    public void requestUsers()                             { sendRaw(MessageBuilder.users()); }
    public void requestRooms()                             { sendRaw(MessageBuilder.rooms()); }
    public void sendQuit()                                 { sendRaw(MessageBuilder.quit()); }

    public void disconnect() {
        connected = false;
        sendQuit();
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
    }

    public boolean isConnected() { return connected; }
}