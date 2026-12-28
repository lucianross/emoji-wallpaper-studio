using System.Drawing.Drawing2D;

namespace EmojiWallpaperWin;

/// <summary>
/// Pure native GDI+ renderer for all 9 infinite-tiling patterns (including Convex & Concave lenses).
/// </summary>
public static class NativePatternRenderer
{
    private sealed class Mulberry32
    {
        private int _s;
        public Mulberry32(int seed) => _s = seed;
        public double NextDouble()
        {
            unchecked
            {
                _s += 0x6d2b79f5;
                int t = (_s ^ (int)((uint)_s >> 15)) * (1 | _s);
                t = (t + (t ^ (int)((uint)t >> 7)) * (61 | t)) ^ t;
                uint res = (uint)(t ^ (int)((uint)t >> 14));
                return res / 4294967296.0;
            }
        }
    }

    public sealed record PeriodicTileSpec(
        float TileWorldW,
        float TileWorldH,
        int TilePxW,
        int TilePxH,
        int WrapCols,
        int WrapRows);

    private static int FloorMod(int value, int mod)
    {
        if (mod <= 0) return value;
        int r = value % mod;
        return r < 0 ? r + mod : r;
    }

    public static PeriodicTileSpec ComputePeriodicTileSpec(string pattern, int screenWidth, int screenHeight, float userScale)
    {
        float scale = Math.Clamp(userScale, 0.2f, 5.0f);
        float minWorldW = Math.Max(1f, screenWidth) / scale;
        float minWorldH = Math.Max(1f, screenHeight) / scale;

        float tileWorldW, tileWorldH;
        int cols = 0, rows = 0;

        switch (pattern)
        {
            case "mosaic":
            {
                const float cell = 576f;
                cols = Math.Max(1, (int)Math.Ceiling(minWorldW / cell));
                rows = Math.Max(1, (int)Math.Ceiling(minWorldH / cell));
                tileWorldW = cols * cell;
                tileWorldH = rows * cell;
                break;
            }
            case "stacks":
            {
                const float cellW = 72f;
                float cellH = 72f * 0.94f * 0.86f;
                int rawC = Math.Max(2, (int)Math.Ceiling(minWorldW / cellW));
                cols = (rawC % 2 != 0) ? rawC + 1 : rawC;
                rows = Math.Max(2, (int)Math.Ceiling(minWorldH / cellH));
                tileWorldW = cols * cellW;
                tileWorldH = rows * cellH;
                break;
            }
            case "scatter":
            {
                const float cell = 64f;
                cols = Math.Max(2, (int)Math.Ceiling(minWorldW / cell));
                rows = Math.Max(2, (int)Math.Ceiling(minWorldH / cell));
                tileWorldW = cols * cell;
                tileWorldH = rows * cell;
                break;
            }
            case "constellation":
            {
                const float cell = 96f;
                cols = Math.Max(2, (int)Math.Ceiling(minWorldW / cell));
                rows = Math.Max(2, (int)Math.Ceiling(minWorldH / cell));
                tileWorldW = cols * cell;
                tileWorldH = rows * cell;
                break;
            }
            default:
            {
                tileWorldW = Math.Max(minWorldW, 900f);
                tileWorldH = Math.Max(minWorldH, 900f);
                break;
            }
        }

        return new PeriodicTileSpec(
            tileWorldW,
            tileWorldH,
            Math.Max(1, (int)Math.Round(tileWorldW * scale)),
            Math.Max(1, (int)Math.Round(tileWorldH * scale)),
            cols,
            rows);
    }

    public static void RenderPeriodicTile(
        Graphics g,
        PeriodicTileSpec spec,
        WinConfig config,
        bool systemDark,
        NativeEmojiCache emojiCache)
    {
        RenderInternal(g, spec.TilePxW, spec.TilePxH, config, 0, 0, systemDark, emojiCache, spec);
    }

    public static void Render(
        Graphics g,
        int width,
        int height,
        WinConfig config,
        double driftX,
        double driftY,
        bool systemDark,
        NativeEmojiCache emojiCache)
    {
        RenderInternal(g, width, height, config, driftX, driftY, systemDark, emojiCache, null);
    }

