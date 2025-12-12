package chatserver;

import java.io.*;
import java.net.*;
import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.CopyOnWriteArrayList;

public class ChatServer {
    private static final int PORT = 12345;
    private static CopyOnWriteArrayList<ClientInfo> clients = new CopyOnWriteArrayList<>();
    private static final String DB_URL = "jdbc:sqlite:chat_history.db";
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static void main(String[] args) {
        System.out.println("=== Chat Server Starting ===");
        System.out.println("Port: " + PORT);
        System.out.println("Database: " + DB_URL);
        
        // 1. Initialize the database
        setupDatabase();
        
        // 2. Start the server socket
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Server is listening on port " + PORT);
            System.out.println("Waiting for client connections...\n");
            
            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("New connection from: " + clientSocket.getRemoteSocketAddress());
                
                // Create a processing thread for each client
                Thread clientThread = new Thread(new ClientHandler(clientSocket));
                clientThread.start();
            }
            
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    // Initialize database tables
    private static void setupDatabase() {
        try {
            Class.forName("org.sqlite.JDBC");
            System.out.println("SQLite JDBC driver loaded.");
        } catch (ClassNotFoundException e) {
            System.err.println("ERROR: SQLite JDBC driver not found!");
            System.err.println("Make sure sqlite-jdbc-3.51.1.0.jar is in your classpath.");
            return;
        }
        
        try (Connection conn = DriverManager.getConnection(DB_URL)) {
            String sql = "CREATE TABLE IF NOT EXISTS chat_history (" +
                         "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                         "username TEXT NOT NULL, " +
                         "message TEXT NOT NULL, " +
                         "timestamp TEXT NOT NULL, " +
                         "ip_address TEXT)";
            
            try (Statement stmt = conn.createStatement()) {
                stmt.execute(sql);
                System.out.println("Database table created/verified: chat_history");
            }
            
        } catch (SQLException e) {
            System.err.println("Database setup error: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    // Save message to database
    private static synchronized void saveMessageToDB(String username, String message, String ipAddress) {
        String sql = "INSERT INTO chat_history(username, message, timestamp, ip_address) VALUES (?, ?, ?, ?)";
        
        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            String timestamp = LocalDateTime.now().format(TS_FMT);
            pstmt.setString(1, username);
            pstmt.setString(2, message);
            pstmt.setString(3, timestamp);
            pstmt.setString(4, ipAddress);
            pstmt.executeUpdate();
            
        } catch (SQLException e) {
            System.err.println("Failed to save message to database: " + e.getMessage());
        }
    }
    
    // Broadcast message to all clients
    private static synchronized void broadcastMessage(String rawMessage, String senderUsername, String senderIP) {
        String timestamp = LocalDateTime.now().format(TS_FMT);
        String displayMessage;
        
        // Message Format for Display Construction
        if (senderUsername == null) {
            displayMessage = "[" + timestamp + "] SYSTEM: " + rawMessage;
            saveMessageToDB("SYSTEM", rawMessage, senderIP);
        } else {
            // User Messages
            displayMessage = "[" + timestamp + "] [" + senderUsername + "]: " + rawMessage;
            saveMessageToDB(senderUsername, rawMessage, senderIP);
        }
        
        System.out.println(displayMessage);
        
        // Send to all connected clients
        for (ClientInfo client : clients) {
            try {
                client.out.println(displayMessage);
                client.out.flush();
            } catch (Exception e) {
                System.err.println("Error sending to client " + client.username + ": " + e.getMessage());
            }
        }
    }
    
    // Broadcast User List
    private static synchronized void broadcastUserList() {
        if (clients.isEmpty()) {
            return;
        }
        
        StringBuilder sb = new StringBuilder("USER_LIST:");
        boolean first = true;
        for (ClientInfo client : clients) {
            if (!first) {
                sb.append(",");
            }
            sb.append(client.username);
            first = false;
        }
        
        String userListMessage = sb.toString();
        for (ClientInfo client : clients) {
            try {
                client.out.println(userListMessage);
                client.out.flush();
            } catch (Exception e) {
                System.err.println("Error sending user list to " + client.username + ": " + e.getMessage());
            }
        }
    }
    
    // Client-side processing thread
    private static class ClientHandler implements Runnable {
        private Socket socket;
        private PrintWriter out;
        private BufferedReader in;
        private String username;
        private String clientIP;
        
        public ClientHandler(Socket socket) {
            this.socket = socket;
            this.clientIP = socket.getInetAddress().getHostAddress();
        }
        
        @Override
        public void run() {
            try {

                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(socket.getOutputStream(), true);
                
                // username
                out.println("ENTER_USERNAME");
                
                username = in.readLine();
                if (username == null || username.trim().isEmpty()) {
                    username = "Guest_" + (int)(Math.random() * 1000);
                }
                username = username.trim();
                
                // Check if the username already exists. If it does, append a suffix.
                String baseUsername = username;
                int suffix = 1;
                synchronized (clients) {
                    while (clients.stream().anyMatch(c -> c.username.equals(username))) {
                        username = baseUsername + "_" + suffix++;
                    }
                }
                
                // Create client information and add it to the list
                ClientInfo clientInfo = new ClientInfo(username, out, socket);
                clients.add(clientInfo);
                
                System.out.println("User '" + username + "' connected from " + clientIP);
                System.out.println("Active users: " + clients.size() + "\n");
                
                out.println("SERVER: Welcome to the chatroom, " + username + "!");
                out.println("SERVER: Type your messages below. Type '/quit' to exit.");
                
                // Broadcast User Join Message
                broadcastMessage(username + " has joined the chat!", null, clientIP);
                
                //Broadcast updated user list
                broadcastUserList();
                
                String message;
                while ((message = in.readLine()) != null) {
                    if (message.trim().isEmpty()) {
                        continue; // Ignore empty messages
                    }
                    
                    // Processing exit commands
                    if (message.equalsIgnoreCase("/quit")) {
                        out.println("SERVER: Goodbye!");
                        break;
                    }
                    
                    // Processing user list requests
                    if (message.equalsIgnoreCase("/users")) {
                        StringBuilder users = new StringBuilder("Online users: ");
                        for (ClientInfo c : clients) {
                            users.append(c.username).append(", ");
                        }
                        out.println("SERVER: " + users.toString());
                        continue;
                    }
                    
                    // Broadcast User Messages
                    broadcastMessage(message, username, clientIP);
                }
                
            } catch (IOException e) {
                System.err.println("Error with client " + username + ": " + e.getMessage());
            } finally {
                // clean
                cleanup();
            }
        }
        
        private void cleanup() {
            try {
                if (in != null) in.close();
                if (out != null) out.close();
                if (socket != null && !socket.isClosed()) {
                    socket.close();
                }
            } catch (IOException e) {
                System.err.println("Error closing resources for " + username);
            }
            
            // Remove from the online user list
            if (username != null) {
                synchronized (clients) {
                    clients.removeIf(c -> c.username.equals(username));
                }
                System.out.println("User '" + username + "' disconnected.");
                System.out.println("Active users: " + clients.size() + "\n");
                
                // Broadcast user has left
                broadcastMessage(username + " has left the chat.", null, clientIP);
                
                // Update User List
                broadcastUserList();
            }
        }
    }
}

