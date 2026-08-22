package com.chatlite.protocol;

public class MessageBuilder {

    public static String hello(String username) {
        return ChatProtocol.CMD_HELLO + " " + username;
    }

    public static String helloAuth(String username, String password) {
        return ChatProtocol.CMD_HELLO + " " + username + " " + password;
    }

    public static String join(String room) {
        return ChatProtocol.CMD_JOIN + " " + room;
    }

    public static String msg(String room, String message) {
        return ChatProtocol.CMD_MSG + " " + room + " " + message;
    }

    public static String pm(String toUser, String message) {
        return ChatProtocol.CMD_PM + " " + toUser + " " + message;
    }

    public static String leave(String room) {
        return ChatProtocol.CMD_LEAVE + " " + room;
    }

    public static String users() {
        return ChatProtocol.CMD_USERS;
    }

    public static String rooms() {
        return ChatProtocol.CMD_ROOMS;
    }

    public static String quit() {
        return ChatProtocol.CMD_QUIT;
    }


    public static String broadcast(String room, String sender, String message) {
        return ChatProtocol.PUSH_MSG + " " + room + " " + sender + " " + message;
    }

    public static String privMsg(String fromUser, String message) {
        return ChatProtocol.PUSH_PM + " " + fromUser + " " + message;
    }

    public static String userJoin(String room, String username) {
        return ChatProtocol.PUSH_JOIN + " " + room + " " + username;
    }

    public static String userLeave(String room, String username) {
        return ChatProtocol.PUSH_LEAVE + " " + room + " " + username;
    }

    public static String statusChange(String username, String status) {
        return ChatProtocol.PUSH_STATUS + " " + username + " " + status;
    }

    public static String[] tokenize(String line, int maxTokens) {
        return line.split(" ", maxTokens);
    }

    public static String firstWord(String line) {
        int sp = line.indexOf(' ');
        return sp < 0 ? line : line.substring(0, sp);
    }
}