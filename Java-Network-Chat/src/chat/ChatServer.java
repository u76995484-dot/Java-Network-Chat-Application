package chat;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ChatServer {
    private static final int DEFAULT_PORT = 5000;
    private final Map<String, ClientHandler> online = new ConcurrentHashMap<String, ClientHandler>();
    private final Map<String, String[]> accounts = new HashMap<String, String[]>();
    private final File accountFile = new File("data/accounts.db");
    private final File historyFile = new File("data/chat-history.txt");
    private volatile boolean running = true;

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try { port = Integer.parseInt(args[0]); }
            catch (NumberFormatException ex) {
                System.err.println("Invalid port. Using " + DEFAULT_PORT);
            }
        }
        new ChatServer().start(port);
    }

    public void start(int port) {
        loadAccounts();
        File parent = accountFile.getParentFile();
        if (parent != null) parent.mkdirs();

        System.out.println("Chat server starting on port " + port + "...");
        try (ServerSocket server = new ServerSocket(port)) {
            System.out.println("Server is ready. Press Ctrl+C to stop.");
            while (running) {
                Socket socket = server.accept();
                socket.setKeepAlive(true);
                new Thread(new ClientHandler(socket), "Client-" + socket.getRemoteSocketAddress()).start();
            }
        } catch (IOException ex) {
            System.err.println("Server error: " + ex.getMessage());
        }
    }

    private synchronized void loadAccounts() {
        if (!accountFile.exists()) return;
        try (BufferedReader reader = new BufferedReader(new FileReader(accountFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] p = line.split(":", -1);
                if (p.length == 3) accounts.put(p[0], new String[] {p[1], p[2]});
            }
        } catch (IOException ex) {
            System.err.println("Could not read accounts: " + ex.getMessage());
        }
    }

    private synchronized boolean register(String username, String password) throws Exception {
        if (!username.matches("[A-Za-z0-9_]{3,20}") || password.length() < 6) return false;
        if (accounts.containsKey(username.toLowerCase(Locale.ROOT))) return false;
        String salt = PasswordUtil.newSalt();
        String hash = PasswordUtil.hash(password, salt);
        accounts.put(username.toLowerCase(Locale.ROOT), new String[] {salt, hash});
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(accountFile, true))) {
            writer.write(username.toLowerCase(Locale.ROOT) + ":" + salt + ":" + hash);
            writer.newLine();
        }
        return true;
    }

    private synchronized boolean authenticate(String username, String password) throws Exception {
        String[] record = accounts.get(username.toLowerCase(Locale.ROOT));
        return record != null && PasswordUtil.verify(password, record[0], record[1]);
    }

    private void broadcast(String message) {
        for (ClientHandler client : online.values()) client.send("MESSAGE", "SERVER", message);
    }

    private void sendUserList() {
        List<String> names = new ArrayList<String>(online.keySet());
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        String joined = names.isEmpty() ? "" : join(names, ", ");
        for (ClientHandler client : online.values()) client.send("USERS", joined);
    }

    private String join(List<String> items, String separator) {
        StringBuilder b = new StringBuilder();
        for (String item : items) {
            if (b.length() > 0) b.append(separator);
            b.append(item);
        }
        return b.toString();
    }

    private synchronized void saveHistory(String line) {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(historyFile, true))) {
            writer.write(line);
            writer.newLine();
        } catch (IOException ex) {
            System.err.println("Could not save history: " + ex.getMessage());
        }
    }

    private class ClientHandler implements Runnable {
        private final Socket socket;
        private BufferedReader in;
        private PrintWriter out;
        private String username;

        ClientHandler(Socket socket) { this.socket = socket; }

        public void run() {
            try {
                in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
                out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
                send("INFO", "Connected. Please register or log in.");
                String line;
                while ((line = in.readLine()) != null) {
                    String[] p;
                    try { p = Protocol.parse(line); }
                    catch (Exception bad) { send("ERROR", "Malformed request."); continue; }
                    if (p.length == 0) continue;
                    handle(p);
                }
            } catch (IOException ex) {
                // Client disconnected.
            } finally {
                disconnect();
            }
        }

        private void handle(String[] p) {
            String command = p[0];
            try {
                if ("REGISTER".equals(command) && p.length == 3) {
                    boolean ok = register(p[1], p[2]);
                    send(ok ? "OK" : "ERROR", ok ? "Registration successful. You can now log in."
                            : "Registration failed. Use a unique 3-20 character username and password of at least 6 characters.");
                } else if ("LOGIN".equals(command) && p.length == 3) {
                    if (username != null) { send("ERROR", "You are already logged in."); return; }
                    if (!authenticate(p[1], p[2])) { send("ERROR", "Invalid username or password."); return; }
                    String key = p[1].toLowerCase(Locale.ROOT);
                    if (online.putIfAbsent(key, this) != null) { send("ERROR", "This account is already online."); return; }
                    username = p[1];
                    send("LOGIN_OK", username);
                    broadcast(username + " joined the chat.");
                    sendUserList();
                } else if ("MSG".equals(command) && p.length == 2) {
                    if (!requireLogin()) return;
                    String message = p[1].trim();
                    if (message.length() == 0) return;
                    if (message.length() > 1000) { send("ERROR", "Message is too long (maximum 1000 characters)."); return; }
                    String formatted = username + ": " + message;
                    broadcast(formatted);
                    saveHistory(new Date() + " " + formatted);
                } else if ("PRIVATE".equals(command) && p.length == 3) {
                    if (!requireLogin()) return;
                    String target = p[1].toLowerCase(Locale.ROOT);
                    ClientHandler recipient = online.get(target);
                    if (recipient == null) { send("ERROR", "That user is not online."); return; }
                    if (recipient == this) { send("ERROR", "You cannot send a private message to yourself."); return; }
                    recipient.send("PRIVATE", username, p[2]);
                    send("PRIVATE_SENT", p[1], p[2]);
                    saveHistory(new Date() + " [PRIVATE] " + username + " -> " + p[1] + ": " + p[2]);
                } else if ("USERS".equals(command)) {
                    if (!requireLogin()) return;
                    List<String> names = new ArrayList<String>(online.keySet());
                    Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
                    send("USERS", join(names, ", "));
                } else if ("QUIT".equals(command)) {
                    disconnect();
                } else {
                    send("ERROR", "Unknown command or invalid request.");
                }
            } catch (Exception ex) {
                send("ERROR", "Request failed: " + ex.getMessage());
            }
        }

        private boolean requireLogin() {
            if (username == null) { send("ERROR", "Please log in first."); return false; }
            return true;
        }

        synchronized void send(String... parts) {
            if (out != null) out.println(Protocol.line(parts));
        }

        private void disconnect() {
            if (username != null) {
                online.remove(username.toLowerCase(Locale.ROOT), this);
                broadcast(username + " left the chat.");
                username = null;
                sendUserList();
            }
            try { socket.close(); } catch (IOException ignored) {}
        }
    }
}
