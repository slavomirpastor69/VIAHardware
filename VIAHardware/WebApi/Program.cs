using VIAHardware.Grpc;

var builder = WebApplication.CreateBuilder(args);

builder.Services.AddControllers();

// gRPC client for the Java server. Controllers get it through the constructor.
builder.Services.AddGrpcClient<OrderService.OrderServiceClient>(options =>
{
    options.Address = new Uri(builder.Configuration["JavaServer:Address"]!);
});

builder.Services.AddGrpcClient<AuthService.AuthServiceClient>(options =>
{
    options.Address = new Uri(builder.Configuration["JavaServer:Address"]!);
});

builder.Services.AddGrpcClient<ProductService.ProductServiceClient>(options =>
{
    options.Address = new Uri(builder.Configuration["JavaServer:Address"]!);
});

// Only needed if the Blazor app runs as WebAssembly (calls come from the browser).
builder.Services.AddCors(options =>
    options.AddDefaultPolicy(policy => policy.AllowAnyOrigin().AllowAnyHeader().AllowAnyMethod()));

var app = builder.Build();

app.UseCors();
app.MapControllers();

app.Run();
