using System.Net.Http.Json;
using VIAHardware.Blazor.Models;

namespace VIAHardware.Blazor.Services;

// Loads the product categories from the Web API (which reads the category table)
// once per browser tab, so the menu and the category page share the same list.
public class CategoryStore
{
    private readonly HttpClient http;
    private List<CategoryView>? categories;

    public CategoryStore(HttpClient http)
    {
        this.http = http;
    }

    // Set when the categories could not be loaded
    public string? Error { get; private set; }

    public async Task<IReadOnlyList<CategoryView>> GetAllAsync()
    {
        if (categories != null)
        {
            return categories;
        }

        try
        {
            categories = await http.GetFromJsonAsync<List<CategoryView>>("api/categories") ?? new();
            Error = null;
            return categories;
        }
        catch (HttpRequestException e)
        {
            // Not cached, so the next call tries again
            Error = "Could not load categories: " + e.Message;
            return Array.Empty<CategoryView>();
        }
    }
}
