using Grpc.Core;
using Microsoft.AspNetCore.Mvc;
using Moq;
using VIAHardware.Grpc;
using VIAHardware.WebApi.Controllers;
using Xunit;

namespace VIAHardware.WebApi.Tests.Controllers;

public class OrdersControllerTests
{
    private readonly Mock<OrderService.OrderServiceClient> javaServer = new();

    private OrdersController CreateController() => new(javaServer.Object);

    private static AsyncUnaryCall<T> CreateResponse<T>(T response)
    {
        return new AsyncUnaryCall<T>(
            Task.FromResult(response),
            Task.FromResult(new Metadata()),
            () => Status.DefaultSuccess,
            () => new Metadata(),
            () => { });
    }

    [Fact]
    public async Task Update_SendsIdPickupTimeAndItems()
    {
        javaServer
            .Setup(s => s.UpdateOrderAsync(It.IsAny<UpdateOrderRequest>(), null, null, default))
            .Returns(CreateResponse(new Order { Id = 5, CustomerId = 1 }));

        var body = new UpdateOrderBody(1, "2099-12-01T14:30", [new CreateOrderItemBody(10, 3)]);
        var result = await CreateController().Update(5, body);

        Assert.IsType<OkObjectResult>(result);
        javaServer.Verify(s => s.UpdateOrderAsync(
            It.Is<UpdateOrderRequest>(r =>
                r.Id == 5 &&
                r.CustomerId == 1 &&
                r.PickupTime == "2099-12-01T14:30" &&
                r.Items.Single().ProductId == 10 &&
                r.Items.Single().Quantity == 3),
            null, null, default), Times.Once);
    }

    [Theory]
    [InlineData(StatusCode.InvalidArgument, 400)]
    [InlineData(StatusCode.NotFound, 404)]
    [InlineData(StatusCode.FailedPrecondition, 409)]
    [InlineData(StatusCode.Unavailable, 503)]
    public async Task Update_TurnsGrpcErrorsIntoHttpErrors(StatusCode grpc, int http)
    {
        javaServer
            .Setup(s => s.UpdateOrderAsync(It.IsAny<UpdateOrderRequest>(), null, null, default))
            .Throws(new RpcException(new Status(grpc, "error")));

        var result = await CreateController().Update(5, new UpdateOrderBody(1, null, null));

        Assert.Equal(http, Assert.IsAssignableFrom<ObjectResult>(result).StatusCode);
    }

    [Fact]
    public async Task UpdateStatus_SendsCustomerId_WhenCustomerCancels()
    {
        javaServer
            .Setup(s => s.UpdateOrderStatusAsync(It.IsAny<UpdateOrderStatusRequest>(), null, null, default))
            .Returns(CreateResponse(new Order { Id = 5, Status = OrderStatus.Cancelled }));

        var result = await CreateController().UpdateStatus(5, new UpdateStatusBody("Cancelled", null, null, 1));

        Assert.IsType<OkObjectResult>(result);
        javaServer.Verify(s => s.UpdateOrderStatusAsync(
            It.Is<UpdateOrderStatusRequest>(r =>
                r.Id == 5 && r.Status == OrderStatus.Cancelled && r.CustomerId == 1),
            null, null, default), Times.Once);
    }
}
