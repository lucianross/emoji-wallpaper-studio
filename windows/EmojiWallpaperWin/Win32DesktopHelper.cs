using System.Diagnostics;
using System.Runtime.InteropServices;
using System.Text;
using Microsoft.Win32;

namespace EmojiWallpaperWin;

public static class Win32DesktopHelper
{
    private const uint WM_SPAWN_WORKER = 0x052C;
    private const uint SMTO_NORMAL = 0x0000;
    private const uint EVENT_SYSTEM_FOREGROUND = 0x0003;
    private const uint EVENT_SYSTEM_MOVESIZEEND = 0x000B;
    private const uint EVENT_SYSTEM_MINIMIZESTART = 0x0016;
    private const uint EVENT_SYSTEM_MINIMIZEEND = 0x0017;
    private const uint WINEVENT_OUTOFCONTEXT = 0x0000;
    private const int DWMWA_CLOAKED = 14;
    private const int GWL_STYLE = -16;
    private const int GWL_EXSTYLE = -20;
    private const int WS_CAPTION = 0x00C00000;
    private const int WS_THICKFRAME = 0x00040000;
    private const int WS_EX_TRANSPARENT = 0x00000020;
    private const int WS_EX_TOOLWINDOW = 0x00000080;
    private const int WS_EX_LAYERED = 0x00080000;
    private const int WS_EX_NOACTIVATE = 0x08000000;
    private const uint LWA_ALPHA = 0x00000002;
    public const int SRCCOPY = 0x00CC0020;

    [StructLayout(LayoutKind.Sequential)]
    public struct RECT
    {
        public int Left, Top, Right, Bottom;
    }

    private delegate bool EnumWindowsProc(IntPtr hwnd, IntPtr lParam);
    public delegate void WinEventDelegate(
        IntPtr hWinEventHook, uint eventType, IntPtr hwnd,
        int idObject, int idChild, uint dwEventThread, uint dwmsEventTime);

    [DllImport("user32.dll", SetLastError = true)]
    private static extern IntPtr FindWindow(string? lpClassName, string? lpWindowName);

    [DllImport("user32.dll", SetLastError = true)]
    private static extern IntPtr FindWindowEx(IntPtr hwndParent, IntPtr hwndChildAfter, string? lpszClass, string? lpszWindow);

    [DllImport("user32.dll", SetLastError = true)]
    private static extern IntPtr SendMessageTimeout(
        IntPtr hWnd, uint Msg, IntPtr wParam, IntPtr lParam,
        uint fuFlags, uint uTimeout, out IntPtr lpdwResult);

    [DllImport("user32.dll")]
    private static extern bool EnumWindows(EnumWindowsProc lpEnumFunc, IntPtr lParam);

    [DllImport("user32.dll", SetLastError = true)]
    private static extern IntPtr SetParent(IntPtr hWndChild, IntPtr hWndNewParent);

    [DllImport("user32.dll", SetLastError = true)]
    private static extern bool SetWindowPos(
        IntPtr hWnd, IntPtr hWndInsertAfter, int X, int Y, int cx, int cy, uint uFlags);

    [DllImport("user32.dll")]
    private static extern IntPtr GetForegroundWindow();

    [DllImport("user32.dll")]
    private static extern bool GetWindowRect(IntPtr hWnd, out RECT lpRect);

    [DllImport("user32.dll")]
    private static extern bool GetClientRect(IntPtr hWnd, out RECT lpRect);

    [DllImport("user32.dll", CharSet = CharSet.Auto)]
    private static extern int GetClassName(IntPtr hWnd, StringBuilder lpClassName, int nMaxCount);

    [DllImport("user32.dll")]
    private static extern bool IsIconic(IntPtr hWnd);

    [DllImport("user32.dll")]
    private static extern bool IsZoomed(IntPtr hWnd);

    [DllImport("user32.dll")]
    private static extern bool IsWindowVisible(IntPtr hWnd);

    [DllImport("user32.dll", CharSet = CharSet.Auto)]
    private static extern int GetWindowText(IntPtr hWnd, StringBuilder lpString, int nMaxCount);

    [DllImport("user32.dll")]
    private static extern int GetWindowLong(IntPtr hWnd, int nIndex);

    [DllImport("user32.dll")]
    private static extern bool GetLayeredWindowAttributes(IntPtr hwnd, out uint crKey, out byte bAlpha, out uint dwFlags);

    [DllImport("user32.dll")]
    private static extern uint GetWindowThreadProcessId(IntPtr hWnd, out uint lpdwProcessId);

    [DllImport("dwmapi.dll")]
    private static extern int DwmGetWindowAttribute(IntPtr hwnd, int dwAttribute, out int pvAttribute, int cbAttribute);

    [DllImport("gdi32.dll", SetLastError = true)]
    public static extern IntPtr CreateCompatibleDC(IntPtr hdc);

    [DllImport("gdi32.dll", SetLastError = true)]
    public static extern bool DeleteDC(IntPtr hdc);

