using VIAHardware.Blazor.Components;
using VIAHardware.Blazor.Services;

var builder = WebApplication.CreateBuilder(args);

// Add services to the container.
builder.Services.AddRazorComponents()
    .AddInteractiveServerComponents();

// Who is logged in. Scoped = one per user while the browser tab is open.
builder.Services.AddScoped<AuthState>();

// Product categories for the menu, loaded once per browser tab
builder.Services.AddScoped<CategoryStore>();

// Products for the category and product pages
builder.Services.AddScoped<ProductStore>();

// The shopping cart, one per browser tab like AuthState
builder.Services.AddScoped<CartState>();

// HttpClient that points at the C# Web API
builder.Services.AddScoped(sp => new HttpClient
{
    BaseAddress = new Uri(builder.Configuration["WebApi:Address"]!)
});

var app = builder.Build();

// Configure the HTTP request pipeline.
if (!app.Environment.IsDevelopment())
{
    app.UseExceptionHandler("/Error", createScopeForErrors: true);
    // The default HSTS value is 30 days. You may want to change this for production scenarios, see https://aka.ms/aspnetcore-hsts.
    app.UseHsts();
}

app.UseHttpsRedirection();

app.UseStaticFiles();
app.UseAntiforgery();

app.MapRazorComponents<App>()
    .AddInteractiveServerRenderMode();

app.Run();
