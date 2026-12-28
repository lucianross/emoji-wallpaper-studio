using System.Text.Json;
using Microsoft.Web.WebView2.Core;
using Microsoft.Web.WebView2.WinForms;

namespace EmojiWallpaperWin;

/// <summary>
/// On-demand Settings Workbench hosting WebView2.
/// Created only when user opens Settings and completely disposed on close
/// so zero msedgewebview2.exe processes remain in background.
/// </summary>
public class SettingsForm : Form
{
    private readonly WebView2 _webView = new();
    private bool _isReady;
    private string _pendingConfigJson = "{}";
    private bool _pendingSystemDark;

    public event Action<string>? ConfigChangedFromUi;

    public SettingsForm(Icon? appIcon)
    {
        Text = "Emoji 动态壁纸 2.5.6 - 桌面工作台";
        Size = new Size(1060, 720);
        MinimumSize = new Size(840, 560);
        StartPosition = FormStartPosition.CenterScreen;
        if (appIcon != null) Icon = appIcon;

        _webView.Dock = DockStyle.Fill;
        Controls.Add(_webView);

        _ = InitWebViewAsync();
    }

    private async Task InitWebViewAsync()
    {
        string userDataFolder = Path.Combine(
            Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
            "EmojiWallpaperWin", "WebView2_Settings");
        var env = await CoreWebView2Environment.CreateAsync(null, userDataFolder);
        await _webView.EnsureCoreWebView2Async(env);

        string wwwroot = Path.Combine(AppContext.BaseDirectory, "wwwroot");
        _webView.CoreWebView2.SetVirtualHostNameToFolderMapping(
            "app.local", wwwroot, CoreWebView2HostResourceAccessKind.Allow);

        _webView.CoreWebView2.WebMessageReceived += (_, args) =>
        {
            try
            {
                using var doc = JsonDocument.Parse(args.WebMessageAsJson);
                if (doc.RootElement.TryGetProperty("type", out var typeProp))
                {
                    string? msgType = typeProp.GetString();
                    if (msgType == "ready")
                    {
                        _isReady = true;
                        PushState(_pendingConfigJson, _pendingSystemDark);
                    }
                    else if (msgType == "config" && doc.RootElement.TryGetProperty("config", out var cfgProp))
                    {
                        ConfigChangedFromUi?.Invoke(cfgProp.GetRawText());
                    }
                }
            }
            catch { }
        };

        _webView.CoreWebView2.NavigationCompleted += (_, _) =>
        {
            _isReady = true;
            PushState(_pendingConfigJson, _pendingSystemDark);
        };

        _webView.Source = new Uri("https://app.local/index.html?mode=settings");
    }

    public void UpdateState(string configJson, bool systemDark)
    {
        _pendingConfigJson = configJson;
        _pendingSystemDark = systemDark;
        if (_isReady)
        {
            PushState(configJson, systemDark);
        }
    }

    private void PushState(string configJson, bool systemDark)
    {
        try
        {
            string msg = $"{{\"type\":\"state\",\"config\":{configJson},\"systemDark\":{(systemDark ? "true" : "false")}}}";
            _webView.CoreWebView2?.PostWebMessageAsJson(msg);
        }
        catch { }
    }

    protected override void Dispose(bool disposing)
    {
        if (disposing)
        {
            _webView.Dispose();
        }
        base.Dispose(disposing);
    }
}
