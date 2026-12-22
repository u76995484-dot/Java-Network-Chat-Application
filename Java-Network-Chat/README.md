# Java Multi-Client Chat Application

A client-server chat application built with Java Standard Library. It supports multiple clients, a Swing graphical interface, a console interface, account registration/login, public chat, private messages, and an online-user list.

## Requirements

- Java Development Kit (JDK) 8 or newer.
- No external Java libraries are required.
- The server and clients must be able to reach each other over TCP port `5000` (or the port you choose).

> Java cannot run on literally every device without a compatible Java runtime. Install a JDK to compile the source code. A Java runtime is required to run compiled classes.

## Build on Windows

1. Install a JDK and make sure `java` and `javac` work in Command Prompt.
2. Open this project folder.
3. Double-click `build.bat`.
4. Compiled classes will be placed in `out`.

## Run locally

1. Double-click `run-server.bat` and keep its window open.
2. Double-click `run-gui-client.bat` to open a graphical client.
3. Run `run-gui-client.bat` again to open another client, or use `run-console-client.bat`.
4. Connect to `127.0.0.1`, port `5000`.
5. Register a new account, then log in.

To connect from another computer on the same network, use the server computer's LAN IP address instead of `127.0.0.1`. Allow the server through Windows Firewall if prompted.

## Console commands

- `/register username password`
- `/login username password`
- `/msg your message`
- `/pm username your private message`
- `/users`
- `/quit`

Usernames must contain 3-20 letters, digits, or underscores. Passwords must contain at least 6 characters.

## Data files

The server creates `data/accounts.db` and `data/chat-history.txt` in its working directory. Passwords are stored as salted PBKDF2 hashes, not plain text.

## Project structure

- `src/chat/ChatServer.java` — multi-client TCP server.
- `src/chat/ChatClient.java` — shared client networking layer.
- `src/chat/ChatClientGUI.java` — Swing graphical client.
- `src/chat/ConsoleChatClient.java` — command-line client.
- `src/chat/Protocol.java` — simple Base64-encoded line protocol.
- `src/chat/PasswordUtil.java` — password hashing utility.

## Limitations and security notes

This is an educational networking project, not a production messaging service. Traffic is not encrypted with TLS, and private messages are private only in the application routing sense. Do not use real passwords. Account storage is a simple local file and is intended for demonstration.

## GitHub

Create a new repository, for example `Java-Network-Chat`, then upload the project folder contents. Do not upload generated `out/` files or runtime account/history data; `.gitignore` excludes them.
