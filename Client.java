import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.LinkedBlockingQueue;

public class Client {
    private static Queue<Message<?>> pendingMessages = new LinkedBlockingQueue<>();
    private static boolean isRestoringHistory = false; 

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        System.out.print("Enter Name: ");
        String name = scanner.nextLine();
        System.out.print("Enter Phone: ");
        String phone = scanner.nextLine();
        User me = new User(name, phone);

        try {
            Socket socket = new Socket("localhost", 12345);
            ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
            ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
            out.writeObject(me);

            // Listener Thread
            new Thread(() -> {
                try {
                    while (true) {
                        Message<?> msg = (Message<?>) in.readObject();

                        if (msg.getType() == Message.Type.HISTORY_START) {
                            isRestoringHistory = true;
                            System.out.println("\n--- HISTORY START ---");
                            continue;
                        }
                        if (msg.getType() == Message.Type.HISTORY_END) {
                            isRestoringHistory = false;
                            System.out.println("--- HISTORY END ---\n");
                            System.out.print("> "); 
                            continue;
                        }

                        if (isRestoringHistory) {
                            
                            // Check if I am the sender
                            boolean iAmSender = msg.getSender().getPhoneNumber().equals(me.getPhoneNumber());

                            if (msg.getType() == Message.Type.READ_RECEIPT) {
                                // If I am seeing a receipt in history, it means I am the RECEIVER of the receipt
                                System.out.println("[INFO]: Message read by " + msg.getSender().toString());
                            }
                            else if (msg.getContent() instanceof ImageContent) {
                                if (iAmSender) {
                                    System.out.println("Me --> " + msg.getReceiver().toString() + " : [Image]");
                                } else {
                                    System.out.println(msg.getSender().toString() + " --> Me : [Image]");
                                }
                            } 
                            else {
                                if (iAmSender) {
                                    System.out.println("Me --> " + msg.getReceiver().toString() + " : " + msg.getContent());
                                } else {
                                    System.out.println(msg.getSender().toString() + " --> Me : " + msg.getContent());
                                }
                            }
                        } 
                        else {
                            // LIVE MESSAGES
                            if (msg.getType() == Message.Type.NOTIFICATION) {
                                System.out.println("\n[SYS]: " + msg.getContent());
                            } 
                            else if (msg.getType() == Message.Type.READ_RECEIPT) {
                                System.out.println("\n[INFO]: " + msg.getContent()); 
                            } 
                            else {
                                pendingMessages.add(msg);
                                System.out.println("\n[ALERT]: New message from " + msg.getSender().toString() + 
                                                   " (" + pendingMessages.size() + " pending). Type '/read'.");
                            }
                            if (!isRestoringHistory) System.out.print("> ");
                        }
                    }
                } catch (Exception e) { System.exit(0); }
            }).start();

            System.out.println("Commands:\n @phone text  -> Send Text\n /img phone   -> Send Image\n /read        -> Open pending");
            
            while (true) {
                String input = scanner.nextLine();

                if (input.startsWith("/read")) {
                    if (pendingMessages.isEmpty()) {
                        System.out.println("No new messages.");
                    } else {
                        Message<?> msg = pendingMessages.poll();
                        System.out.println("--- NEW MESSAGE ---");
                        
                        // Display correct Sender ID
                        System.out.println("From: " + msg.getSender().toString());
                        
                        if (msg.getContent() instanceof ImageContent) {
                            System.out.println(msg.getContent().toString());
                        } else {
                            System.out.println("Content: " + msg.getContent());
                        }
                        
                        Message<String> receipt = new Message<>(me, msg.getSender(), 
                            "Read by " + me.toString(), Message.Type.READ_RECEIPT);
                        receipt.setRelatedMessageId(msg.getId());
                        
                        out.writeObject(receipt);
                    }
                } 
                else if (input.startsWith("@")) {
                    String[] parts = input.split(" ", 2);
                    if (parts.length == 2) {
                        String targetPhone = parts[0].substring(1);
                        // Name is temporary ("Target"), Server will fix it
                        Message<String> msg = new Message<>(me, new User("Target", targetPhone), parts[1], Message.Type.TEXT);
                        out.writeObject(msg);
                    }
                }
                else if (input.startsWith("/img")) {
                     String[] parts = input.split(" ");
                     if(parts.length < 2) continue;
                     ImageContent img = new ImageContent("cat.png", " /\\_/\\\n( o.o )\n > ^ <");
                     Message<ImageContent> msg = new Message<>(me, new User("Target", parts[1]), img, Message.Type.IMAGE);
                     out.writeObject(msg);
                }
            }
        } catch (IOException e) { e.printStackTrace(); }
    }
}