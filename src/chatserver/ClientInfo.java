package chatserver;

import java.io.PrintWriter;
import java.net.Socket;

public class ClientInfo {
    public String username;
    public PrintWriter out;
    public Socket socket;
    
    public ClientInfo(String username, PrintWriter out, Socket socket) {
        this.username = username;
        this.out = out;
        this.socket = socket;
    }
}