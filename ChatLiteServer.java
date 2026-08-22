package com.chatlite.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatLiteServer {

    public static final int DEFAULT_PORT = 5000;
    public static final int MAX_CLIENTS  = 50;

    private final int port;
    private final RoomRegistry registry;
    private final ExecutorService threadPool;

    private ServerSocket serverSocket;
    private volatile boolean running = false;

    private ServerStatusListener statusListener;

    public interface ServerStatusListener {
        void onServerStarted(int port);
        void onServerStopped();
        void onClientAccepted(String ip);
    }

    public ChatLiteServer(int port, RoomRegistry registry) {
        this.port      = port;
        this.registry  = registry;
        this.threadPool = Executors.newFixedThreadPool(MAX_CLIENTS);
    }

    public void setStatusListener(ServerStatusListener l) {
        this.statusListener = l;
    }

    public void startBlocking() throws IOException {
        serverSocket = new ServerSocket(port);
        running = true;
        if (statusListener != null) statusListener.onServerStarted(port);

        while (running) {
            try {
                Socket clientSocket = serverSocket.accept();
                if (statusListener != null)
                    statusListener.onClientAccepted(clientSocket.getInetAddress().getHostAddress());

                UserSession session = new UserSession(clientSocket);
                threadPool.submit(new SessionRunner(session, registry));
            } catch (IOException e) {
                if (!running) break;
            }
        }
    }

    public void startInBackground() {
        Thread t = new Thread(() -> {
            try {
                startBlocking();
            } catch (IOException e) {
                if (statusListener != null) statusListener.onServerStopped();
            }
        }, "ServerAcceptThread");
        t.setDaemon(true);
        t.start();
    }

    public void stop() {
        running = false;
        threadPool.shutdownNow();
        try {
            if (serverSocket != null) serverSocket.close();
        } catch (IOException ignored) {}
        if (statusListener != null) statusListener.onServerStopped();
    }

    public boolean isRunning() { return running; }
    public int getPort()       { return port; }
    public RoomRegistry getRegistry() { return registry; }
}