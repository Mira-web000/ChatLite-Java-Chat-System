package com.chatlite.server;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public class UserAccountStore {

    private static final String STORE_FILE = "chatlite_users.txt";

    private final Map<String, String> accounts = new LinkedHashMap<>();

    private static UserAccountStore instance;

    public static UserAccountStore getInstance() {
        if (instance == null) instance = new UserAccountStore();
        return instance;
    }

    private UserAccountStore() {
        loadFromDisk();
    }

    public synchronized boolean addUser(String username, String plainPassword) {
        String key = username.trim().toLowerCase();
        if (accounts.containsKey(key)) return false;
        accounts.put(key, hash(plainPassword));
        saveToDisk();
        return true;
    }

    public synchronized boolean removeUser(String username) {
        boolean removed = accounts.remove(username.trim().toLowerCase()) != null;
        if (removed) saveToDisk();
        return removed;
    }

    public synchronized boolean resetPassword(String username, String newPlainPassword) {
        String key = username.trim().toLowerCase();
        if (!accounts.containsKey(key)) return false;
        accounts.put(key, hash(newPlainPassword));
        saveToDisk();
        return true;
    }

    public synchronized boolean validate(String username, String plainPassword) {
    String key = username.trim().toLowerCase();
    String stored = accounts.get(key);

    if (stored == null) {
        return false;
    }

    return stored.equals(hash(plainPassword));
}

    public synchronized boolean exists(String username) {
        return accounts.containsKey(username.trim().toLowerCase());
    }

    public synchronized Set<String> getAllUsernames() {
        return java.util.Collections.unmodifiableSet(accounts.keySet());
    }


    private void loadFromDisk() {
        File f = new File(STORE_FILE);
        if (!f.exists()) return;
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int sep = line.indexOf(':');
                if (sep > 0) {
                    String uname = line.substring(0, sep).trim().toLowerCase();
                    String phash = line.substring(sep + 1).trim();
                    if (!uname.isEmpty() && !phash.isEmpty()) {
                        accounts.put(uname, phash);
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("[UserAccountStore] Could not load " + STORE_FILE + ": " + e.getMessage());
        }
    }

    private void saveToDisk() {
        try (PrintWriter pw = new PrintWriter(
                new OutputStreamWriter(new FileOutputStream(STORE_FILE), StandardCharsets.UTF_8))) {
            pw.println("# ChatLite user accounts — DO NOT EDIT MANUALLY");
            pw.println("# Format: username:sha256_password_hash");
            for (Map.Entry<String, String> entry : accounts.entrySet()) {
                pw.println(entry.getKey() + ":" + entry.getValue());
            }
        } catch (IOException e) {
            System.err.println("[UserAccountStore] Could not save " + STORE_FILE + ": " + e.getMessage());
        }
    }

    private static String hash(String plain) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(plain.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 not available", e);
        }
    }
}