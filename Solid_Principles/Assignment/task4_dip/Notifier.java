package task4_dip;

// Starter: notification is a concrete implementation coupled to the service.
public class Notifier {
    public void send(String recipient, String message) {
        System.out.println("Email to " + recipient + ": " + message);
    }
}
