import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 即时通讯服务器
 * 功能：接收客户端连接，管理昵称，转发消息给其他客户端
 */
public class Server {
    // 服务器监听的端口号
    private static final int PORT = 8888;
    
    // 存储所有已连接的客户端处理器
    // CopyOnWriteArrayList 是线程安全的List，多个线程可以安全地访问它
    private static final CopyOnWriteArrayList<ClientHandler> CLIENTS = new CopyOnWriteArrayList<>();

    public static void main(String[] args) {
        // 获取端口号（可以通过命令行参数指定，默认8888）
        int port = args.length > 0 ? Integer.parseInt(args[0]) : PORT;
        System.out.println("Starting chat server on port " + port);
        
        try (ServerSocket listener = new ServerSocket(port)) {
            // 服务器无限循环，持续接收客户端连接
            while (true) {
                // accept() 是阻塞方法，等待客户端连接
                // 一旦有客户端连接，返回一个 Socket 对象
                Socket socket = listener.accept();
                
                // 为每个客户端创建一个处理器
                ClientHandler handler = new ClientHandler(socket);
                
                // 把这个客户端加入全局客户端列表
                CLIENTS.add(handler);
                
                // 为这个客户端创建一个新线程来处理通信
                // 这样可以同时处理多个客户端（多线程）
                new Thread(handler).start();
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        }
    }

    /**
     * 广播方法：把消息发送给除了发送者之外的所有客户端
     * @param text 要发送的消息
     * @param sender 发送者（不会把消息发回给发送者自己）
     */
    private static void broadcast(String text, ClientHandler sender) {
        // 遍历所有已连接的客户端
        for (ClientHandler client : CLIENTS) {
            // 跳过发送者自己
            if (client != sender) {
                // 发送消息给这个客户端
                client.send(text);
            }
        }
    }

    /**
     * 内部类：处理单个客户端的通信
     * 实现 Runnable 接口，这样可以在线程中运行
     */
    private static class ClientHandler implements Runnable {
        // 与客户端的 Socket 连接
        private final Socket socket;
        
        // 用于向客户端发送消息的输出流
        private PrintWriter writer;
        
        // 客户端的昵称
        private String nickname;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        /**
         * 线程运行的主方法
         * 这个方法在单独的线程中执行，处理该客户端的所有通信
         */
        @Override
        public void run() {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                // 创建输出流，用于向客户端发送消息
                // true 表示自动刷新缓冲区（每次 println 都立即发送）
                writer = new PrintWriter(socket.getOutputStream(), true);
                
                // 第1步：请求客户端提交昵称
                writer.println("SUBMITNICK");
                
                // 等待客户端读取输入流中的数据（即客户端输入的昵称）
                nickname = reader.readLine();
                
                // 如果昵称为空，就关闭连接
                if (nickname == null || nickname.isBlank()) {
                    close();
                    return;
                }
                
                // 第2步：发送欢迎消息给这个客户端
                writer.println("WELCOME " + nickname);
                
                // 第3步：通知所有其他客户端，有新用户加入
                broadcast(nickname + " joined the room", this);
                
                // 第4步：接收客户端的消息并转发
                String message;
                // 持续读取客户端发送的消息
                // readLine() 会一直阻塞，直到接收到一行数据
                while ((message = reader.readLine()) != null) {
                    // 把消息转发给所有其他客户端
                    broadcast(nickname + ": " + message, this);
                }
            } catch (IOException e) {
                System.err.println("Client error: " + e.getMessage());
            } finally {
                // 无论是否出错，都要关闭这个客户端的连接
                close();
            }
        }

        /**
         * 向这个客户端发送消息
         */
        void send(String text) {
            if (writer != null) {
                writer.println(text);
            }
        }

        /**
         * 关闭客户端连接
         */
        void close() {
            // 从客户端列表中移除这个客户端
            CLIENTS.remove(this);
            
            // 通知其他客户端，该用户离开了
            if (nickname != null) {
                broadcast(nickname + " left the room", this);
            }
            
            // 关闭 Socket 连接
            try {
                socket.close();
            } catch (IOException ignored) {}
        }
    }
}
