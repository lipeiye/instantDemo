import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;

/**
 * 即时通讯客户端
 * 功能：连接到服务器，发送和接收消息
 */
public class Client {
    // 默认连接到本机
    private static final String DEFAULT_HOST = "127.0.0.1";
    // 默认连接端口
    private static final int DEFAULT_PORT = 8888;

    public static void main(String[] args) {
        // 从命令行参数获取服务器地址和端口（如果没有提供则使用默认值）
        String host = args.length > 0 ? args[0] : DEFAULT_HOST;
        int port = args.length > 1 ? Integer.parseInt(args[1]) : DEFAULT_PORT;
        
        // 创建控制台输入流，用于读取用户输入
        BufferedReader console = new BufferedReader(new InputStreamReader(System.in));
        
        // 提示用户输入昵称
        System.out.print("Nickname: ");
        
        try {
            // 读取用户输入的昵称
            String nickname = console.readLine();
            
            // 如果输入为空，使用默认昵称
            if (nickname == null || nickname.isBlank()) {
                nickname = "Guest";
            } else {
                // 移除首尾空格
                nickname = nickname.strip();
            }
            
            // 创建 final 变量，供线程内部使用
            final String userNick = nickname;
            
            // 创建 Socket，连接到服务器
            // Socket 构造函数会立即建立连接，如果连接失败会抛出异常
            try (Socket socket = new Socket(host, port);
                 // 创建输入流，用于读取服务器发送的消息
                 BufferedReader serverReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                 // 创建输出流，用于向服务器发送消息
                 PrintWriter writer = new PrintWriter(socket.getOutputStream(), true)) {
                
                System.out.println("Connected to " + host + ":" + port);
                
                // 创建一个线程用于接收服务器的消息
                // 这样可以同时接收服务器消息和发送用户输入
                Thread listener = new Thread(() -> {
                    try {
                        String line;
                        // 持续读取服务器发送的消息
                        while ((line = serverReader.readLine()) != null) {
                            // 如果服务器要求提交昵称，就发送昵称
                            if (line.startsWith("SUBMITNICK")) {
                                writer.println(userNick);
                            } else {
                                // 否则直接打印服务器发来的消息
                                System.out.println(line);
                            }
                        }
                    } catch (IOException ignored) {
                        // 如果连接断开，线程会自动停止
                    }
                });
                
                // 设置为守护线程
                // 当主线程退出时，守护线程也会退出
                listener.setDaemon(true);
                
                // 启动接收消息的线程
                listener.start();
                
                // 主线程用于发送消息
                String input;
                // 不断读取用户在控制台的输入
                while ((input = console.readLine()) != null) {
                    // 如果用户输入 /quit，就断开连接
                    if (input.equalsIgnoreCase("/quit")) {
                        break;
                    }
                    // 向服务器发送用户输入的消息
                    writer.println(input);
                }
            }
        } catch (IOException e) {
            System.err.println("Connection failed: " + e.getMessage());
        }
    }
}