    [DllImport("gdi32.dll", SetLastError = true)]
    public static extern IntPtr SelectObject(IntPtr hdc, IntPtr hgdiobj);

    [DllImport("gdi32.dll", SetLastError = true)]
    public static extern bool DeleteObject(IntPtr hObject);

    [DllImport("gdi32.dll", SetLastError = true)]
    public static extern bool BitBlt(
        IntPtr hdcDest, int nXDest, int nYDest, int nWidth, int nHeight,
        IntPtr hdcSrc, int nXSrc, int nYSrc, int dwRop);

    [DllImport("user32.dll")]
    public static extern IntPtr SetWinEventHook(
        uint eventMin, uint eventMax, IntPtr hmodWinEventProc,
        WinEventDelegate lpfnWinEventProc, uint idProcess, uint idThread, uint dwFlags);

    [DllImport("user32.dll")]
    public static extern bool UnhookWinEvent(IntPtr hWinEventHook);

    public static List<IntPtr> InstallDesktopOcclusionHooks(WinEventDelegate callback)
    {
        var hooks = new List<IntPtr>();
        void AddHook(uint evt)
        {
            IntPtr h = SetWinEventHook(evt, evt, IntPtr.Zero, callback, 0, 0, WINEVENT_OUTOFCONTEXT);
            if (h != IntPtr.Zero) hooks.Add(h);
        }
        AddHook(EVENT_SYSTEM_FOREGROUND);
        AddHook(EVENT_SYSTEM_MOVESIZEEND);
        AddHook(EVENT_SYSTEM_MINIMIZESTART);
        AddHook(EVENT_SYSTEM_MINIMIZEEND);
        return hooks;
    }

    public static IntPtr GetWorkerW()
    {
        IntPtr progman = FindWindow("Progman", null);
        if (progman == IntPtr.Zero) return IntPtr.Zero;

        SendMessageTimeout(progman, WM_SPAWN_WORKER, new IntPtr(0x0D), IntPtr.Zero, SMTO_NORMAL, 1000, out _);
        SendMessageTimeout(progman, WM_SPAWN_WORKER, new IntPtr(0x0D), new IntPtr(1), SMTO_NORMAL, 1000, out _);

        IntPtr workerW = IntPtr.Zero;
        EnumWindows((topHandle, _) =>
        {
            IntPtr shellView = FindWindowEx(topHandle, IntPtr.Zero, "SHELLDLL_DefView", null);
            if (shellView != IntPtr.Zero)
            {
                workerW = FindWindowEx(IntPtr.Zero, topHandle, "WorkerW", null);
                if (workerW == IntPtr.Zero)
                {
                    workerW = FindWindowEx(progman, IntPtr.Zero, "WorkerW", null);
                }
            }
            return true;
        }, IntPtr.Zero);

        return workerW != IntPtr.Zero ? workerW : progman;
    }

    [DllImport("user32.dll")]
    private static extern bool ShowWindow(IntPtr hWnd, int nCmdShow);

    [DllImport("user32.dll")]
    public static extern bool InvalidateRect(IntPtr hWnd, IntPtr lpRect, bool bErase);

    public static IntPtr EmbedBehindDesktopIcons(IntPtr childHwnd, Rectangle bounds)
    {
        IntPtr workerW = GetWorkerW();
        if (workerW == IntPtr.Zero) return IntPtr.Zero;

        SetParent(childHwnd, workerW);
        int targetW = bounds.Width;
        int targetH = bounds.Height;
        if (GetClientRect(workerW, out RECT wwRect))
        {
            targetW = Math.Max(targetW, wwRect.Right - wwRect.Left);
            targetH = Math.Max(targetH, wwRect.Bottom - wwRect.Top);
        }
        // SWP_NOZORDER (0x0004) | SWP_NOACTIVATE (0x0010) | SWP_SHOWWINDOW (0x0040)
        SetWindowPos(childHwnd, IntPtr.Zero, 0, 0, targetW, targetH, 0x0004 | 0x0010 | 0x0040);
        ShowWindow(childHwnd, 4); // SW_SHOWNOACTIVATE
        InvalidateRect(childHwnd, IntPtr.Zero, true);
        return workerW;
    }

    public static bool IsDesktopFocused()
    {
        IntPtr fg = GetForegroundWindow();
        if (fg == IntPtr.Zero) return true;
        var cls = new StringBuilder(128);
        GetClassName(fg, cls, cls.Capacity);
        string className = cls.ToString();
        if (className is "Progman" or "WorkerW") return true;
        return FindWindowEx(fg, IntPtr.Zero, "SHELLDLL_DefView", null) != IntPtr.Zero;
    }

