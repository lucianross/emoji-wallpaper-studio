using System.Diagnostics;

namespace EmojiWallpaperWin;

/// <summary>
/// Pure native GDI+ Wallpaper Host embedded behind desktop icons (WorkerW).
/// Zero WebView2 overhead. Note: WS_EX_TRANSPARENT is intentionally omitted so
/// GDI+ OnPaint is never suppressed by DWM; SHELLDLL_DefView already handles desktop input.
/// </summary>
public class WallpaperHostForm : Form
{
    private const int WS_EX_TOOLWINDOW = 0x00000080;
    private const int WS_EX_NOACTIVATE = 0x08000000;
    private const int WM_MOUSEACTIVATE = 0x0021;
    private const int MA_NOACTIVATE = 3;

    private readonly NativeEmojiCache _emojiCache = new();
    private readonly System.Windows.Forms.Timer _frameTimer = new();
    private readonly Stopwatch _stopwatch = new();

    private List<IntPtr> _hooks = new();
    private Win32DesktopHelper.WinEventDelegate? _fgDelegate;
    private readonly Func<IntPtr> _getSettingsHwnd;

    private WinConfig _config = WinConfig.Parse("{}");
    private bool _systemDark;
    private bool _batterySaveActive;
    private bool _isPausedBySettings;
    private bool _isOccludedByWindow;
    private bool _isDesktopFocused = true;
    private string _lastOccludingInfo = "none";
    private int _tickCount;
    private int _lastBitBltSrcX;
    private int _lastBitBltSrcY;

    private double _driftX;
    private double _driftY;
    private double _phase;
    private long _lastTickMs;

    private Bitmap? _tileBitmap;
    private NativePatternRenderer.PeriodicTileSpec? _tileSpec;
    private IntPtr _memDc = IntPtr.Zero;
    private IntPtr _hBitmap = IntPtr.Zero;
    private IntPtr _oldHBitmap = IntPtr.Zero;
    private bool _bufferDirty = true;
    private IntPtr _embeddedWorkerW = IntPtr.Zero;

    public WallpaperHostForm(Func<IntPtr> getSettingsHwnd)
    {
        _getSettingsHwnd = getSettingsHwnd;
        DoubleBuffered = true;
        SetStyle(ControlStyles.AllPaintingInWmPaint | ControlStyles.UserPaint | ControlStyles.OptimizedDoubleBuffer | ControlStyles.Opaque, true);
        FormBorderStyle = FormBorderStyle.None;
        ShowInTaskbar = false;
        Opacity = 1.0;
        StartPosition = FormStartPosition.Manual;

        var screen = SystemInformation.VirtualScreen;
        Bounds = screen;

        _frameTimer.Tick += (_, _) => OnFrameTick();
        _emojiCache.OnAssetReady += () =>
        {
            if (!IsDisposed && IsHandleCreated)
                BeginInvoke(() => { _bufferDirty = true; Invalidate(); });
        };
        _stopwatch.Start();
    }

    protected override CreateParams CreateParams
    {
        get
        {
            var cp = base.CreateParams;
            cp.ExStyle |= WS_EX_NOACTIVATE | WS_EX_TOOLWINDOW;
            return cp;
        }
    }

    protected override bool ShowWithoutActivation => true;

    protected override void WndProc(ref Message m)
    {
        if (m.Msg == WM_MOUSEACTIVATE)
        {
            m.Result = new IntPtr(MA_NOACTIVATE);
            return;
        }
        base.WndProc(ref m);
    }

    protected override void OnShown(EventArgs e)
    {
        base.OnShown(e);
        var screen = SystemInformation.VirtualScreen;
        _embeddedWorkerW = Win32DesktopHelper.EmbedBehindDesktopIcons(Handle, screen);
        Bounds = new Rectangle(0, 0, screen.Width, screen.Height);
        Visible = true;
        Opacity = 1.0;

        _fgDelegate = OnWindowStateChanged;
        _hooks = Win32DesktopHelper.InstallDesktopOcclusionHooks(_fgDelegate);

        // Force synchronous first-frame render immediately on startup
        _bufferDirty = true;
        Invalidate(false);
        Update();

        CheckOcclusionNow();
        SyncTimerState();
        WriteStartupDiag();
    }

