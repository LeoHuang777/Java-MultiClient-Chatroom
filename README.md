# Java Final Project: Multi-Client Chatroom System

## 1. Project Overview

This project is a real-time, multi-client chat application built using Java. It utilizes a Client-Server (C/S) architecture where multiple users can connect concurrently to a central server via a Graphical User Interface (GUI) to exchange messages in real-time. The system ensures data persistence by saving all chat history to an external database.

## 2. Advanced Java Concepts Used

This project design successfully goes beyond a simple three-tier CRUD system by incorporating key advanced concepts, emphasizing multi-user concurrency, networking, and data integrity.

| Concept                                   | Implementation Details                                       |
| :---------------------------------------- | :----------------------------------------------------------- |
| **Multithreading**                        | **Concurrency** on the server side (`ChatServer`) is achieved by creating a separate **`ClientHandler`** thread for every connected user. This ensures smooth, non-blocking message processing and concurrent handling of multiple I/O streams. The client also uses a dedicated thread (`MessageReceiver`) to listen for incoming data, preventing the GUI from freezing. |
| **Networking (Sockets)**                  | **Real-Time Communication**: Utilizes Java's core networking classes (`ServerSocket`, `Socket`, `PrintWriter`, `BufferedReader`) to establish and maintain stable, bidirectional TCP/IP connections between the server and all clients. |
| **Graphical User Interface (GUI)**        | **User Experience**: The client (`ChatClient`) is built using the **Swing** library, providing a rich interface with a live message area, dynamic online user list (JList), and user-friendly input controls, including an emoji selector. |
| **Database Persistence (JDBC)**           | **Data Storage**: Uses **JDBC** to connect to an external SQLite database (`chat_history.db`). All chat messages are logged to the database, capturing the sender, message content, timestamp, and client IP address. |
| **Concurrency Control & Synchronization** | **Thread Safety**: Employs the thread-safe collection **`CopyOnWriteArrayList`** to manage the dynamic list of active clients. Key operations like message broadcasting are protected using the **`synchronized`** keyword to prevent race conditions. |
| **Transaction Atomicity**                 | **Data Integrity**: The `saveMessageToDB` method implements explicit transaction control using JDBC (`conn.setAutoCommit(false)` and `conn.commit()`). This guarantees that each message is written to the database as a single, indivisible (atomic) operation, which is crucial for maintaining data integrity in a concurrent, multi-user environment. |

## 3. System Design and Architecture

### 3.1. Architecture

The system operates on a robust Client-Server architecture with a dedicated database layer. 

[Image of the client-server-database architecture]


### 3.2. Component Responsibilities

* **`ChatServer`**: Listens for connections, initializes the database, manages the client list, spawns `ClientHandler` threads, and broadcasts messages received from any thread to all connected clients.
* **`ClientHandler`**: A server-side thread dedicated to a single client. It handles the client's login, message parsing, and disconnection lifecycle, ensuring the server can scale to multiple users.
* **`ChatClient`**: Presents the user interface, manages user input, and uses the background `MessageReceiver` thread to process server data, including chat messages and user list updates (using the internal `USER_LIST:` protocol).

## 4. Running the Project (Eclipse Instructions)

### 4.1. Prerequisites and Setup

1.  **Java Environment**: JDK 8 or newer.
2.  **External Library**: You **must** include the **SQLite JDBC driver JAR** file in your project's build path.
    * *Example File*: `sqlite-jdbc-<version>.jar` (e.g., `sqlite-jdbc-3.51.1.0.jar`).
    * **Eclipse Setup**: Right-click project > Properties > Java Build Path > Libraries tab > Add External JARs.

### 4.2. Step-by-Step Execution

#### Step 1: Launch the Server

1.  In Eclipse, navigate to the `ChatServer.java` file (located in the `chatserver` package).
2.  **Run As** > **Java Application**.
3.  *Expected Output*: The server console will confirm the database setup, table creation/verification, and display the message: `"Server is listening on port 12345"`.

#### Step 2: Launch the Client

1.  In Eclipse, navigate to the `ChatClient.java` file (located in the `chatclient` package).
2.  **Run As** > **Java Application**.
3.  A dialog box will prompt you for the **Server Address** (enter `localhost` or press Enter for default).
4.  A second dialog will prompt you for a **Username**.

**To test the concurrency and multi-client functionality, repeat Step 2 to launch a second, third, or fourth instance of the `ChatClient`.**

### 4.3. Test Commands

* **`/quit`**: Type in the client input field to gracefully disconnect from the server.
* **`/users`**: Type in the client input field to receive a list of currently online users (also visible in the GUI side panel).
* **Check Persistence**: Verify that the server's working directory contains the `chat_history.db` file, which stores all communication.