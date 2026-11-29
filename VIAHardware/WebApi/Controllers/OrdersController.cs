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

    // POST api/orders   body: { "customerName": "Miro", "productName": "Laptop", "quantity": 2 }
    [HttpPost]
    public async Task<IActionResult> Create([FromBody] CreateOrderBody body)
    {
        try
        {
            Order created = await javaServer.CreateOrderAsync(new CreateOrderRequest
            {
                CustomerName = body.CustomerName ?? "",
                ProductName = body.ProductName ?? "",
                Quantity = body.Quantity
            });
            return Created($"api/orders/{created.Id}", ToJson(created));
        }
        catch (RpcException e)
        {
            return FromGrpcError(e);
        }
    }

    // PUT api/orders/3/status   body: { "status": "Accepted" }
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
                Status = status
            });
            return Ok(ToJson(updated));
        }
        catch (RpcException e)
        {
            return FromGrpcError(e);
        }
    }

    // What the Blazor app receives as JSON
    private static object ToJson(Order o) => new
    {
        o.Id,
        o.CustomerName,
        o.ProductName,
        o.Quantity,
        Status = o.Status.ToString(),
        o.CreatedAt
    };

    // Turns errors from the Java server into normal HTTP errors
    private IActionResult FromGrpcError(RpcException e) => e.StatusCode switch
    {
        GrpcStatus.InvalidArgument => BadRequest(e.Status.Detail),
        GrpcStatus.NotFound => NotFound(e.Status.Detail),
        GrpcStatus.Unavailable => StatusCode(503, "Java server is not reachable"),
        _ => StatusCode(500, e.Status.Detail)
    };
}

public record CreateOrderBody(string? CustomerName, string? ProductName, int Quantity);

public record UpdateStatusBody(string Status);
