package viahardware.server.model.User;

import java.time.LocalDate;
import java.time.Period;

public class Customer
{
    private String username, password, firstName, lastName, gender;
    private Address address;
    private int age, customerId;
    private LocalDate dateOfBirth, today;

    public Customer(String firstName, String lastName, String username, String password, Address address,
        LocalDate dateOfBirth, String gender, int customerId)
    {
        this.firstName = firstName;
        this.lastName = lastName;
        this.username = username;
        this.password = password;
        this.address = address;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.customerId = customerId;
        age = dateOfBirth == null ? 0 : Period.between(dateOfBirth, LocalDate.now()).getYears();
    }

    public Customer(String firstName, String lastName, String username, String password, Address address,
        LocalDate dateOfBirth, String gender)
    {
        this.firstName = firstName;
        this.lastName = lastName;
        this.username = username;
        this.password = password;
        this.address = address;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        age = dateOfBirth == null ? 0 : Period.between(dateOfBirth, LocalDate.now()).getYears();
    }

    public int getCustomerId()
    {
        return customerId;
    }

    public void setCustomerId(int customerId)
    {
        this.customerId = customerId;
    }

    public String getUsername()
    {
        return username;
    }

    public String getPassword()
    {
        return password;
    }

    public Address getAddress()
    {
        return address;
    }

    public String getFirstName()
    {
        return firstName;
    }

    public String getLastName()
    {
        return lastName;
    }

    public int getAge()
    {
        return age;
    }

    public LocalDate getDateOfBirth()
    {
        return dateOfBirth;
    }

    public String getGender()
    {
        return gender;
    }
}
