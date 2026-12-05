using Grpc.Core;
using Microsoft.AspNetCore.Mvc;
using VIAHardware.Grpc;
using GrpcStatus = Grpc.Core.StatusCode;

namespace VIAHardware.WebApi.Controllers;

[ApiController]
[Route("api/[controller]")]
public class AuthController : ControllerBase
{
    private readonly AuthService.AuthServiceClient javaServer;

    public AuthController(AuthService.AuthServiceClient javaServer)
    {
        this.javaServer = javaServer;
    }

    // POST api/auth/login   body: { "username": "AnnaNo", "password": "password123" }
    // Returns the user and their role ("Customer" or "Employee"), or 401 if the login is wrong
    [HttpPost("login")]
    public async Task<IActionResult> Login([FromBody] LoginBody body)
    {
        try
        {
            LoginReply user = await javaServer.LoginAsync(new LoginRequest
            {
                Username = body.Username ?? "",
                Password = body.Password ?? ""
            });

            return Ok(new
            {
                user.UserId,
                user.Username,
                user.FirstName,
                user.LastName,
                Role = user.Role.ToString()
            });
        }
        catch (RpcException e)
        {
            return e.StatusCode switch
            {
                GrpcStatus.Unauthenticated => Unauthorized(e.Status.Detail),
                GrpcStatus.InvalidArgument => BadRequest(e.Status.Detail),
                GrpcStatus.Unavailable => StatusCode(503, "Java server is not reachable"),
                _ => StatusCode(500, e.Status.Detail)
            };
        }
    }
}

public record LoginBody(string? Username, string? Password);
