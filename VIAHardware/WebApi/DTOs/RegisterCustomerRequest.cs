namespace VIAHardware.WebApi.DTOs;

public record RegisterCustomerRequest(
    string FirstName,
    string LastName,
    string Username,
    string Password,
    string Street,
    string City,
    string PostalCode,
    string DateOfBirth,
    string Gender
);
