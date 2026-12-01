using Microsoft.AspNetCore.Mvc;
using VIAHardware.WebApi.DTOs;
using VIAHardware.Grpc;
using Grpc.Core;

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
            return StatusCode(500, e.Status.Detail);
        }
    }
}
