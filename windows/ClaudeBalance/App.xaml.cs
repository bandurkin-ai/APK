using System;
using System.Linq;
using System.Threading;
using System.Windows;
using Forms = System.Windows.Forms;

namespace ClaudeBalance;

public partial class App : Application
{
    private const string MutexName = "ClaudeBalance.SingleInstance";
    private const string ShowEventName = "ClaudeBalance.ShowWindow";

    private Mutex? _mutex;
    private EventWaitHandle? _showEvent;
    private Forms.NotifyIcon? _tray;
    private MainWindow? _window;

    /// <summary>--demo: показать интерфейс на выдуманных данных (для скриншотов).</summary>
    public static bool Demo { get; private set; }

    protected override void OnStartup(StartupEventArgs e)
    {
        base.OnStartup(e);
        // Даты и числа в контролах — по-русски
        var ru = System.Globalization.CultureInfo.GetCultureInfo("ru-RU");
        System.Globalization.CultureInfo.DefaultThreadCurrentUICulture = ru;
        FrameworkElement.LanguageProperty.OverrideMetadata(typeof(FrameworkElement),
            new FrameworkPropertyMetadata(System.Windows.Markup.XmlLanguage.GetLanguage("ru-RU")));
        DispatcherUnhandledException += (_, ex) =>
        {
            LogCrash(ex.Exception);
            ex.Handled = true;
        };
        AppDomain.CurrentDomain.UnhandledException += (_, ex) => LogCrash(ex.ExceptionObject as Exception);
        Demo = e.Args.Any(a => a.Equals("--demo", StringComparison.OrdinalIgnoreCase));

        _mutex = new Mutex(true, MutexName, out var isFirst);
        if (!isFirst)
        {
            // Уже запущено: просим первый экземпляр показать окно
            try { EventWaitHandle.OpenExisting(ShowEventName).Set(); } catch { }
            Shutdown();
            return;
        }

        _showEvent = new EventWaitHandle(false, EventResetMode.AutoReset, ShowEventName);
        var listener = new Thread(() =>
        {
            while (_showEvent.WaitOne())
                Dispatcher.BeginInvoke(ShowWindow);
        }) { IsBackground = true };
        listener.Start();

        _window = new MainWindow();
        _window.BalanceChanged += OnBalanceChanged;
        _window.LowBalance += OnLowBalance;
        CreateTray();

        var startHidden = e.Args.Any(a => a.Equals("--tray", StringComparison.OrdinalIgnoreCase));
        if (!startHidden) ShowWindow();
        _window.StartRefreshing();
        if (e.Args.Any(a => a.Equals("--settings", StringComparison.OrdinalIgnoreCase)))
            _window.OpenSettings();
    }

    private void CreateTray()
    {
        var iconStream = GetResourceStream(new Uri("pack://application:,,,/Assets/app.ico"))!.Stream;
        _tray = new Forms.NotifyIcon
        {
            Icon = new System.Drawing.Icon(iconStream, Forms.SystemInformation.SmallIconSize),
            Text = "Claude Balance",
            Visible = true,
        };
        _tray.MouseClick += (_, a) =>
        {
            if (a.Button == Forms.MouseButtons.Left) ToggleWindow();
        };
        _tray.BalloonTipClicked += (_, _) => ShowWindow();

        var menu = new Forms.ContextMenuStrip { ShowImageMargin = false, Font = new System.Drawing.Font("Segoe UI", 9.5f) };
        menu.Items.Add("Открыть", null, (_, _) => ShowWindow());
        menu.Items.Add("Обновить", null, async (_, _) => { if (_window != null) await _window.RefreshAsync(); });
        menu.Items.Add("Настройки", null, (_, _) => { ShowWindow(); _window?.OpenSettings(); });
        menu.Items.Add(new Forms.ToolStripSeparator());
        menu.Items.Add("Выход", null, (_, _) => ExitApp());
        _tray.ContextMenuStrip = menu;
    }

    private void OnBalanceChanged(string tooltip)
    {
        if (_tray == null) return;
        // NotifyIcon.Text ограничен 127 символами
        _tray.Text = tooltip.Length > 127 ? tooltip[..127] : tooltip;
    }

    private void OnLowBalance(string title, string text)
    {
        _tray?.ShowBalloonTip(8000, title, text, Forms.ToolTipIcon.Warning);
    }

    private void ToggleWindow()
    {
        if (_window == null) return;
        if (_window.IsVisible && _window.IsActive) _window.Hide();
        else ShowWindow();
    }

    private void ShowWindow()
    {
        if (_window == null) return;
        _window.PlaceNearTray();
        if (!_window.IsVisible) _window.Show();
        if (_window.WindowState == WindowState.Minimized) _window.WindowState = WindowState.Normal;
        _window.Activate();
        _window.Topmost = true;
        _window.Topmost = false;
        _window.Focus();
    }

    public static readonly string CrashLog = System.IO.Path.Combine(
        Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), "ClaudeBalance", "crash.log");

    private static void LogCrash(Exception? ex)
    {
        try
        {
            System.IO.Directory.CreateDirectory(System.IO.Path.GetDirectoryName(CrashLog)!);
            System.IO.File.AppendAllText(CrashLog, $"[{DateTime.Now:yyyy-MM-dd HH:mm:ss}] {ex}\n\n");
        }
        catch { }
    }

    public void ExitApp()
    {
        if (_tray != null) { _tray.Visible = false; _tray.Dispose(); }
        _window?.ForceClose();
        Shutdown();
    }

    protected override void OnExit(ExitEventArgs e)
    {
        _tray?.Dispose();
        _mutex?.Dispose();
        base.OnExit(e);
    }
}
