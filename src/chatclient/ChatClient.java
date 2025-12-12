package chatclient;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.util.Arrays;

public class ChatClient {
    
    // GUI
    private JFrame frame;
    private JTextArea messageArea;
    private JTextField inputField;
    private JButton sendButton;
    private DefaultListModel<String> userListModel;
    private JList<String> userList;
    private JButton emojiButton;
    private JLabel statusLabel;
    
    // Network connection
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private String username;
    
    // emojis array
    private static final String[] EMOJIS = {
        "😀", "😂", "😊", "😎", "😍", "😜", "😢", "😡",
        "👍", "👎", "👏", "🙏", "❤️", "🔥", "🎉", "✨"
    };
    
    public ChatClient() {
        createGUI();
    }
    
    private void createGUI() {
        frame = new JFrame("Java Chat Room");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());
        
        statusLabel = new JLabel("Connecting to server...");
        statusLabel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
        frame.add(statusLabel, BorderLayout.NORTH);
        
        // Message Display
        messageArea = new JTextArea(20, 40);
        messageArea.setEditable(false);
        messageArea.setLineWrap(true);
        messageArea.setWrapStyleWord(true);
        messageArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        JScrollPane messageScroll = new JScrollPane(messageArea);
        messageScroll.setBorder(BorderFactory.createTitledBorder("Chat Messages"));
        
        // Online User List
        userListModel = new DefaultListModel<>();
        userList = new JList<>(userListModel);
        userList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        userList.setFont(new Font("SansSerif", Font.PLAIN, 12));
        JScrollPane userScroll = new JScrollPane(userList);
        userScroll.setBorder(BorderFactory.createTitledBorder("Online Users (" + userListModel.size() + ")"));
        userScroll.setPreferredSize(new Dimension(150, 0));
        
        // Input Panel
        JPanel inputPanel = new JPanel(new BorderLayout());
        inputField = new JTextField();
        inputField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        
        sendButton = new JButton("Send");
        sendButton.setPreferredSize(new Dimension(80, 30));
        
