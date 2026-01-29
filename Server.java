import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
@SuppressWarnings("unchecked")

public class Server {
    private static BlockingQueue<Message<?>> messageQueue = new ArrayBlockingQueue<>(100);
    private static ConcurrentHashMap<String, ObjectOutputStream> activeClients = new ConcurrentHashMap<>();
    private static ConcurrentHashMap<String, User> registeredUsers = new ConcurrentHashMap<>();
    
    private static final String HISTORY_FILE = "history.dat";
    private static final String USERS_FILE = "users.dat";

    public static void main(String[] args) {
        System.out.println("-----------------------------------------");
        System.out.println("SERVER STARTED ON PORT 12345");
        loadRegisteredUsers();
        
        System.out.println("REGISTERED USERS DATABASE:");
        if(registeredUsers.isEmpty()) System.out.println(" (Empty)");
        for(User u : registeredUsers.values()) {
            System.out.println(" - " + u.toString());
        }
        System.out.println("-----------------------------------------\n");

        new Thread(new MessageDispatcher()).start();

        try (ServerSocket serverSocket = new ServerSocket(12345)) {
            while (true) {
                Socket socket = serverSocket.accept();
                new Thread(new ClientHandler(socket)).start(); 
            }
        } catch (IOException e) { e.printStackTrace(); }
    }

