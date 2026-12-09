using System.Net;
using System.Net.Http.Json;
using VIAHardware.Blazor.Models;

namespace VIAHardware.Blazor.Services;

// Loads products from the Web API (which reads the product table through the Java server).
// Not cached: stock changes when orders are placed.
public class ProductStore
{
    private readonly HttpClient http;

    public ProductStore(HttpClient http)
    {
        this.http = http;
    }

    // Every product, for the home page
    public async Task<List<ProductView>> GetAllAsync()
    {
        return await http.GetFromJsonAsync<List<ProductView>>("api/products") ?? new();
    }

    // All products in one category
    public async Task<List<ProductView>> GetByCategoryAsync(int categoryId)
    {
        return await http.GetFromJsonAsync<List<ProductView>>($"api/products?categoryId={categoryId}") ?? new();
    }

    // One product, or null when there is no product with that id
    public async Task<ProductView?> GetByIdAsync(int id)
    {
        HttpResponseMessage response = await http.GetAsync($"api/products/{id}");
        if (response.StatusCode == HttpStatusCode.NotFound)
        {
            return null;
        }
        response.EnsureSuccessStatusCode();
        return await response.Content.ReadFromJsonAsync<ProductView>();
    }
}
