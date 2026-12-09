using Grpc.Core;
using Microsoft.AspNetCore.Mvc;
using VIAHardware.Grpc;
using GrpcStatus = Grpc.Core.StatusCode;

namespace VIAHardware.WebApi.Controllers;

// Read-only product endpoints. The Java server reads the product table.
[ApiController]
[Route("api/[controller]")]
public class ProductsController : ControllerBase
{
    private readonly ProductService.ProductServiceClient javaServer;

    public ProductsController(ProductService.ProductServiceClient javaServer)
    {
        this.javaServer = javaServer;
    }

    // GET api/products               all products
    // GET api/products?categoryId=3  only products in category 3
    [HttpGet]
    public async Task<IActionResult> GetAll([FromQuery] int? categoryId)
    {
        try
        {
            ProductList reply = await javaServer.GetProductsAsync(new GetProductsRequest
            {
                CategoryId = categoryId ?? 0
            });
            return Ok(reply.Products.Select(ToJson));
        }
        catch (RpcException e)
        {
            return FromGrpcError(e);
        }
    }

    // GET api/products/5
    [HttpGet("{id:int}")]
    public async Task<IActionResult> GetById(int id)
    {
        try
        {
            Product product = await javaServer.GetProductAsync(new GetProductRequest { Id = id });
            return Ok(ToJson(product));
        }
        catch (RpcException e)
        {
            return FromGrpcError(e);
        }
    }

    // What the Blazor app receives as JSON. Empty strings from protobuf become null.
    private static object ToJson(Product p) => new
    {
        p.Id,
        p.CategoryId,
        p.Name,
        p.Brand,
        Description = p.Description == "" ? null : p.Description,
        ImageUrl = p.ImageUrl == "" ? null : p.ImageUrl,
        ImageSource = p.ImageSource == "" ? null : p.ImageSource,
        p.Price,
        p.Stock,
        p.Reserved,
        // Only GET api/products/{id} fills this; the list endpoint returns []
        Specifications = p.Specifications.Select(s => new { s.Name, s.Value })
    };

    private IActionResult FromGrpcError(RpcException e) => e.StatusCode switch
    {
        GrpcStatus.NotFound => NotFound(e.Status.Detail),
        GrpcStatus.Unavailable => StatusCode(503, "Java server is not reachable"),
        _ => StatusCode(500, e.Status.Detail)
    };
}
