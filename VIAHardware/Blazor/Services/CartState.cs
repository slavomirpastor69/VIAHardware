using VIAHardware.Blazor.Models;

namespace VIAHardware.Blazor.Services;

// The shopping cart, for as long as the browser tab is open (like AuthState).
// One instance per user (registered as scoped in Program.cs).
public class CartState
{
    private readonly List<CartItem> items = new();

    public IReadOnlyList<CartItem> Items => items;

    // Number shown on the cart icon in the navbar
    public int Count => items.Sum(i => i.Quantity);

    public double Subtotal => items.Sum(i => i.LineTotal);

    // A guest clicked "Add to cart": remembered here, added after they log in
    public ProductView? PendingProduct { get; set; }

    // Lets the navbar update the badge when the cart changes
    public event Action? Changed;

    // Adds one more of the product. False when there is no more in stock.
    public bool Add(ProductView product)
    {
        CartItem? item = items.FirstOrDefault(i => i.Product.Id == product.Id);
        int inCart = item?.Quantity ?? 0;

        if (inCart >= product.Available)
        {
            return false;
        }

        if (item == null)
        {
            items.Add(new CartItem(product, 1));
        }
        else
        {
            item.Quantity++;
        }

        Changed?.Invoke();
        return true;
    }

    public void SetQuantity(int productId, int quantity)
    {
        CartItem? item = items.FirstOrDefault(i => i.Product.Id == productId);
        if (item == null)
        {
            return;
        }

        if (quantity <= 0)
        {
            items.Remove(item);
        }
        else
        {
            item.Quantity = Math.Min(quantity, Math.Max(1, item.Product.Available));
        }

        Changed?.Invoke();
    }

    public void Remove(int productId) => SetQuantity(productId, 0);

    public void Clear()
    {
        items.Clear();
        PendingProduct = null;
        Changed?.Invoke();
    }
}

// One line in the cart: a product and how many of it
public class CartItem
{
    public CartItem(ProductView product, int quantity)
    {
        Product = product;
        Quantity = quantity;
    }

    public ProductView Product { get; }
    public int Quantity { get; set; }
    public double LineTotal => Product.Price * Quantity;
}
