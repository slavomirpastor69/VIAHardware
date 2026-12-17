using Microsoft.AspNetCore.Mvc;
using VIAHardware.WebApi.DTOs;
using VIAHardware.Grpc;
using Grpc.Core;
using GrpcStatus = Grpc.Core.StatusCode;

namespace VIAHardware.WebApi.Controllers;

[ApiController]
[Route("api/[controller]")]
public class CustomersController : ControllerBase
{
    private readonly OrderService.OrderServiceClient javaServer;

    public CustomersController(OrderService.OrderServiceClient javaServer)
    {
        this.javaServer = javaServer;
    }

    [HttpPost]
    public async Task<IActionResult> Register([FromBody] RegisterCustomerRequest request)
    {
        var grpcRequest = new CreateCustomerRequest
        {
            FirstName = request.FirstName,
            LastName = request.LastName,
            Username = request.Username,
            Password = request.Password,

            Address = new Address
            {
                Street = request.Street,
                City = request.City,
                PostalCode = request.PostalCode
            },

            DateOfBirth = request.DateOfBirth,
            Gender = request.Gender
        };

        try
        {
            Customer customer = await javaServer.CreateCustomerAsync(grpcRequest);

            return Ok(customer);
        }
        catch (RpcException e)
        {
            return FromGrpcError(e); // e.g. 409 when the username is taken
        }
    }

    // GET api/customers/1   -> the profile page
    [HttpGet("{id:int}")]
    public async Task<IActionResult> Get(int id)
    {
        try
        {
            Customer customer = await javaServer.GetCustomerAsync(new GetCustomerRequest { Id = id });
            return Ok(ToJson(customer));
        }
        catch (RpcException e)
        {
            return FromGrpcError(e);
        }
    }

    // PUT api/customers/1   body: everything from register except the username.
    // An empty password keeps the current one.
    [HttpPut("{id:int}")]
    public async Task<IActionResult> Update(int id, [FromBody] UpdateCustomerBody body)
    {
        var grpcRequest = new UpdateCustomerRequest
        {
            Id = id,
            FirstName = body.FirstName ?? "",
            LastName = body.LastName ?? "",
            Password = body.Password ?? "",
            Address = new Address
            {
                Street = body.Street ?? "",
                City = body.City ?? "",
                PostalCode = body.PostalCode ?? ""
            },
            DateOfBirth = body.DateOfBirth ?? "",
            Gender = body.Gender ?? ""
        };

        try
        {
            Customer updated = await javaServer.UpdateCustomerAsync(grpcRequest);
            return Ok(ToJson(updated));
        }
        catch (RpcException e)
        {
            return FromGrpcError(e);
        }
    }

    // DELETE api/customers/1   -> 204, or 409 if the customer has orders
    [HttpDelete("{id:int}")]
    public async Task<IActionResult> Delete(int id)
    {
        try
        {
            await javaServer.DeleteCustomerAsync(new DeleteCustomerRequest { Id = id });
            return NoContent();
        }
        catch (RpcException e)
        {
            return FromGrpcError(e);
        }
    }

    // What the Blazor app receives. The password is never sent.
    private static object ToJson(Customer c) => new
    {
        c.Id,
        c.FirstName,
        c.LastName,
        c.Username,
        Street = c.Address?.Street ?? "",
        City = c.Address?.City ?? "",
        PostalCode = c.Address?.PostalCode ?? "",
        c.DateOfBirth,
        c.Gender
    };

    // Same mapping as OrdersController
    private IActionResult FromGrpcError(RpcException e) => e.StatusCode switch
    {
        GrpcStatus.InvalidArgument => BadRequest(e.Status.Detail),
        GrpcStatus.NotFound => NotFound(e.Status.Detail),
        GrpcStatus.FailedPrecondition => Conflict(e.Status.Detail),
        GrpcStatus.Unavailable => StatusCode(503, "Java server is not reachable"),
        _ => StatusCode(500, e.Status.Detail)
    };
}

public record UpdateCustomerBody(
    string? FirstName,
    string? LastName,
    string? Password,
    string? Street,
    string? City,
    string? PostalCode,
    string? DateOfBirth,
    string? Gender);
