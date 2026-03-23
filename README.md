# KYU Chat Application - Setup & Run Guide
## SPC 2206: Object Oriented Programming II | Case Study 3

---

## Project Structure
```
ChatApp/
├── src/
│   ├── server/
│   │   ├── ChatServer.java        ← Main server logic
│   │   ├── ClientHandler.java     ← Per-client thread
│   │   └── ServerConsoleGUI.java  ← Server GUI
│   ├── client/
│   │   ├── ChatClient.java        ← Client networking
│   │   └── ClientGUI.java         ← Client GUI
│   └── common/
│       └── ChatExceptions.java    ← Custom exceptions
├── README.md
└── server_activity.log            ← Auto-generated at runtime
```

---

## Requirements
- Java JDK 8 or higher
- No external libraries required (pure Java SE)

---

## How to Compile

From the `src/` directory:
```bash
javac server/*.java client/*.java common/*.java
```

---

## How to Run

### Step 1: Start the Server
```bash
java server.ChatServer
# OR with a custom port:
java server.ChatServer 5000
```
A server console window will open. The server listens on port 5000 by default.

### Step 2: Start One or More Clients
```bash
java client.ClientGUI
```
- Enter the Server IP (use `localhost` if running on the same machine)
- Enter Port: `5000`
- Enter a unique Username (3-20 characters, letters/numbers/underscore)
- Click **Connect**

Open multiple terminal windows and repeat to simulate multiple users.

---

## Chat Commands
| Command | Description |
|---------|-------------|
| `/msg <username> <message>` | Send a private message |
| `/list` | Show all online users |
| `/quit` | Disconnect from server |

---

## Features
- Multi-client simultaneous chat
- Real-time broadcast messages
- Private messaging between users
- Online users panel (live updated)
- Color-coded messages (own vs others vs server vs PM)
- File transfer simulation
- Chat history saving to .txt file
- Server activity logging to `server_activity.log`
- Reconnection handling on server disconnect
- Username validation (no duplicates, no special chars)

---

## Packaging as JAR

### Server JAR:
```bash
jar cfe ChatServer.jar server.ChatServer server/*.class common/*.class
java -jar ChatServer.jar
```

### Client JAR:
```bash
jar cfe ChatClient.jar client.ClientGUI client/*.class common/*.class
java -jar ChatClient.jar
```
