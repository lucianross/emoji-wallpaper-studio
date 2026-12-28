using System.Text.Json;
using System.Text.Json.Nodes;
using Microsoft.Win32;

namespace EmojiWallpaperWin;

public class TrayAppContext : ApplicationContext
{
    private static readonly string[] Patterns = { "mosaic", "lotus", "bloom", "stacks", "prism", "scatter", "constellation", "convex", "concave" };
    private static readonly string[] SampleEmojis = { "🦊", "🌿", "☕", "✨", "🚀", "🪐", "🌙", "🌸", "🦋", "👾", "🎮", "⚡", "🍄", "💎", "🐱", "🍓", "🔥", "🌈" };
    private static readonly string[] Styles = { "outline", "vector", "native" };

    private readonly string _configPath;
    private readonly Icon? _appIcon;
    private readonly NotifyIcon _trayIcon;
    private readonly WallpaperHostForm _wallpaperForm;
    private SettingsForm? _settingsForm;
    private readonly ToolStripMenuItem _pauseMenuItem;
    private readonly ToolStripMenuItem _maxPauseMenuItem;
    private readonly Dictionary<int, ToolStripMenuItem> _fpsMenuItems = new();
    private readonly System.Windows.Forms.Timer _syncDebounceTimer = new() { Interval = 220 };

    private string _currentConfigJson;
    private bool _systemDark;
    private bool _batterySaveActive;
    private float _lastNonZeroSpeed = 0.25f;

    public TrayAppContext()
    {
        _configPath = ResolvePortableConfigPath();

        string icoPath = Path.Combine(AppContext.BaseDirectory, "app.ico");
        _appIcon = File.Exists(icoPath) ? new Icon(icoPath) : SystemIcons.Application;

        _currentConfigJson = LoadConfigJson();
        _systemDark = Win32DesktopHelper.IsWindowsDarkMode();
        RefreshPowerFlags();

        _wallpaperForm = new WallpaperHostForm(() =>
            _settingsForm != null && !_settingsForm.IsDisposed && _settingsForm.Visible ? _settingsForm.Handle : IntPtr.Zero);

        _syncDebounceTimer.Tick += (_, _) =>
        {
            _syncDebounceTimer.Stop();
            _wallpaperForm.UpdateState(_currentConfigJson, _systemDark, _batterySaveActive);
        };

        var menu = new ContextMenuStrip();
        var openItem = new ToolStripMenuItem("打开设置工作台", null, (_, _) => ShowSettings());
        var randomItem = new ToolStripMenuItem("随机切换组合", null, (_, _) => TriggerRandomize());
        _pauseMenuItem = new ToolStripMenuItem("暂停漂移", null, (_, _) => TogglePause());
        _maxPauseMenuItem = new ToolStripMenuItem("最大化遮挡自动暂停", null, (_, _) => ToggleMaxPause());

        var fpsMenu = new ToolStripMenuItem("帧率上限");
        foreach (int fps in new[] { 15, 24, 30, 60 })
        {
            int captured = fps;
            var item = new ToolStripMenuItem($"{fps}fps" + (fps == 24 ? " (推荐)" : ""), null, (_, _) => SetTargetFps(captured));
            _fpsMenuItems[fps] = item;
            fpsMenu.DropDownItems.Add(item);
        }

        var exitItem = new ToolStripMenuItem("退出", null, (_, _) => ExitApp());

        menu.Items.AddRange(new ToolStripItem[]
        {
            openItem,
            randomItem,
            _pauseMenuItem,
            new ToolStripSeparator(),
            _maxPauseMenuItem,
            fpsMenu,
            new ToolStripSeparator(),
            exitItem
        });

        _trayIcon = new NotifyIcon
        {
            Icon = _appIcon,
            Text = "Emoji 动态壁纸 2.5.6 (原生低功耗)",
            ContextMenuStrip = menu,
            Visible = true
        };
        _trayIcon.DoubleClick += (_, _) => ShowSettings();

        SystemEvents.UserPreferenceChanged += OnUserPreferenceChanged;
        SystemEvents.PowerModeChanged += OnPowerModeChanged;

        _wallpaperForm.Show();
        _wallpaperForm.UpdateState(_currentConfigJson, _systemDark, _batterySaveActive);
        SyncMenuChecks();
    }

    private void RefreshPowerFlags()
    {
        try
        {
            using var doc = JsonDocument.Parse(_currentConfigJson);
            bool batEnabled = !doc.RootElement.TryGetProperty("batterySaveEnabled", out var b) || b.GetBoolean();
            int threshold = doc.RootElement.TryGetProperty("batteryThreshold", out var t) ? t.GetInt32() : 20;
            _batterySaveActive = Win32DesktopHelper.IsBatteryPowerSaveActive(batEnabled, threshold);
        }
        catch
        {
            _batterySaveActive = false;
        }
    }

