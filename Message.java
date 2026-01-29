import java.io.Serializable;
import java.util.UUID;

public class Message<T> implements Serializable {
    public enum Type { TEXT, IMAGE, NOTIFICATION, READ_RECEIPT, HISTORY_START, HISTORY_END }

    private String id;
    private User sender;
    private User receiver;
    private T content;
    private Type type;
    
    private String relatedMessageId; 

    public Message(User sender, User receiver, T content, Type type) {
        this.id = UUID.randomUUID().toString();
        this.sender = sender;
        this.receiver = receiver;
        this.content = content;
        this.type = type;
    }

    public String getId() { return id; }
    public User getSender() { return sender; }
    public User getReceiver() { return receiver; }
    public T getContent() { return content; }
    public Type getType() { return type; }
    
    public void setReceiver(User receiver) { this.receiver = receiver; }

    // *** NEW GETTER/SETTER ***
    public String getRelatedMessageId() { return relatedMessageId; }
    public void setRelatedMessageId(String relatedMessageId) { this.relatedMessageId = relatedMessageId; }

    @Override
    public String toString() {
        if (sender == null) return "[System]: " + content;
        return sender.getName() + " @" + sender.getPhoneNumber() + " : " + content;
    }
}