namespace VIAHardware.Blazor.Models;

// Shape of the JSON the Web API returns from GET api/products and GET api/products/{id}
public record ProductView(
    int Id,
    int CategoryId,
    string Name,
    string Brand,
    string? Description,
    string? ImageUrl,
    string? ImageSource,
    double Price,
    int Stock,
    int Reserved,
    List<SpecificationView>? Specifications)
{
    // Reserved items belong to open orders, so only the rest can still be bought
    public int Available => Math.Max(0, Stock - Reserved);

    // Short name of the site the picture comes from, e.g. "sonos.com" (null when not known)
    public string? ImageSourceSite =>
        Uri.TryCreate(ImageSource, UriKind.Absolute, out Uri? uri) ? uri.Host.Replace("www.", "") : null;
}

// One line of the detailed specification, e.g. "Screen size" = "27 inch"
public record SpecificationView(string Name, string Value);
