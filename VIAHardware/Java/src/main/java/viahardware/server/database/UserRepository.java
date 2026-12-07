package viahardware.server.database;

import viahardware.server.model.User.Customer;
import viahardware.server.model.User.UserAccount;

import java.util.Optional;

// What login and register need from the customer and employee tables.
// Replaces the old UserDAO and CustomerDAO singletons. Same idea as OrderRepository.
public interface UserRepository {

    Optional<UserAccount> findCustomer(String username);

    Optional<UserAccount> findEmployee(String username);

    boolean customerUsernameExists(String username);

    // Saves the customer (password must already be hashed) and returns it with its new id
    Customer createCustomer(Customer customer);

    // The full customer (address, birthday, gender), or empty if the id doesn't exist
    Optional<Customer> findCustomerById(int customerId);

    // Saves everything except the username. Password must already be hashed; null keeps the current one.
    Customer updateCustomer(Customer customer);

    // Throws NotFoundException if the id doesn't exist, BusinessRuleException if the customer has orders
    void deleteCustomer(int customerId);
}
