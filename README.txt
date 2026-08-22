ChatLite — Minimal Real-Time Chat System
An-Najah National University | Networks1 (10636454)
---
Project Structure
```
ChatLite/
├── src/
│   └── chatlite/
│       ├── Launcher.java                  ← Main entry point
│       ├── protocol/
│       │   ├── ChatProtocol.java          ← All command/response constants
│       │   └── MessageBuilder.java        ← Protocol line builder/parser
│       ├── server/
│       │   ├── ChatLiteServer.java        ← TCP server (accept loop)
│       │   ├── ChatRoom.java              ← Room model
│       │   ├── RoomRegistry.java          ← Central session/room registry
│       │   ├── SessionRunner.java         ← Per-client thread (command handler)
│       │   ├── UserAccountStore.java      ← Persistent user accounts (text file)
│       │   └── UserSession.java           ← Connected client state
│       ├── client/
│       │   ├── ServerConnection.java      ← Client-side TCP socket manager
│       │   └── IncomingRouter.java        ← Parses server responses → events
│       └── ui/
│           ├── client/
│           │   ├── LoginScreen.java       ← Login dialog (shown before main window)
│           │   └── ChatClientWindow.java  ← Full chat GUI (Figure 1)
│           └── server/
│               └── ServerConsoleWindow.java ← Server admin console (Figure 2)
└── README.md
```
---
How to Compile
Using Command Line (JDK 23)

# From the ChatLite/ directory:
mkdir -p out
javac -d out -sourcepath src $(find src -name "\*.java")

Using NetBeans
Open NetBeans → File → New Project → Java with Maven → Java Application
Set project name: `ChatLite_Swing`
Uncheck "Create Main Class"
Copy all `src/chatlite/` folders into your project's `src/` directory
Right-click project → Properties → Run → Main Class: `chatlite.Launcher`
Press F6 to run

How to Run

Option A — Launcher (Recommended)

java -cp out chatlite.Launcher
# A dialog will ask: Server Console / Chat Client / Both(Demo)

Option B — Server only

java -cp out chatlite.Launcher server

Option C — Client only

java -cp out chatlite.Launcher client


Quick Start (Demo)
Run the Launcher → choose "Both (Demo Mode)"
In the Server Console, click ▶ Start Server → accept port 5000
In the Login Screen, enter:
Host: `localhost`
Port: `5000`
Username: `Mira`
Password: (leave blank — open mode if no accounts configured)
Open a second client (run Launcher → client again), login as `Zain`
Both clients double-click `General` to join the room
Start chatting!
---
User Account Management
Accounts are stored in `chatlite\_users.txt` next to the JAR/run directory
Format: `username:sha256\_password\_hash`
Open mode: if no accounts are in the file, any username/password is accepted
Use the Server Console → User Management panel to:
Create users (username + password → saved to file immediately)
Delete users (removes from file)
Reset passwords (dialog prompts for new password + confirmation)
---
Communication Protocol
Direction	Command	Description
C→S	`HELLO <user> <pass>`	Login/identify
C→S	`JOIN <room>`	Join a chat room
C→S	`MSG <room> <text>`	Send room message
C→S	`PM <user> <text>`	Private message
C→S	`USERS`	List online users
C→S	`ROOMS`	List available rooms
C→S	`LEAVE <room>`	Leave a room
C→S	`QUIT`	Disconnect
S→C	`200 WELCOME`	Login accepted
S→C	`403 AUTH\_FAILED`	Wrong credentials
S→C	`210 JOINED <room>`	Room joined
S→C	`BROADCAST <room> <user> <msg>`	Incoming room message
S→C	`PRIVMSG <from> <msg>`	Incoming private message
---
Features

Server Console
Start/stop server on any port
Live active sessions table (auto-refreshes every 2s)
Real-time mailbox statistics (inbox /sent counts /Archy Size)
cleanup archives after 30 days
Broadcast with predefined message templates
Kick connected users
Create/delete/reset-password for user accounts
Save full log to `.txt` file
Clear Logs
Max. message size (16kb/32KB/64KB/128KB)
Live log filtering by category (INFO / SEND / AUTH / ERROR/ ALL)
Apply settings to set max. message size and filter category

Chat Client
Login screen with host/port/username/password
Chat rooms list — double-click to join
Per-room message isolation (switching rooms shows only that room's history)
Live search/filter by username or message content
Private messaging with self-send protection
Online users list (self excluded)
Refresh users to apply the joined users in server
Radio buttons for Active/Busy/Away status
Session timer in the top bar
"Connected to IP:PORT" display

Sample Test Users
Add these via the Server Console before connecting clients:
Username	Password
Zain	        810
Mira	        1810
Mohammad	mo12
Student1	pass1234

Notes
Default port: 5000
Default rooms created automatically: General, Networks, Java
Max concurrent clients: 50 (configurable in `ChatLiteServer.java`)
Passwords are SHA-256 hashed before storage — never stored in plain text