    private void WriteStartupDiag()
    {
        try
        {
            string dir = Path.Combine(
                Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                "EmojiWallpaperWin");
            Directory.CreateDirectory(dir);
            var px = _tileBitmap != null
                ? _tileBitmap.GetPixel(_tileBitmap.Width / 2, _tileBitmap.Height / 2)
                : Color.Empty;
            string info =
                $"Time={DateTime.Now:O}\n" +
                $"WorkerW=0x{_embeddedWorkerW.ToInt64():X}\n" +
                $"FormHandle=0x{Handle.ToInt64():X} Visible={Visible} Opacity={Opacity} Bounds={Bounds} ClientSize={ClientSize}\n" +
                $"Buffer={(_tileBitmap != null ? $"{_tileBitmap.Width}x{_tileBitmap.Height}" : "null")} CenterPixel={px}\n" +
                $"Occluded={_isOccludedByWindow} Focused={_isDesktopFocused} TimerEnabled={_frameTimer.Enabled} Pattern={_config.Pattern}\n" +
                $"Drift=({_driftX:F2},{_driftY:F2}) BitBltSrc=({_lastBitBltSrcX},{_lastBitBltSrcY}) Tick={_tickCount}\n" +
                $"OccludingWindow={_lastOccludingInfo}\n";
            File.WriteAllText(Path.Combine(dir, "startup_diag.txt"), info);
        }
        catch { }
    }

    private void OnWindowStateChanged(
        IntPtr hWinEventHook, uint eventType, IntPtr hwnd,
        int idObject, int idChild, uint dwEventThread, uint dwmsEventTime)
    {
        CheckOcclusionNow(hwnd);
    }

    public void CheckOcclusionNow(IntPtr hintHwnd = default)
    {
        var screen = Screen.PrimaryScreen?.Bounds ?? SystemInformation.VirtualScreen;
        bool occluded = Win32DesktopHelper.IsDesktopCoveredByWindow(
            hintHwnd, screen, _getSettingsHwnd(), Handle, _embeddedWorkerW, _config.PauseOnMaximized, out string occludingInfo);
        bool focused = Win32DesktopHelper.IsDesktopFocused();
        _lastOccludingInfo = occludingInfo;
        if (occluded != _isOccludedByWindow || focused != _isDesktopFocused)
        {
            _isOccludedByWindow = occluded;
            _isDesktopFocused = focused;
            if (occluded)
            {
                try
                {
                    string dir = Path.Combine(
                        Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
                        "EmojiWallpaperWin");
                    Directory.CreateDirectory(dir);
                    File.AppendAllText(Path.Combine(dir, "occlusion.log"),
                        $"{DateTime.Now:O} OCCLUDED: {occludingInfo}\n");
                }
                catch { }
            }
            SyncTimerState();
        }
    }

    public void SetPausedBySettings(bool paused)
    {
        if (_isPausedBySettings != paused)
        {
            _isPausedBySettings = paused;
            SyncTimerState();
            if (!paused) Invalidate();
        }
    }

    public void UpdateState(string configJson, bool systemDark, bool batterySaveActive)
    {
        var parsed = WinConfig.Parse(configJson);
        bool resetDrift = parsed.OffsetX == 0f && parsed.OffsetY == 0f &&
            (_config.OffsetX != 0f || _config.OffsetY != 0f);

        _config = parsed;
        _systemDark = systemDark;
        _batterySaveActive = batterySaveActive;

        if (resetDrift)
        {
            _driftX = 0;
            _driftY = 0;
            _phase = 0;
        }
        _bufferDirty = true;
        CheckOcclusionNow();
        SyncTimerState();
        _tickCount++;
        Invalidate(false);
        if (IsHandleCreated)
        {
            Win32DesktopHelper.InvalidateRect(Handle, IntPtr.Zero, false);
        }
        if (_tickCount == 15)
        {
            WriteStartupDiag();
        }
    }

