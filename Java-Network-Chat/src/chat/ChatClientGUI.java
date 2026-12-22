package chat;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;

public class ChatClientGUI extends JFrame {
    private final ChatClient client = new ChatClient();
    private final JTextArea chatArea = new JTextArea();
    private final JTextField messageField = new JTextField();
    private final JTextField hostField = new JTextField("127.0.0.1", 10);
    private final JTextField portField = new JTextField("5000", 5);
    private final JTextField userField = new JTextField(10);
    private final JPasswordField passField = new JPasswordField(10);
    private final JTextField targetField = new JTextField(8);
    private final JLabel status = new JLabel("Not connected");
    private final JButton connectButton = new JButton("Connect");
    private final JButton loginButton = new JButton("Login");
    private final JButton registerButton = new JButton("Register");
    private final JButton sendButton = new JButton("Send");
    private final JButton privateButton = new JButton("Private");
    private final JButton usersButton = new JButton("Users");

    public ChatClientGUI() {
        super("Java Network Chat");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(760, 520);
        setLocationRelativeTo(null);
        chatArea.setEditable(false);
        chatArea.setLineWrap(true);
        chatArea.setWrapStyleWord(true);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        top.add(new JLabel("Host:")); top.add(hostField);
        top.add(new JLabel("Port:")); top.add(portField);
        top.add(connectButton); top.add(status);

        JPanel auth = new JPanel(new FlowLayout(FlowLayout.LEFT));
        auth.add(new JLabel("Username:")); auth.add(userField);
        auth.add(new JLabel("Password:")); auth.add(passField);
        auth.add(registerButton); auth.add(loginButton);

        JPanel bottom = new JPanel(new BorderLayout(5, 5));
        bottom.add(messageField, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(new JLabel("To:")); actions.add(targetField);
        actions.add(privateButton); actions.add(usersButton); actions.add(sendButton);
        bottom.add(actions, BorderLayout.EAST);

        setLayout(new BorderLayout(5, 5));
        add(top, BorderLayout.NORTH);
        JPanel center = new JPanel(new BorderLayout());
        center.add(auth, BorderLayout.NORTH);
        center.add(new JScrollPane(chatArea), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        connectButton.addActionListener(e -> connect());
        registerButton.addActionListener(e -> register());
        loginButton.addActionListener(e -> login());
        sendButton.addActionListener(e -> sendPublic());
        messageField.addActionListener(e -> sendPublic());
        privateButton.addActionListener(e -> sendPrivate());
        usersButton.addActionListener(e -> client.requestUsers());
        setConnectedControls(false);
    }

    private void connect() {
        try {
            int port = Integer.parseInt(portField.getText().trim());
            client.connect(hostField.getText().trim(), port, new ChatClient.Listener() {
                public void onEvent(final String type, final String[] data) {
                    SwingUtilities.invokeLater(new Runnable() {
                        public void run() { handleEvent(type, data); }
                    });
                }
                public void onDisconnected() {
                    SwingUtilities.invokeLater(new Runnable() {
                        public void run() {
                            status.setText("Disconnected");
                            setConnectedControls(false);
                            append("Connection closed.");
                        }
                    });
                }
            });
            status.setText("Connected");
            setConnectedControls(true);
            append("Connected to " + hostField.getText().trim() + ":" + port);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Connection failed: " + ex.getMessage());
        }
    }

    private void register() {
        if (!client.isConnected()) { warn("Connect to the server first."); return; }
        client.register(userField.getText().trim(), new String(passField.getPassword()));
    }

    private void login() {
        if (!client.isConnected()) { warn("Connect to the server first."); return; }
        client.login(userField.getText().trim(), new String(passField.getPassword()));
    }

    private void sendPublic() {
        String message = messageField.getText().trim();
        if (message.length() == 0) return;
        client.publicMessage(message);
        messageField.setText("");
    }

    private void sendPrivate() {
        String target = targetField.getText().trim();
        String message = messageField.getText().trim();
        if (target.length() == 0 || message.length() == 0) {
            warn("Enter a recipient username and a message."); return;
        }
        client.privateMessage(target, message);
        messageField.setText("");
    }

    private void handleEvent(String type, String[] data) {
        if ("LOGIN_OK".equals(type)) append("Logged in as " + data[0]);
        else if ("USERS".equals(type)) append("Online users: " + data[0]);
        else if ("MESSAGE".equals(type)) append(data.length > 1 ? data[0] + ": " + data[1] : data[0]);
        else if ("PRIVATE".equals(type)) append("[Private from " + data[0] + "] " + data[1]);
        else if ("PRIVATE_SENT".equals(type)) append("[Private to " + data[0] + "] " + data[1]);
        else if ("INFO".equals(type) || "OK".equals(type) || "ERROR".equals(type))
            append(data.length > 0 ? data[0] : type);
    }

    private void append(String text) {
        chatArea.append(text + "\n");
        chatArea.setCaretPosition(chatArea.getDocument().getLength());
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(this, message);
    }

    private void setConnectedControls(boolean connected) {
        registerButton.setEnabled(connected);
        loginButton.setEnabled(connected);
        sendButton.setEnabled(connected);
        privateButton.setEnabled(connected);
        usersButton.setEnabled(connected);
        messageField.setEnabled(connected);
        connectButton.setEnabled(!connected);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new Runnable() {
            public void run() { new ChatClientGUI().setVisible(true); }
        });
    }
}
