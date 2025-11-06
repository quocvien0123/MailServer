package org.vien;

import java.io.*;
        import java.net.*;
        import java.util.*;

public class MailClientUDP {
    private static final String SERVER_IP = "172.20.10.3"; // IP của server trong LAN
    private static final int SERVER_PORT = 5000;

    public static void main(String[] args) {
        try (DatagramSocket socket = new DatagramSocket();
             Scanner scanner = new Scanner(System.in)) {

            InetAddress serverAddr = InetAddress.getByName(SERVER_IP);

            while (true) {
                System.out.println("\n--- MENU ---");
                System.out.println("1. Create account");
                System.out.println("2. Send email");
                System.out.println("3. Login (view inbox)");
                System.out.println("4. Quit");
                System.out.print("Choose: ");
                String choice = scanner.nextLine();

                String message = "";

                switch (choice) {
                    case "1":
                        System.out.print("Enter username and password: ");
                        message = "CREATE " + scanner.nextLine();
                        break;

                    case "2":
                        System.out.print("Recipient username: ");
                        String to = scanner.nextLine();
                        System.out.print("Email content: ");
                        String content = scanner.nextLine();
                        message = "SEND " + to + " " + content;
                        break;

                    case "3":
                        System.out.print("Enter username to login: ");
                        message = "LOGIN " + scanner.nextLine();
                        break;

                    case "4":
                        System.out.println("Goodbye!");
                        return;

                    default:
                        continue;
                }

                byte[] data = message.getBytes();
                DatagramPacket packet = new DatagramPacket(data, data.length, serverAddr, SERVER_PORT);
                socket.send(packet);

                byte[] buffer = new byte[4096];
                DatagramPacket response = new DatagramPacket(buffer, buffer.length);
                socket.receive(response);
                String respMsg = new String(response.getData(), 0, response.getLength());

                if (respMsg.startsWith("EMAIL_LIST:")) {
                    System.out.println("Inbox files:");
                    String[] files = respMsg.substring(11).split(";");
                    for (String f : files) System.out.println(" - " + f);
                } else {
                    System.out.println(respMsg);
                }
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}