    private void OnConfigChangedFromUi(string newJson)
    {
        _currentConfigJson = newJson;
        SaveConfigJson(newJson);
        RefreshPowerFlags();
        SyncMenuChecks();

        _syncDebounceTimer.Stop();
        _syncDebounceTimer.Start();
    }

    private void OnUserPreferenceChanged(object sender, UserPreferenceChangedEventArgs e)
    {
        if (e.Category is UserPreferenceCategory.General or UserPreferenceCategory.Color)
        {
            bool nowDark = Win32DesktopHelper.IsWindowsDarkMode();
            if (nowDark != _systemDark)
            {
                _systemDark = nowDark;
                _wallpaperForm.BeginInvoke(() =>
                {
                    _wallpaperForm.UpdateState(_currentConfigJson, _systemDark, _batterySaveActive);
                    if (_settingsForm != null && !_settingsForm.IsDisposed)
                        _settingsForm.UpdateState(_currentConfigJson, _systemDark);
                });
            }
        }
    }

    private void OnPowerModeChanged(object sender, PowerModeChangedEventArgs e)
    {
        if (e.Mode == PowerModes.StatusChange)
        {
            bool prev = _batterySaveActive;
            RefreshPowerFlags();
            if (prev != _batterySaveActive)
            {
                _wallpaperForm.BeginInvoke(() =>
                {
                    _wallpaperForm.UpdateState(_currentConfigJson, _systemDark, _batterySaveActive);
                });
            }
        }
    }

    private void ShowSettings()
    {
        if (_settingsForm == null || _settingsForm.IsDisposed)
        {
            _settingsForm = new SettingsForm(_appIcon);
            _settingsForm.ConfigChangedFromUi += OnConfigChangedFromUi;
            _settingsForm.FormClosed += (_, _) =>
            {
                _syncDebounceTimer.Stop();
                var form = _settingsForm;
                _settingsForm = null;
                form?.Dispose();
                _wallpaperForm.SetPausedBySettings(false);
                _wallpaperForm.UpdateState(_currentConfigJson, _systemDark, _batterySaveActive);
            };
            _settingsForm.Show();
        }
        else
        {
            if (_settingsForm.WindowState == FormWindowState.Minimized)
                _settingsForm.WindowState = FormWindowState.Normal;
            _settingsForm.Activate();
        }

        _settingsForm.UpdateState(_currentConfigJson, _systemDark);
        _wallpaperForm.SetPausedBySettings(true);
    }

    private void TriggerRandomize()
    {
        try
        {
            var node = JsonNode.Parse(_currentConfigJson)?.AsObject() ?? new JsonObject();
            var rng = Random.Shared;
            int count = rng.Next(2, 5);
            var picked = SampleEmojis.OrderBy(_ => rng.Next()).Take(count).ToList();
            var arr = new JsonArray();
            for (int i = 0; i < picked.Count; i++)
            {
                arr.Add(new JsonObject
                {
                    ["id"] = $"{picked[i]}_{DateTimeOffset.UtcNow.ToUnixTimeMilliseconds()}_{i}",
                    ["char"] = picked[i],
                    ["style"] = Styles[rng.Next(Styles.Length)]
                });
            }
            node["emojis"] = arr;
            node["pattern"] = Patterns[rng.Next(Patterns.Length)];
            var pal = NativeThemeResolver.Palettes[rng.Next(NativeThemeResolver.Palettes.Count)];
            node["palette"] = new JsonObject
            {
                ["id"] = pal.Id,
                ["name"] = pal.Name,
                ["bg"] = pal.Bg,
                ["outline"] = pal.Outline
            };
            node["scale"] = Math.Round(0.85 + rng.NextDouble() * 0.55, 2);
            node["viewportOffset"] = new JsonObject { ["x"] = 0, ["y"] = 0 };

            CommitConfigFromHost(node.ToJsonString());
        }
        catch { }
    }

    private void TogglePause()
    {
        try
        {
            var node = JsonNode.Parse(_currentConfigJson)?.AsObject();
            if (node == null) return;
            float speed = node["driftSpeed"]?.GetValue<float>() ?? 0.25f;
            if (speed > 0.01f)
            {
                _lastNonZeroSpeed = speed;
                node["driftSpeed"] = 0.0f;
            }
            else
            {
                node["driftSpeed"] = _lastNonZeroSpeed > 0.01f ? _lastNonZeroSpeed : 0.25f;
            }
            CommitConfigFromHost(node.ToJsonString());
        }
        catch { }
    }

