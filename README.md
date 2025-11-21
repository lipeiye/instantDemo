# Java Instant Chat Demo

This project shows a simple TCP chat where multiple clients exchange messages through a central server.

## Compile
```bash
javac Server.java Client.java GUIClient.java
```

## Run the server
Open one terminal and start the server (default port 8888):
```bash
java Server
```
You can append a port if you need a custom value: `java Server 9999`.

## Run clients
Open another terminal for each participant:
```bash
java Client [host] [port]
```
`host` defaults to `127.0.0.1` and `port` defaults to `8888`.

When prompted, enter a nickname, type messages, and press Enter to broadcast them. Type `/quit` to disconnect.

## Run GUI Client
For a graphical interface, use the GUI client:
```bash
java GUIClient [host] [port]
```
A window will open where you can enter your nickname, view messages, and send messages using the input field and send button.

## Behavior
- Server prompts each client for a nickname, confirms arrival, and broadcasts join/leave events.
- The client listens for server messages while allowing the user to type concurrently.
- The server keeps broadcasting only to other clients, so your own message is not echoed back.