    private void SyncTimerState()
    {
        bool shouldAnimate = !_isOccludedByWindow && !_isPausedBySettings && _config.DriftSpeed > 0.01f;
        if (!shouldAnimate)
        {
            _frameTimer.Stop();
            return;
        }

        int effectiveFps = Math.Clamp(_config.TargetFps, 15, 60);
        if (_batterySaveActive) effectiveFps = Math.Min(effectiveFps, 15);
        if (_config.Pattern is "convex" or "concave") effectiveFps = Math.Min(effectiveFps, 15);
        if (!_isDesktopFocused) effectiveFps = Math.Min(effectiveFps, 12);

        _frameTimer.Interval = Math.Max(16, (int)Math.Round(1000.0 / effectiveFps));
        if (!_frameTimer.Enabled)
        {
            _lastTickMs = _stopwatch.ElapsedMilliseconds;
            _frameTimer.Start();
        }
    }

    private void OnFrameTick()
    {
        long now = _stopwatch.ElapsedMilliseconds;
        double dt = Math.Clamp((now - _lastTickMs) / 1000.0, 0.0, 0.15);
        _lastTickMs = now;

        if (dt > 0 && _config.DriftSpeed > 0.01f)
        {
            double rad = _config.DriftAngleDeg * Math.PI / 180.0;
            bool isSingleCenter = _config.Pattern is "lotus" or "prism" or "bloom";
            if (_config.DriftDirectionMode == "fixed_angle" && !isSingleCenter)
            {
                double pxPerSec = _config.DriftSpeed * 48.0;
                _driftX += Math.Cos(rad) * pxPerSec * dt;
                _driftY += Math.Sin(rad) * pxPerSec * dt;
            }
            else if (_config.DriftDirectionMode == "fixed_angle" && isSingleCenter)
            {
                _phase += dt * _config.DriftSpeed * 0.55;
                double amp = 160.0 * Math.Sin(_phase);
                _driftX = Math.Cos(rad) * amp;
                _driftY = Math.Sin(rad) * amp;
            }
            else
            {
                _phase += dt * _config.DriftSpeed * 0.55;
                _driftX = Math.Sin(_phase) * 160.0;
                _driftY = Math.Sin(_phase * 0.70710678 + Math.PI / 5.0) * 160.0;
            }
        }
        _tickCount++;
        Invalidate(false);
        if (IsHandleCreated)
        {
            Win32DesktopHelper.InvalidateRect(Handle, IntPtr.Zero, false);
        }
        if (_tickCount == 15)
        {
            WriteStartupDiag();
        }
    }

    protected override void OnPaintBackground(PaintEventArgs e)
    {
    }

