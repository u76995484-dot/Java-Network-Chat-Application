package chat;

import java.util.Scanner;

public class ConsoleChatClient {
    private static volatile boolean loggedIn = false;

    public static void main(String[] args) {
        final ChatClient client = new ChatClient();
        String host = args.length > 0 ? args[0] : "127.0.0.1";
        int port = args.length > 1 ? parsePort(args[1]) : 5000;

        try {
            client.connect(host, port, new ChatClient.Listener() {
                public void onEvent(String type, String[] data) {
                    if ("LOGIN_OK".equals(type)) loggedIn = true;
                    if (data.length > 0) {
                        StringBuilder b = new StringBuilder(type).append(": ");
                        for (int i = 0; i < data.length; i++) {
                            if (i > 0) b.append(" ");
                            b.append(data[i]);
                        }
                        System.out.println("\n" + b);
                        System.out.print("> ");
                    }
                }
                public void onDisconnected() {
                    System.out.println("\nDisconnected from server.");
                    loggedIn = false;
                }
            });
        } catch (Exception ex) {
            System.out.println("Cannot connect: " + ex.getMessage());
            return;
        }

        System.out.println("Console Chat Client");
        System.out.println("Commands: /register username password | /login username password");
        System.out.println("/msg text | /pm username text | /users | /quit");
        Scanner scanner = new Scanner(System.in);
        while (client.isConnected()) {
            System.out.print("> ");
            if (!scanner.hasNextLine()) break;
            String input = scanner.nextLine().trim();
            if (input.startsWith("/register ")) {
                String[] p = input.split("\\s+", 3);
                if (p.length == 3) client.register(p[1], p[2]);
                else System.out.println("Usage: /register username password");
            } else if (input.startsWith("/login ")) {
                String[] p = input.split("\\s+", 3);
                if (p.length == 3) client.login(p[1], p[2]);
                else System.out.println("Usage: /login username password");
            } else if (input.startsWith("/msg ")) {
                client.publicMessage(input.substring(5));
            } else if (input.startsWith("/pm ")) {
                String[] p = input.split("\\s+", 3);
                if (p.length == 3) client.privateMessage(p[1], p[2]);
                else System.out.println("Usage: /pm username message");
            } else if ("/users".equals(input)) {
                client.requestUsers();
            } else if ("/quit".equals(input)) {
                client.send("QUIT");
                client.close();
                break;
            } else if (!input.isEmpty()) {
                System.out.println("Unknown command. Type one of the commands shown above.");
            }
        }
        client.close();
        scanner.close();
    }

    private static int parsePort(String value) {
        try { return Integer.parseInt(value); } catch (NumberFormatException ex) { return 5000; }
    }
}