    public static bool IsDesktopCoveredByWindow(
        IntPtr _hintHwnd,
        Rectangle screenBounds,
        IntPtr settingsHwnd,
        IntPtr wallpaperHwnd,
        IntPtr workerWHandle,
        bool pauseOnMaximized,
        out string occludingInfo)
    {
        occludingInfo = "none";
        if (IsDesktopFocused())
            return false;

        IntPtr progmanHandle = FindWindow("Progman", null);
        bool covered = false;
        string foundInfo = "none";
        double screenArea = Math.Max(1.0, (double)screenBounds.Width * screenBounds.Height);
        var cls = new StringBuilder(128);
        var titleSb = new StringBuilder(256);

        EnumWindows((w, _) =>
        {
            if (w == IntPtr.Zero || w == settingsHwnd || w == wallpaperHwnd || w == progmanHandle || w == workerWHandle)
                return true;
            if (!IsWindowVisible(w) || IsIconic(w))
                return true;

            if (DwmGetWindowAttribute(w, DWMWA_CLOAKED, out int cloaked, sizeof(int)) == 0 && cloaked != 0)
                return true;

            int exStyle = GetWindowLong(w, GWL_EXSTYLE);
            if ((exStyle & (WS_EX_TRANSPARENT | WS_EX_TOOLWINDOW | WS_EX_NOACTIVATE)) != 0)
                return true;

            if ((exStyle & WS_EX_LAYERED) != 0)
            {
                if (GetLayeredWindowAttributes(w, out uint _, out byte alpha, out uint flags) &&
                    (flags & LWA_ALPHA) != 0 && alpha == 0)
                    return true;
            }

            cls.Clear();
            GetClassName(w, cls, cls.Capacity);
            string className = cls.ToString();
            if (className is "Progman" or "WorkerW" or "SHELLDLL_DefView" or "Shell_TrayWnd" or "Shell_SecondaryTrayWnd"
                or "NotifyIconOverflowWindow" or "Windows.UI.Core.CoreWindow" or "DummyDWMListenerWindow"
                or "EdgeUiInputTopWndClass" or "EdgeUiInputWndClass" or "IME" or "MSCTFIME UI" or "tooltips_class32")
                return true;

            if (className == "ApplicationFrameWindow")
            {
                IntPtr coreChild = FindWindowEx(w, IntPtr.Zero, "Windows.UI.Core.CoreWindow", null);
                if (coreChild == IntPtr.Zero || !IsWindowVisible(coreChild))
                    return true;
            }

            titleSb.Clear();
            GetWindowText(w, titleSb, titleSb.Capacity);
            string title = titleSb.ToString().Trim();
            int style = GetWindowLong(w, GWL_STYLE);
            if (string.IsNullOrEmpty(title) && (style & WS_CAPTION) == 0 && (style & WS_THICKFRAME) == 0)
                return true;

            string procName = "";
            try
            {
                GetWindowThreadProcessId(w, out uint pid);
                if (pid != 0)
                    procName = Process.GetProcessById((int)pid).ProcessName;
            }
            catch { }

            if (string.Equals(procName, "explorer", StringComparison.OrdinalIgnoreCase) &&
                className is "Progman" or "WorkerW" or "Shell_TrayWnd" or "Shell_SecondaryTrayWnd")
                return true;

            if (!GetWindowRect(w, out RECT r))
                return true;

            int left = Math.Max(screenBounds.Left, r.Left);
            int top = Math.Max(screenBounds.Top, r.Top);
            int right = Math.Min(screenBounds.Right, r.Right);
            int bottom = Math.Min(screenBounds.Bottom, r.Bottom);
            if (right <= left || bottom <= top)
                return true;

            double overlapArea = (double)(right - left) * (bottom - top);
            double ratio = overlapArea / screenArea;

            bool hit = pauseOnMaximized
                ? ((IsZoomed(w) && ratio >= 0.50) || ratio >= 0.85)
                : (ratio >= 0.98);

            if (hit)
            {
                covered = true;
                foundInfo = $"Handle=0x{w.ToInt64():X} Class={className} Title=\"{title}\" Process={procName} Rect=({r.Left},{r.Top},{r.Right},{r.Bottom}) Ratio={ratio:P1}";
                return false;
            }

            return true;
        }, IntPtr.Zero);

        occludingInfo = foundInfo;
        return covered;
    }

    public static bool IsBatteryPowerSaveActive(bool enabled, int thresholdPct)
    {
        if (!enabled) return false;
        try
        {
            var ps = SystemInformation.PowerStatus;
            if (ps.PowerLineStatus == PowerLineStatus.Offline)
            {
                float pct = ps.BatteryLifePercent * 100f;
                if (pct <= thresholdPct) return true;
            }
        }
        catch { }
        return false;
    }

    public static bool IsWindowsDarkMode()
    {
        try
        {
            using var key = Registry.CurrentUser.OpenSubKey(@"Software\Microsoft\Windows\CurrentVersion\Themes\Personalize");
            var val = key?.GetValue("AppsUseLightTheme");
            if (val is int i) return i == 0;
        }
        catch { }
        return false;
    }
}
