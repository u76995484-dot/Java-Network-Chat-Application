package chat;

import java.io.*;
import java.net.Socket;

public class ChatClient {
    public interface Listener {
        void onEvent(String type, String[] data);
        void onDisconnected();
    }

    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private Listener listener;
    private volatile boolean connected;

    public void connect(String host, int port, Listener listener) throws IOException {
        this.listener = listener;
        socket = new Socket(host, port);
        socket.setKeepAlive(true);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), "UTF-8"));
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), "UTF-8"), true);
        connected = true;
        Thread reader = new Thread(new Runnable() {
            public void run() {
                try {
                    String line;
                    while (connected && (line = in.readLine()) != null) {
                        try {
                            String[] p = Protocol.parse(line);
                            if (p.length > 0 && ChatClient.this.listener != null) {
                                String[] data = new String[p.length - 1];
                                System.arraycopy(p, 1, data, 0, data.length);
                                ChatClient.this.listener.onEvent(p[0], data);
                            }
                        } catch (Exception ignored) {}
                    }
                } catch (IOException ignored) {
                } finally {
                    close();
                    if (ChatClient.this.listener != null) ChatClient.this.listener.onDisconnected();
                }
            }
        }, "Chat-Reader");
        reader.setDaemon(true);
        reader.start();
    }

    public synchronized void send(String... parts) {
        if (connected && out != null) out.println(Protocol.line(parts));
    }

    public void register(String username, String password) { send("REGISTER", username, password); }
    public void login(String username, String password) { send("LOGIN", username, password); }
    public void publicMessage(String message) { send("MSG", message); }
    public void privateMessage(String username, String message) { send("PRIVATE", username, message); }
    public void requestUsers() { send("USERS"); }

    public synchronized void close() {
        connected = false;
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
    }

    public boolean isConnected() { return connected; }
}
