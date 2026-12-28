using System.Collections.Concurrent;
using System.Drawing.Imaging;
using System.Globalization;
using System.Net.Http;
using System.Runtime.InteropServices;
using System.Text;
using SkiaSharp;
using Svg.Skia;

namespace EmojiWallpaperWin;

/// <summary>
/// Caches pre-rasterized emoji/word bitmaps using Svg.Skia + SkiaSharp.
/// - native: OpenMoji full-color SVG (color/svg/{hex}.svg)
/// - vector (half-line): OpenMoji color SVG with theme-tinted line strokes
/// - outline: OpenMoji monochrome SVG (black/svg/{hex}.svg) recolored to theme outlineColor
/// - custom words / offline fallback: SkiaSharp text rendering (Microsoft YaHei UI / Segoe UI Emoji)
/// </summary>
public sealed class NativeEmojiCache : IDisposable
{
    private static readonly HttpClient Http = new() { Timeout = TimeSpan.FromSeconds(4) };
    private readonly Dictionary<string, Bitmap> _cache = new();
    private readonly ConcurrentDictionary<string, byte> _inflight = new();
    private readonly string _svgCacheDir;

    public event Action? OnAssetReady;

    public NativeEmojiCache()
    {
        _svgCacheDir = Path.Combine(
            Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
            "EmojiWallpaperWin", "openmoji_cache");
        Directory.CreateDirectory(Path.Combine(_svgCacheDir, "black"));
        Directory.CreateDirectory(Path.Combine(_svgCacheDir, "color"));
    }

    public Bitmap GetBitmap(WinEmojiItem item, Color outlineColor, int bucketSizePx = 128)
    {
        string style = item.Style?.Trim().ToLowerInvariant() switch
        {
            "vector" or "half-line" or "color" => "vector",
            "native" => "native",
            _ => "outline"
        };

        string key = $"{item.Char}|{style}|{outlineColor.ToArgb()}|{bucketSizePx}";
        lock (_cache)
        {
            if (_cache.TryGetValue(key, out var existing))
                return existing;
        }

        bool isWord = item.Char.Any(c => char.IsLetterOrDigit(c) || char.GetUnicodeCategory(c) == UnicodeCategory.OtherLetter);
        Bitmap bmp;

        if (!isWord)
        {
            string folder = style == "outline" ? "black" : "color";
            string? svgText = TryLoadCachedSvg(item.Char, folder);
            if (svgText != null)
            {
                try
                {
                    bmp = RenderSvgToBitmap(svgText, style, outlineColor, bucketSizePx);
                    lock (_cache) { _cache[key] = bmp; }
                    return bmp;
                }
                catch
                {
                    // Fall through to SkiaSharp text fallback if SVG parse fails
                }
            }
            else
            {
                // Non-blocking background download; triggers OnAssetReady when complete
                QueueSvgDownload(item.Char, folder);
            }
        }

        bmp = RenderTextFallback(item.Char, isWord, style, outlineColor, bucketSizePx);
        lock (_cache) { _cache[key] = bmp; }
        return bmp;
    }

    private static Bitmap RenderSvgToBitmap(string svgText, string style, Color outlineColor, int sizePx)
    {
        string processedSvg = svgText;
        if (style == "vector")
        {
            string hexColor = $"#{outlineColor.R:X2}{outlineColor.G:X2}{outlineColor.B:X2}";
            processedSvg = processedSvg
                .Replace("#000000", hexColor, StringComparison.OrdinalIgnoreCase)
                .Replace("#000\"", $"{hexColor}\"", StringComparison.OrdinalIgnoreCase)
                .Replace("stroke=\"black\"", $"stroke=\"{hexColor}\"", StringComparison.OrdinalIgnoreCase);
        }

        using var svg = new SKSvg();
        using var ms = new MemoryStream(Encoding.UTF8.GetBytes(processedSvg));
        var picture = svg.Load(ms);
        if (picture == null || picture.CullRect.Width <= 0 || picture.CullRect.Height <= 0)
            throw new InvalidOperationException("Empty SVG picture");

        var info = new SKImageInfo(sizePx, sizePx, SKColorType.Bgra8888, SKAlphaType.Premul);
        using var surface = SKSurface.Create(info);
        var canvas = surface.Canvas;
        canvas.Clear(SKColors.Transparent);

        float padding = sizePx * 0.08f;
        float targetSize = sizePx - padding * 2f;
        float scaleX = targetSize / picture.CullRect.Width;
        float scaleY = targetSize / picture.CullRect.Height;
        float scale = Math.Min(scaleX, scaleY);

        float drawW = picture.CullRect.Width * scale;
        float drawH = picture.CullRect.Height * scale;
        float dx = (sizePx - drawW) * 0.5f - picture.CullRect.Left * scale;
        float dy = (sizePx - drawH) * 0.5f - picture.CullRect.Top * scale;

        canvas.Save();
        canvas.Translate(dx, dy);
        canvas.Scale(scale);

        if (style == "outline")
        {
            var skColor = new SKColor(outlineColor.R, outlineColor.G, outlineColor.B, outlineColor.A);
            using var paint = new SKPaint
            {
                ColorFilter = SKColorFilter.CreateBlendMode(skColor, SKBlendMode.SrcIn),
                IsAntialias = true
            };
            canvas.DrawPicture(picture, paint);
        }
        else
        {
            canvas.DrawPicture(picture);
        }

        canvas.Restore();
        canvas.Flush();

        return SkiaSurfaceToBitmap(surface, sizePx, sizePx);
    }