    private static void RenderInternal(
        Graphics g,
        int width,
        int height,
        WinConfig config,
        double driftX,
        double driftY,
        bool systemDark,
        NativeEmojiCache emojiCache,
        PeriodicTileSpec? periodicSpec)
    {
        if (width <= 0 || height <= 0) return;

        var (palette, _, brightness) = NativeThemeResolver.Resolve(config, systemDark);
        Color bgColor = NativeThemeResolver.ParseColor(palette.Bg, Color.FromArgb(180, 202, 184));
        Color outlineColor = NativeThemeResolver.ParseColor(palette.Outline, Color.FromArgb(118, 152, 127));

        g.Clear(bgColor);
        if (config.Emojis.Count == 0)
        {
            ApplyDimming(g, width, height, brightness);
            return;
        }

        bool isLens = config.Pattern is "convex" or "concave";
        if (isLens)
        {
            g.SmoothingMode = SmoothingMode.HighSpeed;
            g.InterpolationMode = InterpolationMode.NearestNeighbor;
            g.CompositingQuality = CompositingQuality.HighSpeed;
        }
        else
        {
            g.SmoothingMode = SmoothingMode.AntiAlias;
            g.InterpolationMode = InterpolationMode.Bilinear;
        }

        float scale = Math.Clamp(config.Scale, 0.2f, 5.0f);
        float panX = periodicSpec != null ? 0f : config.OffsetX + (float)driftX;
        float panY = periodicSpec != null ? 0f : config.OffsetY + (float)driftY;
        float centerX = periodicSpec != null ? 0f : width / 2f;
        float centerY = periodicSpec != null ? 0f : height / 2f;

        float buffer = Math.Max(140f, 240f / scale);
        float startX = periodicSpec != null ? -buffer : (-centerX - panX) / scale - buffer;
        float endX = periodicSpec != null ? periodicSpec.TileWorldW + buffer : (width - centerX - panX) / scale + buffer;
        float startY = periodicSpec != null ? -buffer : (-centerY - panY) / scale - buffer;
        float endY = periodicSpec != null ? periodicSpec.TileWorldH + buffer : (height - centerY - panY) / scale + buffer;

        var savedState = g.Save();
        g.TranslateTransform(centerX + panX, centerY + panY);
        g.ScaleTransform(scale, scale);

        using var maskBrush = new SolidBrush(bgColor);

        void DrawItem(WinEmojiItem item, float x, float y, float size, float rotRad = 0f, bool withMask = false)
        {
            if (size <= 0f) return;
            var st = g.Save();
            g.TranslateTransform(x, y);
            if (rotRad != 0f)
                g.RotateTransform((float)(rotRad * 180.0 / Math.PI));

            if (withMask)
            {
                float r = (size / 2f) * 0.95f;
                g.FillEllipse(maskBrush, -r, -r, r * 2f, r * 2f);
            }

            var bmp = emojiCache.GetBitmap(item, outlineColor, 128);
            g.DrawImage(bmp, -size / 2f, -size / 2f, size, size);
            g.Restore(st);
        }

        int wrapCols = periodicSpec?.WrapCols ?? 0;
        int wrapRows = periodicSpec?.WrapRows ?? 0;

        void DrawAtTileCorners(Action<DrawDelegate> renderFn)
        {
            if (periodicSpec == null)
            {
                renderFn(DrawItem);
                return;
            }
            float[] oxs = { 0f, periodicSpec.TileWorldW };
            float[] oys = { 0f, periodicSpec.TileWorldH };
            foreach (float ox in oxs)
                foreach (float oy in oys)
                    renderFn((item, x, y, size, rot, mask) => DrawItem(item, x + ox, y + oy, size, rot, mask));
        }

        switch (config.Pattern)
        {
            case "lotus":
                DrawAtTileCorners(d => RenderLotus(startX, endX, startY, endY, config.Emojis, d));
                break;
            case "stacks":
                RenderStacks(startX, endX, startY, endY, config.Emojis, DrawItem, wrapCols, wrapRows);
                break;
            case "scatter":
                RenderScatter(startX, endX, startY, endY, config.Emojis, DrawItem, wrapCols, wrapRows);
                break;
            case "prism":
                DrawAtTileCorners(d => RenderPrism(startX, endX, startY, endY, config.Emojis, d));
                break;
            case "bloom":
                DrawAtTileCorners(d => RenderBloom(startX, endX, startY, endY, config.Emojis, d));
                break;
            case "constellation":
                RenderConstellation(g, startX, endX, startY, endY, config.Emojis, outlineColor, DrawItem, wrapCols, wrapRows);
                break;
            case "convex":
                RenderConvex(startX, endX, startY, endY, config.Emojis, width, height, centerX, centerY, panX, panY, scale, DrawItem);
                break;
            case "concave":
                RenderConcave(startX, endX, startY, endY, config.Emojis, width, height, centerX, centerY, panX, panY, scale, DrawItem);
                break;
            default:
                RenderMosaic(startX, endX, startY, endY, config.Emojis, DrawItem, wrapCols, wrapRows);
                break;
        }

        g.Restore(savedState);
        ApplyDimming(g, width, height, brightness);
    }

