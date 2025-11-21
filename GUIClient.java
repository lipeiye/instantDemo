import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * 即时通讯图形化客户端
 * 使用Swing GUI界面
 */
public class GUIClient extends JFrame {
    private static final String DEFAULT_HOST = "127.0.0.1";
    private static final int DEFAULT_PORT = 8888;

    private JTextArea messageArea;
    private JTextField inputField;
    private JButton sendButton;
    private PrintWriter writer;
    private String nickname;

    public GUIClient(String host, int port) {
        setTitle("即时通讯客户端");
        setSize(400, 300);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // 消息显示区域
        messageArea = new JTextArea();
        messageArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(messageArea);
        add(scrollPane, BorderLayout.CENTER);

        // 输入面板
        JPanel inputPanel = new JPanel(new BorderLayout());
        inputField = new JTextField();
        sendButton = new JButton("发送");
        inputPanel.add(inputField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);
        add(inputPanel, BorderLayout.SOUTH);

        // 发送按钮事件
        sendButton.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                sendMessage();
            }
        });

        // 输入框回车事件
        inputField.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                sendMessage();
            }
        });

        setVisible(true);

        // 连接服务器
        connectToServer(host, port);
    }

    private void connectToServer(String host, int port) {
        // 获取服务器地址
        String serverAddress = JOptionPane.showInputDialog(this,
            "请输入服务器地址 (例如: 192.168.1.100):", host);
        if (serverAddress == null || serverAddress.trim().isEmpty()) {
            serverAddress = host;
        }
        host = serverAddress.trim();

        // 获取昵称
        nickname = JOptionPane.showInputDialog(this, "请输入昵称:", "Guest");
        if (nickname == null || nickname.trim().isEmpty()) {
            nickname = "Guest";
        }

        Socket socket = null;
        try {
            socket = new Socket(host, port);
            BufferedReader serverReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            writer = new PrintWriter(socket.getOutputStream(), true);

            messageArea.append("连接到 " + host + ":" + port + "\n");

            // 启动接收消息线程
            new Thread(() -> {
                try {
                    String line;
                    while ((line = serverReader.readLine()) != null) {
                        final String message = line;
                        if (message.startsWith("SUBMITNICK")) {
                            writer.println(nickname);
                        } else if (!message.startsWith(nickname + ": ")) {
                            // 过滤掉自己发送的消息（避免重复显示）
                            SwingUtilities.invokeLater(() -> messageArea.append(message + "\n"));
                        }
                    }
                } catch (IOException e) {
                    SwingUtilities.invokeLater(() -> messageArea.append("连接断开\n"));
                }
            }).start();

        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "连接失败: " + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }

    private void sendMessage() {
        String message = inputField.getText().trim();
        if (!message.isEmpty()) {
            writer.println(message);
            // 在本地立即显示自己发送的消息
            messageArea.append(nickname + ": " + message + "\n");
            inputField.setText("");
        }
    }

    public static void main(String[] args) {
        String host = args.length > 0 ? args[0] : DEFAULT_HOST;
        int port = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_PORT;

        SwingUtilities.invokeLater(() -> new GUIClient(host, port));
    }
}