    private static Bitmap RenderTextFallback(string text, bool isWord, string style, Color outlineColor, int sizePx)
    {
        var info = new SKImageInfo(sizePx, sizePx, SKColorType.Bgra8888, SKAlphaType.Premul);
        using var surface = SKSurface.Create(info);
        var canvas = surface.Canvas;
        canvas.Clear(SKColors.Transparent);

        int charCount = new StringInfo(text).LengthInTextElements;
        float factor = charCount >= 4 ? 0.26f : charCount == 3 ? 0.34f : charCount == 2 ? 0.46f : 0.68f;
        float fontSize = Math.Max(10f, sizePx * factor);

        using var typeface = SKTypeface.FromFamilyName(
            isWord ? "Microsoft YaHei UI" : "Segoe UI Emoji",
            isWord ? SKFontStyle.Bold : SKFontStyle.Normal);

        var skColor = (isWord || style == "outline")
            ? new SKColor(outlineColor.R, outlineColor.G, outlineColor.B, outlineColor.A)
            : SKColors.White;

        using var paint = new SKPaint
        {
            Typeface = typeface,
            TextSize = fontSize,
            IsAntialias = true,
            Color = skColor,
            TextAlign = SKTextAlign.Center
        };

        var metrics = paint.FontMetrics;
        float baselineY = sizePx * 0.5f - (metrics.Ascent + metrics.Descent) * 0.5f;
        canvas.DrawText(text, sizePx * 0.5f, baselineY, paint);
        canvas.Flush();

        return SkiaSurfaceToBitmap(surface, sizePx, sizePx);
    }

    private static Bitmap SkiaSurfaceToBitmap(SKSurface surface, int width, int height)
    {
        using var snapshot = surface.Snapshot();
        using var pixmap = snapshot.PeekPixels();
        var bmp = new Bitmap(width, height, PixelFormat.Format32bppPArgb);
        var bmpData = bmp.LockBits(new Rectangle(0, 0, width, height), ImageLockMode.WriteOnly, PixelFormat.Format32bppPArgb);
        try
        {
            int byteCount = width * height * 4;
            byte[] buffer = new byte[byteCount];
            Marshal.Copy(pixmap.GetPixels(), buffer, 0, byteCount);
            Marshal.Copy(buffer, 0, bmpData.Scan0, byteCount);
        }
        finally
        {
            bmp.UnlockBits(bmpData);
        }
        return bmp;
    }

    private string? TryLoadCachedSvg(string emoji, string folder)
    {
        foreach (string hex in GetHexCandidates(emoji))
        {
            string path = Path.Combine(_svgCacheDir, folder, $"{hex}.svg");
            if (File.Exists(path))
            {
                try { return File.ReadAllText(path, Encoding.UTF8); }
                catch { /* ignore corrupt cache */ }
            }
        }
        return null;
    }

    private void QueueSvgDownload(string emoji, string folder)
    {
        var candidates = GetHexCandidates(emoji);
        if (candidates.Count == 0) return;

        string primaryKey = $"{folder}:{candidates[0]}";
        if (!_inflight.TryAdd(primaryKey, 0)) return;

        _ = Task.Run(async () =>
        {
            try
            {
                foreach (string hex in candidates)
                {
                    string url = $"https://cdn.jsdelivr.net/gh/hfg-gmuend/openmoji@master/{folder}/svg/{hex}.svg";
                    try
                    {
                        using var res = await Http.GetAsync(url).ConfigureAwait(false);
                        if (res.IsSuccessStatusCode)
                        {
                            string svg = await res.Content.ReadAsStringAsync().ConfigureAwait(false);
                            if (svg.Contains("<svg", StringComparison.OrdinalIgnoreCase))
                            {
                                string path = Path.Combine(_svgCacheDir, folder, $"{hex}.svg");
                                await File.WriteAllTextAsync(path, svg, Encoding.UTF8).ConfigureAwait(false);
                                ClearMemoryCacheForEmoji(emoji);
                                OnAssetReady?.Invoke();
                                return;
                            }
                        }
                    }
                    catch
                    {
                        // Try next candidate
                    }
                }
            }
            finally
            {
                _inflight.TryRemove(primaryKey, out _);
            }
        });
    }

    private void ClearMemoryCacheForEmoji(string emoji)
    {
        // Note: called from background thread; OnAssetReady triggers UI thread Invalidate/Clear if needed.
        // We clear matching keys safely on next UI Clear() or lock on _cache.
        lock (_cache)
        {
            var keys = _cache.Keys.Where(k => k.StartsWith(emoji + "|", StringComparison.Ordinal)).ToList();
            foreach (var k in keys)
            {
                _cache[k].Dispose();
                _cache.Remove(k);
            }
        }
    }

    private static List<string> GetHexCandidates(string emoji)
    {
        if (string.IsNullOrEmpty(emoji)) return new List<string>();
        var codePoints = new List<int>();
        for (int i = 0; i < emoji.Length; i++)
        {
            int cp = char.ConvertToUtf32(emoji, i);
            codePoints.Add(cp);
            if (cp > 0xFFFF) i++;
        }

        var filtered = codePoints.Where(cp => cp != 0xFE0F && cp != 0xFE0E).ToList();
        string candNoVs = string.Join("-", filtered.Select(cp => cp.ToString("X")));
        string candFull = string.Join("-", codePoints.Select(cp => cp.ToString("X")));

        var list = new List<string>();
        if (!string.IsNullOrEmpty(candNoVs)) list.Add(candNoVs);
        if (!string.IsNullOrEmpty(candFull) && candFull != candNoVs) list.Add(candFull);
        return list;
    }

    public void Clear()
    {
        lock (_cache)
        {
            foreach (var bmp in _cache.Values) bmp.Dispose();
            _cache.Clear();
        }
    }

    public void Dispose() => Clear();
}
