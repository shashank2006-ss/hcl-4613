package task4_dip;

// Starter: refactor to depend on a notification abstraction supplied by constructor.
public class AlertService {
    public void alert(String recipient, String message) {
        Notifier notifier = new Notifier();
        notifier.send(recipient, message);
    }

    public static void main(String[] args) {
        new AlertService().alert("ops@example.com", "Disk space is low");
    }
}