    private void ToggleMaxPause()
    {
        try
        {
            var node = JsonNode.Parse(_currentConfigJson)?.AsObject();
            if (node == null) return;
            bool cur = node["pauseOnMaximized"]?.GetValue<bool>() ?? true;
            node["pauseOnMaximized"] = !cur;
            CommitConfigFromHost(node.ToJsonString());
        }
        catch { }
    }

    private void SetTargetFps(int fps)
    {
        try
        {
            var node = JsonNode.Parse(_currentConfigJson)?.AsObject();
            if (node == null) return;
            node["targetFps"] = fps;
            CommitConfigFromHost(node.ToJsonString());
        }
        catch { }
    }

    private void CommitConfigFromHost(string json)
    {
        _currentConfigJson = json;
        SaveConfigJson(json);
        RefreshPowerFlags();
        _wallpaperForm.UpdateState(_currentConfigJson, _systemDark, _batterySaveActive);
        if (_settingsForm != null && !_settingsForm.IsDisposed)
            _settingsForm.UpdateState(_currentConfigJson, _systemDark);
        SyncMenuChecks();
    }

    private void SyncMenuChecks()
    {
        try
        {
            using var doc = JsonDocument.Parse(_currentConfigJson);
            float speed = doc.RootElement.TryGetProperty("driftSpeed", out var p) ? p.GetSingle() : 0.25f;
            _pauseMenuItem.Text = speed <= 0.01f ? "恢复漂移" : "暂停漂移";

            bool maxPause = !doc.RootElement.TryGetProperty("pauseOnMaximized", out var m) || m.GetBoolean();
            _maxPauseMenuItem.Checked = maxPause;

            int fps = doc.RootElement.TryGetProperty("targetFps", out var f) ? f.GetInt32() : 24;
            foreach (var kv in _fpsMenuItems)
                kv.Value.Checked = kv.Key == fps;
        }
        catch { }
    }

    private static string ResolvePortableConfigPath()
    {
        string portablePath = Path.Combine(AppContext.BaseDirectory, "config.json");
        try
        {
            string probe = Path.Combine(AppContext.BaseDirectory, $".write_probe_{Environment.ProcessId}");
            File.WriteAllText(probe, "");
            File.Delete(probe);
            return portablePath;
        }
        catch
        {
            string appData = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), "EmojiWallpaper");
            Directory.CreateDirectory(appData);
            return Path.Combine(appData, "config.json");
        }
    }

    private string LoadConfigJson()
    {
        if (File.Exists(_configPath))
        {
            try
            {
                string txt = File.ReadAllText(_configPath);
                if (!string.IsNullOrWhiteSpace(txt)) return txt;
            }
            catch { }
        }
        string defJson = """
        {
          "emojis": [
            {"id":"1","char":"🦊","style":"outline"},
            {"id":"2","char":"🌿","style":"outline"},
            {"id":"3","char":"☕","style":"outline"},
            {"id":"4","char":"✨","style":"outline"}
          ],
          "pattern": "mosaic",
          "density": 1.0,
          "palette": {"id":"sage-green","name":"Sage Green","bg":"#B4CAB8","outline":"#76987F"},
          "viewportOffset": {"x":0,"y":0},
          "scale": 1.0,
          "driftSpeed": 0.25,
          "driftAngleDeg": 45,
          "driftDirectionMode": "fixed_angle",
          "themeMode": "auto",
          "darkBrightness": 0.75,
          "targetFps": 24,
          "pauseOnMaximized": true,
          "offscreenCacheEnabled": true,
          "batterySaveEnabled": true,
          "batteryThreshold": 20
        }
        """;
        SaveConfigJson(defJson);
        return defJson;
    }

    private void SaveConfigJson(string json)
    {
        try { File.WriteAllText(_configPath, json); } catch { }
    }

    private void ExitApp()
    {
        _syncDebounceTimer.Stop();
        _syncDebounceTimer.Dispose();
        SystemEvents.UserPreferenceChanged -= OnUserPreferenceChanged;
        SystemEvents.PowerModeChanged -= OnPowerModeChanged;
        _trayIcon.Visible = false;
        _trayIcon.Dispose();
        if (_settingsForm != null && !_settingsForm.IsDisposed)
        {
            _settingsForm.Close();
            _settingsForm.Dispose();
        }
        _wallpaperForm.Close();
        ExitThread();
    }
}
