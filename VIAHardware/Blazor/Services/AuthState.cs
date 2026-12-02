using VIAHardware.Blazor.Models;

namespace VIAHardware.Blazor.Services;

// Remembers who is logged in, for as long as the browser tab is open.
// One instance per user (registered as scoped in Program.cs).
// Reloading the page or closing the tab logs you out.
public class AuthState
{
    public LoggedInUser? User { get; private set; }

    public bool IsLoggedIn => User != null;
    public bool IsCustomer => User?.Role == "Customer";
    public bool IsEmployee => User?.Role == "Employee";

    // Lets the layout update the tabs when someone logs in or out
    public event Action? Changed;

    public void LogIn(LoggedInUser user)
    {
        User = user;
        Changed?.Invoke();
    }

    public void LogOut()
    {
        User = null;
        Changed?.Invoke();
    }
}
