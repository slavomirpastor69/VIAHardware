namespace VIAHardware.Blazor.Models;

// Shape of the JSON the Web API returns from GET/PUT api/customers/{id}.
// DateOfBirth is "yyyy-MM-dd" or "" when unknown. The password is never sent.
public record CustomerProfile(
    int Id,
    string FirstName,
    string LastName,
    string Username,
    string Street,
    string City,
    string PostalCode,
    string DateOfBirth,
    string Gender);
