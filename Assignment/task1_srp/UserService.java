package task1_srp;


public class UserService {
    public void register(String name, String email) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name is required");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("A valid email is required");
        }

        // Pretend persistence.
        System.out.println("Saving user: " + name + " <" + email + ">");

        // Pretend email delivery.
        System.out.println("Sending welcome email to " + email);
    }

    public static void main(String[] args) {
        new UserService().register("Ada", "ada@example.com");
    }
}
