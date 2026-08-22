package com.chatlite.protocol;

public class ChatProtocol {
    public static final String CMD_STATUS = "STATUS";
    public static final String CMD_HELLO = "HELLO";  
    public static final String CMD_JOIN  = "JOIN";   
    public static final String CMD_MSG   = "MSG";    
    public static final String CMD_PM    = "PM";     
    public static final String CMD_USERS = "USERS"; 
    public static final String CMD_ROOMS = "ROOMS";  
    public static final String CMD_LEAVE = "LEAVE";   
    public static final String CMD_QUIT  = "QUIT";    

    public static final String RES_WELCOME        = "200 WELCOME";
    public static final String RES_JOINED         = "210 JOINED";
    public static final String RES_SENT           = "211 SENT";
    public static final String RES_PRIVATE_SENT   = "212 PRIVATE SENT";
    public static final String RES_USERS_ENTRY    = "213";  
    public static final String RES_USERS_END      = "213 END";
    public static final String RES_ROOM_ENTRY     = "214";   
    public static final String RES_LEFT           = "215 LEFT";
    public static final String RES_BYE            = "221 BYE";

    public static final String PUSH_MSG     = "BROADCAST";  
    public static final String PUSH_PM      = "PRIVMSG";    
    public static final String PUSH_JOIN    = "USERJOIN";   
    public static final String PUSH_LEAVE   = "USERLEAVE";  
    public static final String PUSH_STATUS  = "STATUSCHG"; 
    public static final String PUSH_KICKED  = "KICKED";   

    public static final String ERR_NAME_TAKEN  = "401 NAME_TAKEN";
    public static final String ERR_NOT_IN_ROOM = "402 NOT_IN_ROOM";
    public static final String ERR_AUTH_FAILED = "403 AUTH_FAILED";
    public static final String ERR_UNKNOWN_CMD = "400 UNKNOWN";

    public static final String[] DEFAULT_ROOMS = {"General", "Networks", "Java"};

    private ChatProtocol() {}
}