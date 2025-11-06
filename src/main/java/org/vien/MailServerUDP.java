package org.vien;

import java.io.*;
import java.net.*;
import java.text.SimpleDateFormat;
import java.util.Date;

public class MailServerUDP {
    private static final int PORT = 5000;
    private static final String MAIL_DIR = "mailbox";

    public static void main(String[] args) {
        try {
            File dir = new File(MAIL_DIR);
            if (!dir.exists()) dir.mkdir();

            DatagramSocket socket = new DatagramSocket(PORT);
            byte[] buffer = new byte[4096];
            System.out.println("UDP Mail Server is running on port " + PORT + "...");

            while (true) {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);

                String msg = new String(packet.getData(), 0, packet.getLength());
                InetAddress clientAddr = packet.getAddress();
                int clientPort = packet.getPort();

                String response = handleCommand(msg, clientAddr);
                byte[] respData = response.getBytes();
                DatagramPacket respPacket = new DatagramPacket(respData, respData.length, clientAddr, clientPort);
                socket.send(respPacket);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static String handleCommand(String msg, InetAddress clientAddr) {
        try {
            String[] parts = msg.split(" ", 4);
            String cmd = parts[0].toUpperCase();

            switch (cmd) {
                case "CREATE": {
                    // Format: CREATE <username> <password>
                    if (parts.length < 3) return "Invalid CREATE format! Use: CREATE <username> <password>";

                    String username = parts[1].trim();
                    String password = parts[2].trim();

                    File userDir = new File(MAIL_DIR + "/" + username);
                    if (userDir.exists()) return "Account already exists!";
                    userDir.mkdir();

                    String time = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date());
                    File infoFile = new File(userDir, "account_info.txt");
                    try (FileWriter writer = new FileWriter(infoFile)) {
                        writer.write("Username: " + username + "\n");
                        writer.write("Password: " + password + "\n");
                        writer.write("Created at: " + time + "\n");
                        writer.write("Client IP: " + clientAddr.getHostAddress() + "\n");
                        writer.write("-----------------------------\n");
                    }

                    // Tạo file chào mừng
                    File welcomeFile = new File(userDir, "new_email.txt");
                    try (FileWriter writer = new FileWriter(welcomeFile)) {
                        writer.write("Thank you for using this service.\nWe hope that you will feel comfortable...");
                    }

                    return "Account created successfully!";
                }

                case "SEND": {
                    // Format: SEND <recipient> <message>
                    if (parts.length < 3) return "Invalid SEND format! Use: SEND <recipient> <message>";

                    String recipient = parts[1].trim();
                    String content = parts.length >= 3 ? parts[2].trim() : "";

                    File recipientDir = new File(MAIL_DIR, recipient);
                    if (!recipientDir.exists()) return "Recipient not found!";

                    // Lấy thông tin người gửi theo IP
                    String senderUsername = findUsernameByIP(clientAddr.getHostAddress());
                    if (senderUsername == null) senderUsername = "Unknown";

                    // Ghi email
                    String filename = "email_" + System.currentTimeMillis() + ".txt";
                    File emailFile = new File(recipientDir, filename);
                    try (FileWriter writer = new FileWriter(emailFile)) {
                        writer.write("From: " + senderUsername + "\n");
                        writer.write("Client IP: " + clientAddr.getHostAddress() + "\n");
                        writer.write("Sent at: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()) + "\n");
                        writer.write("-----------------------------\n");
                        writer.write("Content: " + content);
                    }

                    System.out.println("📨 Email saved to: " + emailFile.getAbsolutePath());
                    return "Email sent to " + recipient + "!";
                }

                case "LOGIN": {
                    // Format: LOGIN <username> <password>
                    if (parts.length < 3) return "Invalid LOGIN format! Use: LOGIN <username> <password>";

                    String username = parts[1].trim();
                    String password = parts[2].trim();

                    File userDir = new File(MAIL_DIR + "/" + username);
                    if (!userDir.exists()) return "Account not found!";

                    File infoFile = new File(userDir, "account_info.txt");
                    if (!infoFile.exists()) return "Account data missing!";

                    try (BufferedReader reader = new BufferedReader(new FileReader(infoFile))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            if (line.startsWith("Password: ")) {
                                String storedPass = line.substring(10).trim();
                                if (!storedPass.equals(password)) {
                                    return "Invalid password!";
                                }
                                break;
                            }
                        }
                    }

                    // Lấy danh sách email
                    File[] files = userDir.listFiles((dir, name) -> name.endsWith(".txt"));
                    if (files == null || files.length == 0) return "No emails found.";

                    StringBuilder sb = new StringBuilder();
                    sb.append("EMAIL_LIST:");
                    for (File f : files) sb.append(f.getName()).append(";");
                    return sb.toString();
                }

                default:
                    return "Unknown command!";
            }
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    /**
     * Tìm username dựa theo địa chỉ IP trong file account_info.txt của từng user
     */
    private static String findUsernameByIP(String ip) {
        File mailDir = new File(MAIL_DIR);
        File[] users = mailDir.listFiles(File::isDirectory);
        if (users == null) return null;

        for (File userDir : users) {
            File infoFile = new File(userDir, "account_info.txt");
            if (!infoFile.exists()) continue;

            try (BufferedReader reader = new BufferedReader(new FileReader(infoFile))) {
                String line;
                String username = null;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("Username: ")) {
                        username = line.substring(10).trim();
                    } else if (line.startsWith("Client IP: ") && line.contains(ip)) {
                        return username;
                    }
                }
            } catch (IOException ignored) {
            }
        }
        return null;
    }
}
