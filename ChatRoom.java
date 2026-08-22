package com.chatlite.server;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class ChatRoom {

    private final String roomName;
    private final Set<String> members = Collections.synchronizedSet(new HashSet<>());

    public ChatRoom(String roomName) {
        this.roomName = roomName;
    }

    public String getRoomName() {
        return roomName;
    }

    public boolean addMember(String username) {
        return members.add(username);
    }

    public boolean removeMember(String username) {
        return members.remove(username);
    }

    public boolean hasMember(String username) {
        return members.contains(username);
    }

    public Set<String> getMembers() {
        return Collections.unmodifiableSet(members);
    }

    public int getMemberCount() {
        return members.size();
    }

    @Override
    public String toString() {
        return roomName + " (" + members.size() + ")";
    }
}