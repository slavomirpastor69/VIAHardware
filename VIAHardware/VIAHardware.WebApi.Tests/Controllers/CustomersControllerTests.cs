
using Grpc.Core;
using Microsoft.AspNetCore.Mvc;
using Moq;
using VIAHardware.Grpc;
using VIAHardware.WebApi.Controllers;
using VIAHardware.WebApi.DTOs;
using Xunit;

namespace VIAHardware.WebApi.Tests.Controllers;

public class CustomersControllerTests
{
    private readonly Mock<OrderService.OrderServiceClient> javaServer = new();

    private CustomersController CreateController()
    {
        return new CustomersController(javaServer.Object);
    }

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
    public async Task Register_ReturnsCustomer_WhenSuccessful()
    {
        var request = new RegisterCustomerRequest(
            "John", "Smith", "john123", "password",
            "Main Street", "Horsens", "8700",
            "2000-01-01", "Male");

        javaServer
            .Setup(s => s.CreateCustomerAsync(
                It.IsAny<CreateCustomerRequest>(),
                null, null, default))
            .Returns(CreateResponse(new Customer
            {
                Id = 1,
                FirstName = "John",
                LastName = "Smith",
                Username = "john123"
            }));

        var result = await CreateController().Register(request);

        var ok = Assert.IsType<OkObjectResult>(result);
        Assert.IsType<Customer>(ok.Value);

        javaServer.Verify(s => s.CreateCustomerAsync(
            It.Is<CreateCustomerRequest>(r =>
                r.FirstName == "John" &&
                r.LastName == "Smith" &&
                r.Username == "john123" &&
                r.Password == "password" &&
                r.Address.Street == "Main Street" &&
                r.Address.City == "Horsens" &&
                r.Address.PostalCode == "8700" &&
                r.DateOfBirth == "2000-01-01" &&
                r.Gender == "Male"),
            null, null, default), Times.Once);
    }

    [Fact]
    public async Task Register_ReturnsConflict_WhenUsernameIsTaken()
    {
        javaServer
            .Setup(s => s.CreateCustomerAsync(
                It.IsAny<CreateCustomerRequest>(),
                null, null, default))
            .Throws(new RpcException(
                new Status(StatusCode.FailedPrecondition, "Username already exists")));

        var result = await CreateController().Register(new RegisterCustomerRequest(
            "John", "Smith", "john123", "password",
            "Main Street", "Horsens", "8700",
            "2000-01-01", "Male"));

        var conflict = Assert.IsType<ConflictObjectResult>(result);
        Assert.Equal("Username already exists", conflict.Value);
    }

    [Fact]
    public async Task Get_ReturnsCustomerProfile_WhenSuccessful()
    {
        javaServer
            .Setup(s => s.GetCustomerAsync(
                It.IsAny<GetCustomerRequest>(),
                null, null, default))
            .Returns(CreateResponse(new Customer
            {
                Id = 1,
                FirstName = "John",
                LastName = "Smith",
                Username = "john123",
                Address = new Address
                {
                    Street = "Main Street",
                    City = "Horsens",
                    PostalCode = "8700"
                }
            }));

        var result = await CreateController().Get(1);

        var ok = Assert.IsType<OkObjectResult>(result);
        Assert.NotNull(ok.Value);

        var profile = ok.Value;
        Assert.Equal(1, profile.GetType().GetProperty("Id")!.GetValue(profile));
        Assert.Null(profile.GetType().GetProperty("Password"));
    }

    [Fact]
    public async Task Update_UsesCustomerIdAndReturnsUpdatedCustomer()
    {
        javaServer
            .Setup(s => s.UpdateCustomerAsync(
                It.IsAny<UpdateCustomerRequest>(),
                null, null, default))
            .Returns(CreateResponse(new Customer
            {
                Id = 1,
                FirstName = "Updated",
                LastName = "Smith",
                Username = "john123"
            }));

        var body = new UpdateCustomerBody(
            "Updated", "Smith", "", "New Street",
            "Horsens", "8700", "2000-01-01", "Male");

        var result = await CreateController().Update(1, body);

        Assert.IsType<OkObjectResult>(result);

        javaServer.Verify(s => s.UpdateCustomerAsync(
            It.Is<UpdateCustomerRequest>(r =>
                r.Id == 1 &&
                r.FirstName == "Updated" &&
                r.LastName == "Smith" &&
                r.Password == "" &&
                r.Address.Street == "New Street"),
            null, null, default), Times.Once);
    }

    [Fact]
    public async Task Delete_ReturnsNoContent_WhenSuccessful()
    {
        javaServer
            .Setup(s => s.DeleteCustomerAsync(
                It.IsAny<DeleteCustomerRequest>(),
                null, null, default))
            .Returns(CreateResponse(new DeleteCustomerReply()));

        var result = await CreateController().Delete(1);

        Assert.IsType<NoContentResult>(result);

        javaServer.Verify(s => s.DeleteCustomerAsync(
            It.Is<DeleteCustomerRequest>(r => r.Id == 1),
            null, null, default), Times.Once);
    }

    [Fact]
    public async Task Delete_ReturnsConflict_WhenCustomerHasOrders()
    {
        var exception = new RpcException(
            new Status(StatusCode.FailedPrecondition, "Customer has orders"));

        javaServer
            .Setup(s => s.DeleteCustomerAsync(
                It.IsAny<DeleteCustomerRequest>(),
                null, null, default))
            .Throws(exception);

        var result = await CreateController().Delete(1);

        var conflict = Assert.IsType<ConflictObjectResult>(result);
        Assert.Equal("Customer has orders", conflict.Value);
    }
}
