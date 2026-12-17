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

    // GET api/orders             every order, newest first
    // GET api/orders?today=true  only the orders to be picked up today
    // GET api/orders?customerId=3    order history of one customer, newest first
    [HttpGet]
    public async Task<IActionResult> GetAll([FromQuery] bool today = false, [FromQuery] int customerId = 0)
    {
        try
        {
            OrderList reply = await javaServer.GetOrdersAsync(new GetOrdersRequest
            {
                TodayOnly = today, 
                CustomerId = customerId
            });
            return Ok(reply.Orders.Select(ToJson));
        }
        catch (RpcException e)
        {
            return FromGrpcError(e);
        }
    }

    // POST api/orders
    // body: { "customerId": 1, "pickupTime": "2026-12-01T14:30",
    //         "items": [ { "productId": 1, "quantity": 2 } ] }   (click and collect only)
    [HttpPost]
    public async Task<IActionResult> Create([FromBody] CreateOrderBody body)
    {
        var request = new CreateOrderRequest
        {
            CustomerId = body.CustomerId,
            PickupTime = body.PickupTime ?? ""
        };
        request.Items.AddRange(ToGrpc(body.Items));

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

    // PUT api/orders/3       the customer edits their own order, only while it is Pending
    // body: { "customerId": 1, "pickupTime": "2026-12-01T16:00",
    //         "items": [ { "productId": 1, "quantity": 3 } ] }
    // The items replace the old ones, so a product that is left out is removed from the order.
    [HttpPut("{id:int}")]
    public async Task<IActionResult> Update(int id, [FromBody] UpdateOrderBody body)
    {
        var request = new UpdateOrderRequest
        {
            Id = id,
            CustomerId = body.CustomerId,
            PickupTime = body.PickupTime ?? ""
        };
        request.Items.AddRange(ToGrpc(body.Items));

        try
        {
            Order updated = await javaServer.UpdateOrderAsync(request);
            return Ok(ToJson(updated));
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
                DeclineReason = body.DeclineReason ?? "",
                CustomerId = body.CustomerId ?? 0
            });
            return Ok(ToJson(updated));
        }
        catch (RpcException e)
        {
            return FromGrpcError(e);
        }
    }

    private static IEnumerable<CreateOrderItem> ToGrpc(List<CreateOrderItemBody>? items) =>
        (items ?? []).Select(i => new CreateOrderItem { ProductId = i.ProductId, Quantity = i.Quantity });

    // What the Blazor app receives as JSON. Empty strings / 0 from protobuf become null.
    private static object ToJson(Order o) => new
    {
        o.Id,
        o.CustomerId,
        o.CustomerName,
        HandledBy = o.HandledBy == 0 ? (int?)null : o.HandledBy,
        o.OrderDate,
        Status = o.Status.ToString(),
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

public record CreateOrderBody(int CustomerId, string? PickupTime, List<CreateOrderItemBody>? Items);

public record UpdateOrderBody(int CustomerId, string? PickupTime, List<CreateOrderItemBody>? Items);

public record UpdateStatusBody(string Status, int? EmployeeId, string? DeclineReason, int? CustomerId);
