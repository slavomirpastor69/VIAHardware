namespace VIAHardware.Blazor.Models;

// Shape of the JSON the Web API returns for an order
public record OrderView(
    int Id,
    int CustomerId,
    string CustomerName,
    int? HandledBy,
    string OrderDate,
    string Status,
    string DeliveryType,
    string? DeliveryAddress,
    string? PickupTime,
    string? DeclineReason,
    List<OrderItemView> Items,
    double Total);

public record OrderItemView(int ProductId, string ProductName, int Quantity, double UnitPrice);
