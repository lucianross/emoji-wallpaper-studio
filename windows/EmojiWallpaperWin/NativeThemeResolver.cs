using System.Text.Json;

namespace EmojiWallpaperWin;

public sealed record WinEmojiItem(string Id, string Char, string Style);

public sealed record WinPalette(string Id, string Name, string Bg, string Outline);

public sealed record WinConfig(
    List<WinEmojiItem> Emojis,
    string Pattern,
    float Scale,
    float OffsetX,
    float OffsetY,
    WinPalette Palette,
    float DriftSpeed,
    float DriftAngleDeg,
    string DriftDirectionMode,
    string ThemeMode,
    float DarkBrightness,
    int TargetFps,
    bool PauseOnMaximized,
    bool OffscreenCacheEnabled,
    bool BatterySaveEnabled,
    int BatteryThreshold
)
{
    public static WinConfig Parse(string json)
    {
        try
        {
            using var doc = JsonDocument.Parse(json);
            var root = doc.RootElement;

            var emojis = new List<WinEmojiItem>();
            JsonElement arr;
            bool hasArr = (root.TryGetProperty("emojis", out arr) || root.TryGetProperty("elements", out arr))
                && arr.ValueKind == JsonValueKind.Array;
            if (hasArr)
            {
                foreach (var el in arr.EnumerateArray())
                {
                    if (el.ValueKind == JsonValueKind.String)
                    {
                        var ch = el.GetString() ?? "✨";
                        emojis.Add(new WinEmojiItem(ch, ch, "outline"));
                    }
                    else if (el.ValueKind == JsonValueKind.Object)
                    {
                        var id = el.TryGetProperty("id", out var idP) ? (idP.GetString() ?? "1") : "1";
                        var ch = el.TryGetProperty("char", out var chP) ? (chP.GetString() ?? "✨") : "✨";
                        var rawSt = (el.TryGetProperty("style", out var stP) ? (stP.GetString() ?? "outline") : "outline").ToLowerInvariant();
                        var st = rawSt switch
                        {
                            "native" => "native",
                            "vector" or "half-line" or "color" => "vector",
                            _ => "outline"
                        };
                        emojis.Add(new WinEmojiItem(id, ch, st));
                    }
                }
            }
            if (emojis.Count == 0)
            {
                emojis.Add(new WinEmojiItem("1", "🦊", "outline"));
                emojis.Add(new WinEmojiItem("2", "🌿", "outline"));
                emojis.Add(new WinEmojiItem("3", "☕", "outline"));
                emojis.Add(new WinEmojiItem("4", "✨", "outline"));
            }

            var pal = new WinPalette("sage-green", "Sage Green", "#B4CAB8", "#76987F");
            if (root.TryGetProperty("palette", out var palEl) && palEl.ValueKind == JsonValueKind.Object)
            {
                pal = new WinPalette(
                    palEl.TryGetProperty("id", out var p1) ? (p1.GetString() ?? pal.Id) : pal.Id,
                    palEl.TryGetProperty("name", out var p2) ? (p2.GetString() ?? pal.Name) : pal.Name,
                    palEl.TryGetProperty("bg", out var p3) ? (p3.GetString() ?? pal.Bg) : pal.Bg,
                    palEl.TryGetProperty("outline", out var p4) ? (p4.GetString() ?? pal.Outline) : pal.Outline
                );
            }

            float offX = 0f, offY = 0f;
            if (root.TryGetProperty("viewportOffset", out var vo) && vo.ValueKind == JsonValueKind.Object)
            {
                if (vo.TryGetProperty("x", out var vx)) offX = vx.GetSingle();
                if (vo.TryGetProperty("y", out var vy)) offY = vy.GetSingle();
            }

            return new WinConfig(
                Emojis: emojis,
                Pattern: root.TryGetProperty("pattern", out var pat) ? (pat.GetString() ?? "mosaic") : "mosaic",
                Scale: root.TryGetProperty("scale", out var sc) ? sc.GetSingle() : 1.0f,
                OffsetX: offX,
                OffsetY: offY,
                Palette: pal,
                DriftSpeed: root.TryGetProperty("driftSpeed", out var ds) ? ds.GetSingle() : 0.25f,
                DriftAngleDeg: root.TryGetProperty("driftAngleDeg", out var da) ? da.GetSingle() : 45f,
                DriftDirectionMode: root.TryGetProperty("driftDirectionMode", out var dm) ? (dm.GetString() ?? "fixed_angle") : "fixed_angle",
                ThemeMode: root.TryGetProperty("themeMode", out var tm) ? (tm.GetString() ?? "auto") : "auto",
                DarkBrightness: root.TryGetProperty("darkBrightness", out var db) ? db.GetSingle() : 0.75f,
                TargetFps: root.TryGetProperty("targetFps", out var tf) ? tf.GetInt32() : 24,
                PauseOnMaximized: !root.TryGetProperty("pauseOnMaximized", out var pm) || pm.GetBoolean(),
                OffscreenCacheEnabled: !root.TryGetProperty("offscreenCacheEnabled", out var oc) || oc.GetBoolean(),
                BatterySaveEnabled: !root.TryGetProperty("batterySaveEnabled", out var bs) || bs.GetBoolean(),
                BatteryThreshold: root.TryGetProperty("batteryThreshold", out var bt) ? bt.GetInt32() : 20
            );
        }
        catch
        {
            return new WinConfig(
                new List<WinEmojiItem> { new("1", "🦊", "outline"), new("2", "🌿", "outline"), new("3", "☕", "outline"), new("4", "✨", "outline") },
                "mosaic", 1.0f, 0f, 0f,
                new WinPalette("sage-green", "Sage Green", "#B4CAB8", "#76987F"),
                0.25f, 45f, "fixed_angle", "auto", 0.75f, 24, true, true, true, 20
            );
        }
    }
}