    private static void ApplyDimming(Graphics g, int w, int h, float brightness)
    {
        if (brightness < 0.995f)
        {
            int alpha = Math.Clamp((int)Math.Round((1f - brightness) * 255f), 0, 220);
            using var dimBrush = new SolidBrush(Color.FromArgb(alpha, 0, 0, 0));
            g.FillRectangle(dimBrush, 0, 0, w, h);
        }
    }

    private delegate void DrawDelegate(WinEmojiItem item, float x, float y, float size, float rotRad = 0f, bool withMask = false);

    private static int WrapIndex(int val, int len) => ((val % len) + len) % len;

    private static void RenderMosaic(float startX, float endX, float startY, float endY, List<WinEmojiItem> emojis, DrawDelegate draw, int wrapCols = 0, int wrapRows = 0)
    {
        const float unitSize = 48f;
        const int blockSize = 12;
        float blockPx = blockSize * unitSize;
        int minBx = (int)Math.Floor(startX / blockPx);
        int maxBx = (int)Math.Ceiling(endX / blockPx);
        int minBy = (int)Math.Floor(startY / blockPx);
        int maxBy = (int)Math.Ceiling(endY / blockPx);

        int baseSeed = 54321;
        foreach (var e in emojis)
            if (e.Char.Length > 0) baseSeed = unchecked(baseSeed * 37 + e.Char[0]);

        for (int bx = minBx; bx <= maxBx; bx++)
        {
            for (int by = minBy; by <= maxBy; by++)
            {
                int wbx = FloorMod(bx, wrapCols);
                int wby = FloorMod(by, wrapRows);
                int hash = unchecked((wbx * 1597334677) ^ (wby * -482951495) ^ baseSeed);
                var rand = new Mulberry32(hash);
                var occ = new bool[blockSize, blockSize];
                var placed = new List<(int r, int c, int span)>();

                bool CanFit(int r, int c, int span)
                {
                    if (r + span > blockSize || c + span > blockSize) return false;
                    for (int dr = 0; dr < span; dr++)
                        for (int dc = 0; dc < span; dc++)
                            if (occ[r + dr, c + dc]) return false;
                    return true;
                }
                void Mark(int r, int c, int span)
                {
                    for (int dr = 0; dr < span; dr++)
                        for (int dc = 0; dc < span; dc++)
                            occ[r + dr, c + dc] = true;
                }

                var cands = new List<(int r, int c, double score)>();
                for (int r = 0; r <= blockSize - 3; r++)
                    for (int c = 0; c <= blockSize - 3; c++)
                        cands.Add((r, c, (((r % 2) ^ (c % 2)) != 0 ? 0.35 : 0.0) + rand.NextDouble()));
                cands.Sort((a, b) => b.score.CompareTo(a.score));

                int largeCount = 0;
                foreach (var pos in cands)
                {
                    if (largeCount >= 4) break;
                    bool tooClose = placed.Any(p => p.span == 3 && MathCompat.hypot(p.r - pos.r, p.c - pos.c) < 3.2);
                    if (tooClose) continue;
                    if (CanFit(pos.r, pos.c, 3))
                    {
                        Mark(pos.r, pos.c, 3);
                        placed.Add((pos.r, pos.c, 3));
                        largeCount++;
                    }
                }

                for (int r = 0; r < blockSize; r++)
                {
                    for (int c = 0; c < blockSize; c++)
                    {
                        if (occ[r, c]) continue;
                        if (CanFit(r, c, 2) && rand.NextDouble() < 0.62)
                        {
                            Mark(r, c, 2);
                            placed.Add((r, c, 2));
                        }
                        else
                        {
                            Mark(r, c, 1);
                            placed.Add((r, c, 1));
                        }
                    }
                }

                foreach (var p in placed)
                {
                    int gx = bx * blockSize + p.c;
                    int gy = by * blockSize + p.r;
                    float x = (gx + p.span * 0.5f) * unitSize;
                    float y = (gy + p.span * 0.5f) * unitSize;
                    draw(emojis[WrapIndex(gx + gy * 31, emojis.Count)], x, y, p.span * unitSize * 0.92f);
                }
            }
        }
    }

