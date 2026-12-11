
using Grpc.Core;
using Microsoft.AspNetCore.Mvc;
using Moq;
using VIAHardware.Grpc;
using VIAHardware.WebApi.Controllers;
using Xunit;

namespace VIAHardware.WebApi.Tests.Controllers;

public class ProductsControllerTests
{
    private readonly Mock<ProductService.ProductServiceClient> javaServer;
    private readonly ProductsController controller;

    public ProductsControllerTests()
    {
        javaServer = new Mock<ProductService.ProductServiceClient>();
        controller = new ProductsController(javaServer.Object);
    }

    [Fact]
    public async Task GetAll_ReturnsProducts_WhenCategoryIdIsNull()
    {
        var products = new ProductList();

        javaServer
            .Setup(x => x.GetProductsAsync(
                It.Is<GetProductsRequest>(r => r.CategoryId == 0),
                null, null, default))
            .Returns(new AsyncUnaryCall<ProductList>(
                Task.FromResult(products),
                Task.FromResult(new Metadata()),
                () => Status.DefaultSuccess,
                () => new Metadata(),
                () => { }));

        var result = await controller.GetAll(null);

        Assert.IsType<OkObjectResult>(result);
    }

    [Fact]
    public async Task GetAll_UsesRequestedCategoryId()
    {
        var products = new ProductList();

        javaServer
            .Setup(x => x.GetProductsAsync(
                It.Is<GetProductsRequest>(r => r.CategoryId == 3),
                null, null, default))
            .Returns(new AsyncUnaryCall<ProductList>(
                Task.FromResult(products),
                Task.FromResult(new Metadata()),
                () => Status.DefaultSuccess,
                () => new Metadata(),
                () => { }));

        var result = await controller.GetAll(3);

        Assert.IsType<OkObjectResult>(result);
    }

    [Fact]
    public async Task GetById_ReturnsProduct_WhenProductExists()
    {
        var product = new Product
        {
            Id = 5,
            Name = "Laptop",
            Brand = "Lenovo"
        };

        javaServer
            .Setup(x => x.GetProductAsync(
                It.Is<GetProductRequest>(r => r.Id == 5),
                null, null, default))
            .Returns(new AsyncUnaryCall<Product>(
                Task.FromResult(product),
                Task.FromResult(new Metadata()),
                () => Status.DefaultSuccess,
                () => new Metadata(),
                () => { }));

        var result = await controller.GetById(5);

        Assert.IsType<OkObjectResult>(result);
    }

    [Fact]
    public async Task GetById_ReturnsNotFound_WhenProductDoesNotExist()
    {
        javaServer
            .Setup(x => x.GetProductAsync(
                It.IsAny<GetProductRequest>(),
                null, null, default))
            .Throws(new RpcException(
                new Status(StatusCode.NotFound, "Product not found")));

        var result = await controller.GetById(99);

        var notFound = Assert.IsType<NotFoundObjectResult>(result);
        Assert.Equal("Product not found", notFound.Value);
    }

    [Fact]
    public async Task GetById_Returns503_WhenJavaServerIsUnavailable()
    {
        javaServer
            .Setup(x => x.GetProductAsync(
                It.IsAny<GetProductRequest>(),
                null, null, default))
            .Throws(new RpcException(
                new Status(StatusCode.Unavailable, "Unavailable")));

        var result = await controller.GetById(5);

        var status = Assert.IsType<ObjectResult>(result);
        Assert.Equal(503, status.StatusCode);
    }
}
