
using Grpc.Core;
using Microsoft.AspNetCore.Mvc;
using Moq;
using VIAHardware.Grpc;
using VIAHardware.WebApi.Controllers;
using Xunit;

namespace VIAHardware.WebApi.Tests.Controllers;

public class CategoriesControllerTests
{
    private readonly Mock<ProductService.ProductServiceClient> javaServer;
    private readonly CategoriesController controller;

    public CategoriesControllerTests()
    {
        javaServer = new Mock<ProductService.ProductServiceClient>();
        controller = new CategoriesController(javaServer.Object);
    }

    [Fact]
    public async Task GetAll_ReturnsCategories_WhenSuccessful()
    {
        var categories = new CategoryList
        {
            Categories =
            {
                new Category { Id = 1, Name = "Laptops" },
                new Category { Id = 2, Name = "Phones" }
            }
        };

        javaServer
            .Setup(x => x.GetCategoriesAsync(
                It.IsAny<GetCategoriesRequest>(),
                null, null, default))
            .Returns(new AsyncUnaryCall<CategoryList>(
                Task.FromResult(categories),
                Task.FromResult(new Metadata()),
                () => Status.DefaultSuccess,
                () => new Metadata(),
                () => { }));

        var result = await controller.GetAll();

        Assert.IsType<OkObjectResult>(result);

        javaServer.Verify(x => x.GetCategoriesAsync(
            It.IsAny<GetCategoriesRequest>(),
            null, null, default), Times.Once);
    }

    [Fact]
    public async Task GetAll_Returns503_WhenJavaServerIsUnavailable()
    {
        javaServer
            .Setup(x => x.GetCategoriesAsync(
                It.IsAny<GetCategoriesRequest>(),
                null, null, default))
            .Throws(new RpcException(
                new Status(StatusCode.Unavailable, "Unavailable")));

        var result = await controller.GetAll();

        var status = Assert.IsType<ObjectResult>(result);

        Assert.Equal(503, status.StatusCode);
        Assert.Equal("Java server is not reachable", status.Value);
    }

    [Fact]
    public async Task GetAll_Returns500_WhenOtherGrpcErrorOccurs()
    {
        javaServer
            .Setup(x => x.GetCategoriesAsync(
                It.IsAny<GetCategoriesRequest>(),
                null, null, default))
            .Throws(new RpcException(
                new Status(StatusCode.Internal, "Internal server error")));

        var result = await controller.GetAll();

        var status = Assert.IsType<ObjectResult>(result);

        Assert.Equal(500, status.StatusCode);
        Assert.Equal("Internal server error", status.Value);
    }
}
