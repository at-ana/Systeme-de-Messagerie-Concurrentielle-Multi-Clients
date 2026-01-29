import java.io.Serializable;

public class User implements Serializable {
    private String name;
    private String phoneNumber;

    public User(String name, String phoneNumber) {
        this.name = name;
        this.phoneNumber = phoneNumber;
    }

    public String getName() { return name; }
    public String getPhoneNumber() { return phoneNumber; }
    
    @Override
        public String toString() { return name + "@" + phoneNumber; }    
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        User user = (User) o;
        return phoneNumber.equals(user.phoneNumber);
    }
    
    @Override
    public int hashCode() { return phoneNumber.hashCode(); }
}