    private static void RenderLotus(float startX, float endX, float startY, float endY, List<WinEmojiItem> emojis, DrawDelegate draw)
    {
        if (0 >= startX - 60 && 0 <= endX + 60 && 0 >= startY - 60 && 0 <= endY + 60)
            draw(emojis[0], 0, 0, 44f);

        double maxR = Math.Sqrt(Math.Pow(Math.Max(Math.Abs(startX), Math.Abs(endX)), 2) + Math.Pow(Math.Max(Math.Abs(startY), Math.Abs(endY)), 2)) + 80;
        double b = 96.0 / (2.0 * Math.PI);
        for (int arm = 0; arm < 2; arm++)
        {
            double armOff = arm * Math.PI;
            double theta = 2.8, r = b * theta;
            int step = 0;
            while (r <= maxR)
            {
                double ang = theta + armOff;
                float x = (float)(r * Math.Cos(ang)), y = (float)(r * Math.Sin(ang));
                if (x >= startX - 50 && x <= endX + 50 && y >= startY - 50 && y <= endY + 50)
                {
                    float rot = (float)(ang + Math.Atan2(b, r) + Math.PI / 2.0);
                    draw(emojis[WrapIndex(arm * 7 + step, emojis.Count)], x, y, 30f, rot);
                }
                theta += 48.0 / Math.Sqrt(r * r + b * b);
                r = b * theta;
                step++;
            }
        }
    }

    private static void RenderStacks(float startX, float endX, float startY, float endY, List<WinEmojiItem> emojis, DrawDelegate draw, int wrapCols = 0, int wrapRows = 0)
    {
        const float colW = 72f;
        float iconSize = colW * 0.94f;
        float stepY = iconSize * 0.86f;
        int minC = (int)Math.Floor(startX / colW) - 1, maxC = (int)Math.Ceiling(endX / colW) + 1;
        int minR = (int)Math.Floor(startY / stepY) - 1, maxR = (int)Math.Ceiling(endY / stepY) + 1;
        for (int c = minC; c <= maxC; c++)
        {
            int wc = FloorMod(c, wrapCols);
            float offY = Math.Abs(c) % 2 == 1 ? stepY * 0.5f : 0f;
            float x = (c + 0.5f) * colW;
            for (int r = minR; r <= maxR; r++)
            {
                int wr = FloorMod(r, wrapRows);
                float y = r * stepY + offY;
                float rot = (float)(Math.Sin(wr * 0.75 + wc * 1.2) * (8.0 * Math.PI / 180.0));
                draw(emojis[WrapIndex(wc + wr * 31, emojis.Count)], x, y, iconSize, rot, true);
            }
        }
    }

    private static void RenderScatter(float startX, float endX, float startY, float endY, List<WinEmojiItem> emojis, DrawDelegate draw, int wrapCols = 0, int wrapRows = 0)
    {
        const float cellSize = 64f;
        int minX = (int)Math.Floor(startX / cellSize) - 1, maxX = (int)Math.Ceiling(endX / cellSize) + 1;
        int minY = (int)Math.Floor(startY / cellSize) - 1, maxY = (int)Math.Ceiling(endY / cellSize) + 1;
        for (int cx = minX; cx <= maxX; cx++)
        {
            for (int cy = minY; cy <= maxY; cy++)
            {
                int wcx = FloorMod(cx, wrapCols);
                int wcy = FloorMod(cy, wrapRows);
                unchecked
                {
                    int h = (wcx * 374761393) ^ (wcy * 668265263);
                    double r1 = ((uint)((h ^ (int)((uint)h >> 13)) * 1274126177)) / 4294967296.0;
                    if (r1 > 0.94) continue;
                    double r2 = ((uint)((h ^ (int)((uint)h >> 17)) * -1640531535)) / 4294967296.0;
                    double r3 = ((uint)((h ^ (int)((uint)h >> 11)) * -1153374643)) / 4294967296.0;
                    double rRot = ((uint)((h ^ (int)((uint)h >> 7)) * 19349663)) / 4294967296.0;
                    bool isHero = (Math.Abs(wcx * 3 + wcy * 5) % 7 == 0) && r1 > 0.35;
                    float size = isHero ? 54f : r1 < 0.22 ? 24f : r1 < 0.58 ? 34f : 44f;
                    float jitter = isHero ? 4f : r1 < 0.22 ? 16f : r1 < 0.58 ? 10f : 8f;
                    float x = (cx + 0.5f) * cellSize + (float)((r2 - 0.5) * jitter * 2.0);
                    float y = (cy + 0.5f) * cellSize + (float)((r3 - 0.5) * jitter * 2.0);
                    float rot = (float)((rRot - 0.5) * (84.0 * Math.PI / 180.0));
                    draw(emojis[WrapIndex(wcx + wcy * 43, emojis.Count)], x, y, size, rot);
                }
            }
        }
    }