    private static void loadRegisteredUsers() {
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(USERS_FILE))) {
            registeredUsers.putAll((Map<String, User>) ois.readObject());
        } catch (Exception e) {}
    }

    private static synchronized void saveRegisteredUsers() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(USERS_FILE))) {
            oos.writeObject(registeredUsers);
        } catch (IOException e) {}
    }

    // --- CONSUMER ---
    static class MessageDispatcher implements Runnable {
        @Override
        public void run() {
            try {
                while (true) {
                    Message<?> msg = messageQueue.take();
                    
                    if (msg.getType() == Message.Type.NOTIFICATION) {
                        for (ObjectOutputStream out : activeClients.values()) {
                            try { out.writeObject(msg); out.flush(); } catch (IOException e) {}
                        }
                    } else if (msg.getReceiver() != null) {
                        ObjectOutputStream targetOut = activeClients.get(msg.getReceiver().getPhoneNumber());
                        
                        if (targetOut != null) {
                            try { targetOut.writeObject(msg); targetOut.flush(); } catch (IOException e) {}
                            System.out.println("[REALTIME]: Message delivered to " + msg.getReceiver().getName());
                        } else {
                            System.out.println("[REALTIME]: User " + msg.getReceiver().getName() + " is OFFLINE. Queued.");
                            // Notify Sender
                            ObjectOutputStream senderOut = activeClients.get(msg.getSender().getPhoneNumber());
                            if (senderOut != null) {
                                // Don't send this if it's just a receipt, otherwise it gets annoying
                                if (msg.getType() != Message.Type.READ_RECEIPT) {
                                    senderOut.writeObject(new Message<>(null, null, 
                                        "(User " + msg.getReceiver().getName() + " is offline. Saved to history.)", Message.Type.NOTIFICATION));
                                }
                            }
                        }
                    }
                }
            } catch (Exception e) { }
        }
    }

    // --- CLIENT HANDLER ---
    static class ClientHandler implements Runnable {
        private Socket socket;
        private ObjectOutputStream out;
        private ObjectInputStream in;
        private User currentUser;

        public ClientHandler(Socket socket) { this.socket = socket; }

        @Override
        public void run() {
            try {
                out = new ObjectOutputStream(socket.getOutputStream());
                in = new ObjectInputStream(socket.getInputStream());

                User tempUser = (User) in.readObject();

                synchronized (activeClients) {
                    if (activeClients.containsKey(tempUser.getPhoneNumber())) {
                        out.writeObject(new Message<>(null, null, "Already connected!", Message.Type.NOTIFICATION));
                        return;
                    }
                    registeredUsers.put(tempUser.getPhoneNumber(), tempUser); 
                    saveRegisteredUsers();
                    currentUser = tempUser;
                    activeClients.put(currentUser.getPhoneNumber(), out);
                }
                
                System.out.println("[EVENT]: " + currentUser.toString() + " JOINED.");
                messageQueue.put(new Message<>(null, null, "User joined: " + currentUser.toString(), Message.Type.NOTIFICATION));

                restoreHistorySmart(out, currentUser);

                while (true) {
                    Message<?> msg = (Message<?>) in.readObject();
                    
                    if (msg.getReceiver() != null) {
                        User realReceiver = registeredUsers.get(msg.getReceiver().getPhoneNumber());
                        if (realReceiver != null) msg.setReceiver(realReceiver);
                    }

                    System.out.println("[LOG]: " + msg.getSender().getName() + " -> " + 
                        (msg.getReceiver() != null ? msg.getReceiver().getName() : "ALL") + 
                        " [" + msg.getType() + "]");

                    saveMessageToHistory(msg); 
                    messageQueue.put(msg);     
                }
            } catch (Exception e) {
                if (currentUser != null) {
                    System.out.println("[EVENT]: " + currentUser.getName() + " DISCONNECTED.");
                    activeClients.remove(currentUser.getPhoneNumber());
                }
            }
        }

        private void restoreHistorySmart(ObjectOutputStream clientOut, User user) {
            File file = new File(HISTORY_FILE);
            if (!file.exists()) return;

            List<Message<?>> allMessages = new ArrayList<>();
            Set<String> readMessageIds = new HashSet<>();

            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
                while (true) {
                    try {
                        Message<?> m = (Message<?>) ois.readObject();
                        allMessages.add(m);
                        if (m.getType() == Message.Type.READ_RECEIPT && m.getRelatedMessageId() != null) {
                            readMessageIds.add(m.getRelatedMessageId());
                        }
                    } catch (EOFException e) { break; }
                }
            } catch (Exception e) { }

            List<Message<?>> archivedHistory = new ArrayList<>(); 
            List<Message<?>> missedMessages = new ArrayList<>();  

            for (Message<?> msg : allMessages) {
                boolean isSender = msg.getSender() != null && msg.getSender().getPhoneNumber().equals(user.getPhoneNumber());
                boolean isReceiver = msg.getReceiver() != null && msg.getReceiver().getPhoneNumber().equals(user.getPhoneNumber());

                if (isSender || isReceiver) {

                    if (msg.getType() == Message.Type.READ_RECEIPT) {
                        // If I AM THE RECEIVER of the receipt (meaning I sent the original message),
                        // I want to see this receipt in my history so I know they read it.
                        if (isReceiver) {
                            archivedHistory.add(msg);
                        }
                        // If I AM THE SENDER of the receipt (I read someone else's message),
                        // I don't need to see it again.
                        continue; 
                    }

                    if (isSender) {
                        archivedHistory.add(msg);
                    } 
                    else if (isReceiver) {
                        if (readMessageIds.contains(msg.getId())) {
                            archivedHistory.add(msg); 
                        } else {
                            missedMessages.add(msg); 
                        }
                    }
                }
            }

            try {
                clientOut.writeObject(new Message<>(null, null, "Start", Message.Type.HISTORY_START));
                for (Message<?> m : archivedHistory) {
                    clientOut.writeObject(m);
                }
                clientOut.writeObject(new Message<>(null, null, "End", Message.Type.HISTORY_END));

                for (Message<?> m : missedMessages) {
                    clientOut.writeObject(m);
                }
                
            } catch (IOException e) { e.printStackTrace(); }
        }

        private synchronized void saveMessageToHistory(Message<?> msg) {
            File file = new File(HISTORY_FILE);
            boolean append = file.exists() && file.length() > 0;
            try (FileOutputStream fos = new FileOutputStream(file, true);
                 ObjectOutputStream oos = append ? new AppendingObjectOutputStream(fos) : new ObjectOutputStream(fos)) {
                oos.writeObject(msg);
            } catch (IOException e) {}
        }
    }
    
    static class AppendingObjectOutputStream extends ObjectOutputStream {
        public AppendingObjectOutputStream(OutputStream out) throws IOException { super(out); }
        @Override protected void writeStreamHeader() throws IOException { reset(); }
    }
}