        emojiButton = new JButton("😀");
        emojiButton.setFont(new Font("SansSerif", Font.PLAIN, 18));
        emojiButton.setPreferredSize(new Dimension(40, 30));
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        buttonPanel.add(emojiButton);
        buttonPanel.add(sendButton);
        
        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(buttonPanel, BorderLayout.EAST);
        inputPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        
        // Add components to the main window
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, messageScroll, userScroll);
        splitPane.setResizeWeight(0.8);
        
        frame.add(splitPane, BorderLayout.CENTER);
        frame.add(inputPanel, BorderLayout.SOUTH);
        
        // Set Window Properties
        frame.setSize(800, 600);
        frame.setLocationRelativeTo(null);
        
        // Add event listener
        setupEventListeners();
    }
    
    private void setupEventListeners() {
        // Send button click event
        sendButton.addActionListener(e -> sendMessage());
        
        // Enter key event for input field
        inputField.addActionListener(e -> sendMessage());
        
        // Click event for the emoji button
        emojiButton.addActionListener(e -> showEmojiPopup());
        
        // Window close event
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                disconnectFromServer();
            }
        });
    }
    
    private void showEmojiPopup() {
        JPopupMenu emojiMenu = new JPopupMenu();
        JPanel emojiPanel = new JPanel(new GridLayout(4, 4, 5, 5));
        emojiPanel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        
        for (String emoji : EMOJIS) {
            JButton emojiBtn = new JButton(emoji);
            emojiBtn.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 24));
            emojiBtn.setPreferredSize(new Dimension(45, 45));
            emojiBtn.setFocusPainted(false);
            emojiBtn.setBorderPainted(true);
            emojiBtn.setContentAreaFilled(true);
            emojiBtn.setBackground(Color.WHITE);
            emojiBtn.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY, 1));
            
            // Add hover effect
            emojiBtn.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    emojiBtn.setBackground(new Color(240, 240, 255));
                    emojiBtn.setBorder(BorderFactory.createLineBorder(Color.BLUE, 1));
                }
                
                @Override
                public void mouseExited(MouseEvent e) {
                    emojiBtn.setBackground(Color.WHITE);
                    emojiBtn.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY, 1));
                }
            });
            
            emojiBtn.addActionListener(e -> {
                inputField.setText(inputField.getText() + emoji);
                inputField.requestFocus();
                emojiMenu.setVisible(false);
            });
            
            emojiPanel.add(emojiBtn);
        }
        
        emojiMenu.add(emojiPanel);
        emojiMenu.show(emojiButton, 0, emojiButton.getHeight());
    }
    
    private void sendMessage() {
        String message = inputField.getText().trim();
        if (message.isEmpty()) {
            return;
        }
        
        // special command
        if (message.equalsIgnoreCase("/quit")) {
            out.println("/quit");
            disconnectFromServer();
            return;
        }
        
        // Send a message to the server
        out.println(message);
        inputField.setText("");
        inputField.requestFocus();
    }
    
    private void disconnectFromServer() {
        try {
            if (out != null) {
                out.println("/quit");
                out.close();
            }
            if (in != null) in.close();
            if (socket != null && !socket.isClosed()) socket.close();
        } catch (IOException e) {
        	
        }
        
        SwingUtilities.invokeLater(() -> {
            messageArea.append("\n*** Disconnected from server ***\n");
            statusLabel.setText("Disconnected");
            sendButton.setEnabled(false);
            inputField.setEnabled(false);
        });
    }
    
    public void start() throws IOException {
        
        String serverAddress = JOptionPane.showInputDialog(
            frame,
            "Enter server address:",
            "Connect to Server",
            JOptionPane.QUESTION_MESSAGE
        );
        
        if (serverAddress == null || serverAddress.trim().isEmpty()) {
            serverAddress = "localhost";
        }

        try {
            socket = new Socket(serverAddress, 12345);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);
            
            statusLabel.setText("Connected to " + serverAddress + ":12345");
            
        } catch (ConnectException e) {
            JOptionPane.showMessageDialog(
                frame,
                "Cannot connect to server at " + serverAddress + ":12345\n" +
                "Make sure the server is running.",
                "Connection Failed",
                JOptionPane.ERROR_MESSAGE
            );
            System.exit(1);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(
                frame,
                "Connection error: " + e.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE
            );
            System.exit(1);
        }
        
        // Retrieve username
        try {
            String serverMessage = in.readLine();
            if ("ENTER_USERNAME".equals(serverMessage)) {
                username = JOptionPane.showInputDialog(
                    frame,
                    "Enter your username:",
                    "Username",
                    JOptionPane.QUESTION_MESSAGE
                );
                
                if (username == null || username.trim().isEmpty()) {
                    username = "User_" + (int)(Math.random() * 1000);
                }
                
                out.println(username);
                
                // Display a welcome message
                String welcome = in.readLine();
                messageArea.append(welcome + "\n");
                
                // Read the second welcome message
                welcome = in.readLine();
                messageArea.append(welcome + "\n");
            }
        } catch (IOException e) {
            messageArea.append("Error during login: " + e.getMessage() + "\n");
        }
        
        // Start the message reception thread
        new Thread(new MessageReceiver()).start();
        
        // Display the main window
        SwingUtilities.invokeLater(() -> {
            frame.setVisible(true);
            inputField.requestFocus();
        });
    }
    
    // Message Receiving Thread
    private class MessageReceiver implements Runnable {
        @Override
        public void run() {
            try {
                String message;
                while ((message = in.readLine()) != null) {
                    final String finalMessage = message;
                    
                    SwingUtilities.invokeLater(() -> {
                        if (finalMessage.startsWith("USER_LIST:")) {
                            // Update User List
                            String users = finalMessage.substring(10);
                            userListModel.clear();
                            
                            if (!users.isEmpty()) {
                                String[] userArray = users.split(",");
                                Arrays.stream(userArray).forEach(userListModel::addElement);
                            }
                            
                            // Update Title
                            JScrollPane userScroll = (JScrollPane) userList.getParent().getParent();
                            ((javax.swing.border.TitledBorder) userScroll.getBorder())
                                .setTitle("Online Users (" + userListModel.size() + ")");
                            userScroll.repaint();
                            
                        } else {
                            // Regular message
                            messageArea.append(finalMessage + "\n");
                            
                            // Auto scroll to the bottom
                            messageArea.setCaretPosition(messageArea.getDocument().getLength());
                        }
                    });
                }
                
            } catch (IOException e) {
            	
                SwingUtilities.invokeLater(() -> {
                    messageArea.append("\n*** Lost connection to server ***\n");
                    statusLabel.setText("Disconnected");
                    sendButton.setEnabled(false);
                    inputField.setEnabled(false);
                });
            }
        }
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                ChatClient client = new ChatClient();
                client.start();
            } catch (Exception e) {
                JOptionPane.showMessageDialog(
                    null,
                    "Failed to start client: " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE
                );
                e.printStackTrace();
            }
        });
    }
}