    private static void RenderPrism(float startX, float endX, float startY, float endY, List<WinEmojiItem> emojis, DrawDelegate draw)
    {
        if (0 >= startX - 50 && 0 <= endX + 50 && 0 >= startY - 50 && 0 <= endY + 50)
            draw(emojis[0], 0, 0, 46f);
        double maxD = Math.Sqrt(Math.Pow(Math.Max(Math.Abs(startX), Math.Abs(endX)), 2) + Math.Pow(Math.Max(Math.Abs(startY), Math.Abs(endY)), 2)) + 80;
        int maxS = (int)Math.Ceiling(maxD / 48.0);
        for (int s = 1; s <= maxS; s++)
        {
            double r = 48.0 + (s - 1) * 48.0;
            bool even = s % 2 == 0;
            for (int k = 0; k < 16; k++)
            {
                double ang = (k * Math.PI * 2.0) / 16.0 + (even ? Math.PI / 16.0 : 0.0);
                float x = (float)(r * Math.Cos(ang)), y = (float)(r * Math.Sin(ang));
                if (x < startX - 50 || x > endX + 50 || y < startY - 50 || y > endY + 50) continue;
                draw(emojis[(s * 3 + k) % emojis.Count], x, y, s == 1 ? 30f : 34f, (float)(ang + Math.PI / 2.0));
            }
        }
    }

    private static void RenderBloom(float startX, float endX, float startY, float endY, List<WinEmojiItem> emojis, DrawDelegate draw)
    {
        if (0 >= startX - 50 && 0 <= endX + 50 && 0 >= startY - 50 && 0 <= endY + 50)
            draw(emojis[0], 0, 0, 48f);
        double maxR = Math.Sqrt(Math.Pow(Math.Max(Math.Abs(startX), Math.Abs(endX)), 2) + Math.Pow(Math.Max(Math.Abs(startY), Math.Abs(endY)), 2)) + 80;
        int rings = (int)Math.Ceiling(maxR / 46.0);
        for (int ring = 1; ring <= rings; ring++)
        {
            double r = 50.0 + (ring - 1) * 46.0;
            int petals = Math.Max(6, (int)Math.Floor((2.0 * Math.PI * r) / 44.0));
            double step = (Math.PI * 2.0) / petals;
            double off = ring * 2.399963;
            for (int p = 0; p < petals; p++)
            {
                double ang = off + p * step;
                float x = (float)(r * Math.Cos(ang)), y = (float)(r * Math.Sin(ang));
                if (x < startX - 50 || x > endX + 50 || y < startY - 50 || y > endY + 50) continue;
                draw(emojis[(ring * 5 + p) % emojis.Count], x, y, 32f, (float)(ang + Math.PI / 2.0));
            }
        }
    }

    private static void RenderConstellation(Graphics g, float startX, float endX, float startY, float endY, List<WinEmojiItem> emojis, Color outlineColor, DrawDelegate draw, int wrapCols = 0, int wrapRows = 0)
    {
        const float sector = 96f;
        int minX = (int)Math.Floor(startX / sector) - 1, maxX = (int)Math.Ceiling(endX / sector) + 1;
        int minY = (int)Math.Floor(startY / sector) - 1, maxY = (int)Math.Ceiling(endY / sector) + 1;
        var nodes = new List<(float x, float y, float size, int idx)>();
        for (int sx = minX; sx <= maxX; sx++)
        {
            for (int sy = minY; sy <= maxY; sy++)
            {
                int wsx = FloorMod(sx, wrapCols);
                int wsy = FloorMod(sy, wrapRows);
                var rand = new Mulberry32(unchecked((wsx * 73856093) ^ (wsy * 19349663)));
                float nx = (sx + 0.18f + (float)rand.NextDouble() * 0.64f) * sector;
                float ny = (sy + 0.18f + (float)rand.NextDouble() * 0.64f) * sector;
                int idx = WrapIndex(wsx * 11 + wsy * 37, emojis.Count);
                nodes.Add((nx, ny, 34f, idx));
                if (rand.NextDouble() > 0.45)
                {
                    double d = 32.0 + rand.NextDouble() * 22.0, a = rand.NextDouble() * Math.PI * 2.0;
                    nodes.Add((nx + (float)(d * Math.Cos(a)), ny + (float)(d * Math.Sin(a)), 22f, (idx + 1) % emojis.Count));
                }
            }
        }
        using var linePen = new Pen(Color.FromArgb(72, outlineColor), 1.0f);
        for (int i = 0; i < nodes.Count; i++)
        {
            var na = nodes[i];
            int lim = Math.Min(nodes.Count, i + 8);
            for (int j = i + 1; j < lim; j++)
            {
                var nb = nodes[j];
                float dx = na.x - nb.x, dy = na.y - nb.y;
                float dsq = dx * dx + dy * dy;
                if (dsq < 12100f && dsq > 625f) g.DrawLine(linePen, na.x, na.y, nb.x, nb.y);
            }
        }
        foreach (var n in nodes) draw(emojis[n.idx], n.x, n.y, n.size);
    }

