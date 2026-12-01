namespace VIAHardware.Blazor.Models;

// Shape of the JSON the Web API returns from POST api/auth/login.
// Role is "Customer" or "Employee". UserId is the customer_id or employee_id.
public record LoggedInUser(int UserId, string Username, string FirstName, string LastName, string Role);
