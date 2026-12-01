using Grpc.Core;
using Microsoft.AspNetCore.Mvc;
using VIAHardware.Grpc;
using GrpcStatus = Grpc.Core.StatusCode;

namespace VIAHardware.WebApi.Controllers;

[ApiController]
[Route("api/[controller]")]
public class CategoriesController : ControllerBase
{
    private readonly ProductService.ProductServiceClient javaServer;

    public CategoriesController(ProductService.ProductServiceClient javaServer)
    {
        this.javaServer = javaServer;
    }

    // GET api/categories   returns [ { "id": 1, "name": "Laptops" }, ... ]
    [HttpGet]
    public async Task<IActionResult> GetAll()
    {
        try
        {
            CategoryList list = await javaServer.GetCategoriesAsync(new GetCategoriesRequest());
            return Ok(list.Categories.Select(c => new { c.Id, c.Name }));
        }
        catch (RpcException e)
        {
            return e.StatusCode switch
            {
                GrpcStatus.Unavailable => StatusCode(503, "Java server is not reachable"),
                _ => StatusCode(500, e.Status.Detail)
            };
        }
    }
}