    private static void RenderConvex(float startX, float endX, float startY, float endY, List<WinEmojiItem> emojis, int w, int h, float cx, float cy, float panX, float panY, float scale, DrawDelegate draw)
    {
        const float colStep = 54f;
        float rowStep = colStep * (float)(Math.Sqrt(3.0) / 2.0);
        int minC = (int)Math.Floor(startX / colStep) - 1, maxC = (int)Math.Ceiling(endX / colStep) + 1;
        int minR = (int)Math.Floor(startY / rowStep) - 1, maxR = (int)Math.Ceiling(endY / rowStep) + 1;
        float halfW = w / 2f, halfH = h / 2f, lockW = w / 4f, lockH = h / 4f;

        for (int c = minC; c <= maxC; c++)
        {
            for (int r = minR; r <= maxR; r++)
            {
                float x = (c + (Math.Abs(r) % 2 == 1 ? 0.5f : 0f)) * colStep;
                float y = r * rowStep;
                float sx = cx + panX + x * scale, sy = cy + panY + y * scale;
                if (sx < -60 || sx > w + 60 || sy < -60 || sy > h + 60) continue;

                float dx = sx - halfW, dy = sy - halfH;
                float factor = 1.0f;
                if (Math.Abs(dx) > lockW || Math.Abs(dy) > lockH)
                {
                    float ex = Math.Max(0f, Math.Abs(dx) - lockW) / (w / 4f);
                    float ey = Math.Max(0f, Math.Abs(dy) - lockH) / (h / 4f);
                    double t = Math.Min(1.0, Math.Sqrt(ex * ex + ey * ey) / 1.15);
                    factor = (float)(0.25 + 0.75 * Math.Cos(t * Math.PI * 0.5));
                }
                draw(emojis[WrapIndex(c * 17 + r * 29, emojis.Count)], x, y, 52f * factor);
            }
        }
    }

    private static void RenderConcave(float startX, float endX, float startY, float endY, List<WinEmojiItem> emojis, int w, int h, float cx, float cy, float panX, float panY, float scale, DrawDelegate draw)
    {
        const float colStep = 60f;
        float rowStep = colStep * (float)(Math.Sqrt(3.0) / 2.0);
        int minC = (int)Math.Floor(startX / colStep) - 1, maxC = (int)Math.Ceiling(endX / colStep) + 1;
        int minR = (int)Math.Floor(startY / rowStep) - 1, maxR = (int)Math.Ceiling(endY / rowStep) + 1;
        float halfW = w / 2f, halfH = h / 2f;
        float maxScreenR = (float)Math.Sqrt(halfW * halfW + halfH * halfH) * 0.88f;

        for (int c = minC; c <= maxC; c++)
        {
            for (int r = minR; r <= maxR; r++)
            {
                float x = (c + (Math.Abs(r) % 2 == 1 ? 0.5f : 0f)) * colStep;
                float y = r * rowStep;
                float sx = cx + panX + x * scale, sy = cy + panY + y * scale;
                if (sx < -70 || sx > w + 70 || sy < -70 || sy > h + 70) continue;

                float dx = sx - halfW, dy = sy - halfH;
                double u = Math.Min(1.25, Math.Sqrt(dx * dx + dy * dy) / maxScreenR);
                float factor = (float)(1.0 + 1.7 * Math.Pow(u, 1.25));
                draw(emojis[WrapIndex(c * 19 + r * 31, emojis.Count)], x, y, 22f * factor);
            }
        }
    }
}

internal static class MathCompat
{
    public static double hypot(double a, double b) => Math.Sqrt(a * a + b * b);
}
