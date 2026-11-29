namespace VIAHardware.Blazor.Models;

// Shape of the JSON the Web API returns for an order
public record OrderView(int Id, string CustomerName, string ProductName, int Quantity, string Status, string CreatedAt);