public static class NativeThemeResolver
{
    public static readonly List<WinPalette> Palettes = new()
    {
        new("sage-green", "Sage Green", "#B4CAB8", "#76987F"),
        new("lavender", "Lavender", "#E3DCF5", "#78609F"),
        new("sand", "Sand", "#F0E5D8", "#8D745E"),
        new("slate-blue", "Slate Blue", "#CDD7E5", "#4D6789"),
        new("peach-coral", "Peach Coral", "#FBDCD2", "#BC5E47"),
        new("butter-yellow", "Butter", "#FDF1CD", "#927725"),
        new("mint-fresh", "Mint", "#CEEFE6", "#3B7E72"),
        new("plum-berry", "Plum Berry", "#F0D5E7", "#8E4B7C"),
        new("fog-charcoal", "Charcoal", "#E2E4EC", "#3A3D46"),
        new("terracotta", "Terracotta", "#F3D2C4", "#9A4C32"),
        new("rose-quartz", "Rose Quartz", "#F7D6E0", "#9E4B68"),
        new("sky-blue", "Sky Blue", "#D3E7FA", "#3D6F9E"),
        new("midnight", "Midnight", "#1A1E29", "#8CA5D8"),
        new("obsidian", "Obsidian", "#1F2024", "#CACBD6"),
        new("deep-pine", "Deep Pine", "#17251D", "#88C096"),
        new("espresso", "Espresso", "#271D18", "#D6A581")
    };

    private static readonly HashSet<string> DarkIds = new() { "midnight", "obsidian", "deep-pine", "espresso" };
    private static readonly Dictionary<string, string> DayToNight = new()
    {
        ["sage-green"] = "deep-pine", ["mint-fresh"] = "deep-pine",
        ["lavender"] = "midnight", ["slate-blue"] = "midnight", ["sky-blue"] = "midnight",
        ["sand"] = "espresso", ["peach-coral"] = "espresso", ["terracotta"] = "espresso", ["butter-yellow"] = "espresso",
        ["plum-berry"] = "obsidian", ["rose-quartz"] = "obsidian", ["fog-charcoal"] = "obsidian"
    };
    private static readonly Dictionary<string, string> NightToDay = new()
    {
        ["deep-pine"] = "sage-green", ["midnight"] = "lavender", ["espresso"] = "sand", ["obsidian"] = "fog-charcoal"
    };

    public static (WinPalette Palette, bool IsDarkActive, float BrightnessFactor) Resolve(WinConfig config, bool systemDark)
    {
        bool isDark = config.ThemeMode switch
        {
            "day" => false,
            "night" => true,
            _ => systemDark
        };
        float brightness = isDark ? Math.Clamp(config.DarkBrightness, 0.20f, 1.0f) : 1.0f;
        var pal = config.Palette;

        bool isPreset = Palettes.Any(p => p.Id == pal.Id);
        if (isPreset)
        {
            bool presetDark = DarkIds.Contains(pal.Id);
            if (presetDark != isDark)
            {
                string targetId = isDark
                    ? (DayToNight.GetValueOrDefault(pal.Id) ?? "midnight")
                    : (NightToDay.GetValueOrDefault(pal.Id) ?? "sage-green");
                pal = Palettes.FirstOrDefault(p => p.Id == targetId) ?? pal;
            }
        }
        else
        {
            var cBg = ParseColor(pal.Bg, Color.FromArgb(180, 202, 184));
            double lum = (0.299 * cBg.R + 0.587 * cBg.G + 0.114 * cBg.B) / 255.0;
            bool customDark = lum < 0.5;
            if (customDark != isDark)
            {
                pal = isDark
                    ? pal with { Bg = "#1A1E29", Outline = "#8CA5D8" }
                    : pal with { Bg = "#B4CAB8", Outline = "#76987F" };
            }
        }
        return (pal, isDark, brightness);
    }

    public static Color ParseColor(string hex, Color fallback)
    {
        try
        {
            return ColorTranslator.FromHtml(hex);
        }
        catch
        {
            return fallback;
        }
    }
}
