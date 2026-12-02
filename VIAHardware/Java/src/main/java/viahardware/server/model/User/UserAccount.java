package viahardware.server.model.User;

// What login needs to know about a customer or an employee
public record UserAccount(int id, String username, String firstName, String lastName, String passwordHash)
{
}