    protected override void OnPaint(PaintEventArgs e)
    {
        int w = ClientSize.Width;
        int h = ClientSize.Height;
        if (w <= 0 || h <= 0) return;

        bool isLens = _config.Pattern is "convex" or "concave";
        if (isLens || !_config.OffscreenCacheEnabled)
        {
            NativePatternRenderer.Render(e.Graphics, w, h, _config, _driftX, _driftY, _systemDark, _emojiCache);
            return;
        }

        var spec = NativePatternRenderer.ComputePeriodicTileSpec(_config.Pattern, w, h, _config.Scale);
        if (spec.TilePxW > 4096 || spec.TilePxH > 4096)
        {
            NativePatternRenderer.Render(e.Graphics, w, h, _config, _driftX, _driftY, _systemDark, _emojiCache);
            return;
        }

        if (_bufferDirty || _tileBitmap == null || _tileSpec != spec || _memDc == IntPtr.Zero)
        {
            RebuildPeriodicTileBuffer(spec);
        }

        if (_tileBitmap == null || _memDc == IntPtr.Zero) return;

        int tileW = _tileBitmap.Width;
        int tileH = _tileBitmap.Height;
        double totalShiftX = w * 0.5 + _config.OffsetX + _driftX;
        double totalShiftY = h * 0.5 + _config.OffsetY + _driftY;

        int wrapX = (((int)Math.Round(totalShiftX) % tileW) + tileW) % tileW;
        int wrapY = (((int)Math.Round(totalShiftY) % tileH) + tileH) % tileH;

        IntPtr hdc = e.Graphics.GetHdc();
        try
        {
            bool recordedSrc = false;
            int[] xStarts = wrapX > 0 ? new[] { wrapX - tileW, wrapX } : new[] { 0 };
            int[] yStarts = wrapY > 0 ? new[] { wrapY - tileH, wrapY } : new[] { 0 };
            foreach (int tx in xStarts)
            {
                int dstX = Math.Max(0, tx);
                int copyW = Math.Min(w, tx + tileW) - dstX;
                if (copyW <= 0) continue;
                int srcX = dstX - tx;

                foreach (int ty in yStarts)
                {
                    int dstY = Math.Max(0, ty);
                    int copyH = Math.Min(h, ty + tileH) - dstY;
                    if (copyH <= 0) continue;
                    int srcY = dstY - ty;

                    if (!recordedSrc)
                    {
                        _lastBitBltSrcX = srcX;
                        _lastBitBltSrcY = srcY;
                        recordedSrc = true;
                    }

                    Win32DesktopHelper.BitBlt(
                        hdc, dstX, dstY, copyW, copyH,
                        _memDc, srcX, srcY, Win32DesktopHelper.SRCCOPY);
                }
            }
        }
        finally
        {
            e.Graphics.ReleaseHdc(hdc);
        }
    }

    private void RebuildPeriodicTileBuffer(NativePatternRenderer.PeriodicTileSpec spec)
    {
        ReleaseGdiCache();

        _tileBitmap = new Bitmap(spec.TilePxW, spec.TilePxH, System.Drawing.Imaging.PixelFormat.Format32bppPArgb);
        using (var bg = Graphics.FromImage(_tileBitmap))
        {
            NativePatternRenderer.RenderPeriodicTile(bg, spec, _config, _systemDark, _emojiCache);
        }
        _tileSpec = spec;
        _bufferDirty = false;

        _memDc = Win32DesktopHelper.CreateCompatibleDC(IntPtr.Zero);
        if (_memDc != IntPtr.Zero)
        {
            _hBitmap = _tileBitmap.GetHbitmap();
            _oldHBitmap = Win32DesktopHelper.SelectObject(_memDc, _hBitmap);
        }
    }

    private void ReleaseGdiCache()
    {
        if (_memDc != IntPtr.Zero)
        {
            if (_oldHBitmap != IntPtr.Zero)
            {
                Win32DesktopHelper.SelectObject(_memDc, _oldHBitmap);
                _oldHBitmap = IntPtr.Zero;
            }
            if (_hBitmap != IntPtr.Zero)
            {
                Win32DesktopHelper.DeleteObject(_hBitmap);
                _hBitmap = IntPtr.Zero;
            }
            Win32DesktopHelper.DeleteDC(_memDc);
            _memDc = IntPtr.Zero;
        }
        _tileBitmap?.Dispose();
        _tileBitmap = null;
    }

    protected override void Dispose(bool disposing)
    {
        if (disposing)
        {
            _frameTimer.Stop();
            _frameTimer.Dispose();
            foreach (var h in _hooks)
                Win32DesktopHelper.UnhookWinEvent(h);
            _hooks.Clear();
            ReleaseGdiCache();
            _emojiCache.Dispose();
        }
        base.Dispose(disposing);
    }
}
