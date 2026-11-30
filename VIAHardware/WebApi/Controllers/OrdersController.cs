using Grpc.Core;
using Microsoft.AspNetCore.Mvc;
using VIAHardware.Grpc;
using GrpcStatus = Grpc.Core.StatusCode;

namespace VIAHardware.WebApi.Controllers;

[ApiController]
[Route("api/[controller]")]
public class OrdersController : ControllerBase
{
    private readonly OrderService.OrderServiceClient javaServer;

    public OrdersController(OrderService.OrderServiceClient javaServer)
    {
        this.javaServer = javaServer;
    }

    // GET api/orders
    [HttpGet]
    public async Task<IActionResult> GetAll()
    {
        try
        {
            OrderList reply = await javaServer.GetOrdersAsync(new GetOrdersRequest());
            return Ok(reply.Orders.Select(ToJson));
        }
        catch (RpcException e)
        {
            return FromGrpcError(e);
        }
    }

    // POST api/orders
    // body: { "customerId": 1, "deliveryType": "Pickup", "pickupTime": "2026-12-01T14:30",
    //         "deliveryAddress": null, "items": [ { "productId": 1, "quantity": 2 } ] }
    [HttpPost]
    public async Task<IActionResult> Create([FromBody] CreateOrderBody body)
    {
        if (!Enum.TryParse(body.DeliveryType, ignoreCase: true, out DeliveryType deliveryType))
        {
            return BadRequest($"Unknown delivery type '{body.DeliveryType}', use Pickup or Delivery");
        }

        var request = new CreateOrderRequest
        {
            CustomerId = body.CustomerId,
            DeliveryType = deliveryType,
            DeliveryAddress = body.DeliveryAddress ?? "",
            PickupTime = body.PickupTime ?? ""
        };
        request.Items.AddRange((body.Items ?? []).Select(i => new CreateOrderItem
        {
            ProductId = i.ProductId,
            Quantity = i.Quantity
        }));

        try
        {
            Order created = await javaServer.CreateOrderAsync(request);
            return Created($"api/orders/{created.Id}", ToJson(created));
        }
        catch (RpcException e)
        {
            return FromGrpcError(e);
        }
    }

    // PUT api/orders/3/status
    // body: { "status": "Declined", "employeeId": 1, "declineReason": "Out of stock" }
    [HttpPut("{id:int}/status")]
    public async Task<IActionResult> UpdateStatus(int id, [FromBody] UpdateStatusBody body)
    {
        if (!Enum.TryParse(body.Status, ignoreCase: true, out OrderStatus status))
        {
            return BadRequest($"Unknown status '{body.Status}'");
        }

        try
        {
            Order updated = await javaServer.UpdateOrderStatusAsync(new UpdateOrderStatusRequest
            {
                Id = id,
                Status = status,
                EmployeeId = body.EmployeeId ?? 0,
                DeclineReason = body.DeclineReason ?? ""
            });
            return Ok(ToJson(updated));
        }
        catch (RpcException e)
        {
            return FromGrpcError(e);
        }
    }

    // What the Blazor app receives as JSON. Empty strings / 0 from protobuf become null.
    private static object ToJson(Order o) => new
    {
        o.Id,
        o.CustomerId,
        o.CustomerName,
        HandledBy = o.HandledBy == 0 ? (int?)null : o.HandledBy,
        o.OrderDate,
        Status = o.Status.ToString(),
        DeliveryType = o.DeliveryType.ToString(),
        DeliveryAddress = NullIfEmpty(o.DeliveryAddress),
        PickupTime = NullIfEmpty(o.PickupTime),
        DeclineReason = NullIfEmpty(o.DeclineReason),
        Items = o.Items.Select(i => new { i.ProductId, i.ProductName, i.Quantity, i.UnitPrice }),
        o.Total
    };

    private static string? NullIfEmpty(string s) => s == "" ? null : s;

    // Turns errors from the Java server into normal HTTP errors
    private IActionResult FromGrpcError(RpcException e) => e.StatusCode switch
    {
        GrpcStatus.InvalidArgument => BadRequest(e.Status.Detail),
        GrpcStatus.NotFound => NotFound(e.Status.Detail),
        GrpcStatus.FailedPrecondition => Conflict(e.Status.Detail),
        GrpcStatus.Unavailable => StatusCode(503, "Java server is not reachable"),
        _ => StatusCode(500, e.Status.Detail)
    };
}

public record CreateOrderItemBody(int ProductId, int Quantity);

public record CreateOrderBody(int CustomerId, string? DeliveryType, string? DeliveryAddress,
    string? PickupTime, List<CreateOrderItemBody>? Items);

public record UpdateStatusBody(string Status, int? EmployeeId, string? DeclineReason);
