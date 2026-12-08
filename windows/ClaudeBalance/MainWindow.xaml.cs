using System;
using System.Collections.Generic;
using System.ComponentModel;
using System.Diagnostics;
using System.Globalization;
using System.Linq;
using System.Threading.Tasks;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Input;
using System.Windows.Media;
using System.Windows.Media.Animation;
using System.Windows.Threading;
using ClaudeBalance.Controls;
using ClaudeBalance.Services;
using Wpf.Ui.Appearance;
using Wpf.Ui.Controls;

namespace ClaudeBalance;

public sealed record ModelRow(string Name, string Amount, string Share, double Fraction, Brush Brush);

public partial class MainWindow : FluentWindow
{
    private static readonly CultureInfo Ru = CultureInfo.GetCultureInfo("ru-RU");
    private static readonly Color[] Palette =
    {
        Color.FromRgb(0xD9, 0x77, 0x57), // терракота
        Color.FromRgb(0x4F, 0x8B, 0xFF), // синий
        Color.FromRgb(0x2E, 0xB8, 0x9A), // бирюзовый
        Color.FromRgb(0xA9, 0x7B, 0xF5), // фиолетовый
        Color.FromRgb(0xF2, 0xB1, 0x3C), // янтарный
        Color.FromRgb(0xE8, 0x6A, 0x9E), // розовый
        Color.FromRgb(0x8A, 0x94, 0xA6), // серый
    };

    private readonly CostClient _client = new();
    private readonly DispatcherTimer _timer = new();
    private AppSettings _settings = SettingsStore.Load();
    private bool _busy;
    private bool _forceClose;
    private bool _placed;
    private double _heroFraction;

    public event Action<string>? BalanceChanged;
    public event Action<string, string>? LowBalance;

    public MainWindow()
    {
        InitializeComponent();
        ApplyTheme(_settings.Theme);
        _timer.Tick += async (_, _) => await RefreshAsync();
        HeroBarHost.SizeChanged += (_, _) => HeroBarFill.Width = HeroBarHost.ActualWidth * _heroFraction;
        PreviewKeyDown += OnKey;
        ShowEmptyState();
    }

    // ───────────────────────── Окно и трей ─────────────────────────

    public void PlaceNearTray()
    {
        if (_placed) return;
        _placed = true;
        var wa = SystemParameters.WorkArea;
        Height = Math.Min(Height, wa.Height - 24);
        Left = wa.Right - Width - 12;
        Top = wa.Bottom - Height - 12;
    }

    public void ForceClose()
    {
        _forceClose = true;
        Close();
    }

    protected override void OnClosing(CancelEventArgs e)
    {
        if (!_forceClose)
        {
            e.Cancel = true;   // крестик прячет окно в трей
            Hide();
            return;
        }
        base.OnClosing(e);
    }

    private async void OnKey(object sender, KeyEventArgs e)
    {
        if (e.Key == Key.F5) { e.Handled = true; await RefreshAsync(); }
        else if (e.Key == Key.Escape)
        {
            e.Handled = true;
            if (SettingsView.Visibility == Visibility.Visible) ShowDashboard();
            else Hide();
        }
    }

    public void StartRefreshing()
    {
        _timer.Interval = TimeSpan.FromMinutes(Math.Clamp(_settings.RefreshMinutes, 1, 240));
        _timer.Start();
        _ = RefreshAsync();
    }

    // ───────────────────────── Загрузка данных ─────────────────────────

    public async Task RefreshAsync()
    {
        if (_busy) return;
        if (App.Demo) { RenderDemo(); return; }
        var (key, _) = KeyProvider.Resolve();
        if (key == null)
        {
            OnboardingCard.Visibility = Visibility.Visible;
            ErrorBar.IsOpen = false;
            BalanceChanged?.Invoke("Claude Balance — нужен Admin-ключ");
            return;
        }
        OnboardingCard.Visibility = Visibility.Collapsed;

        _busy = true;
        RefreshIcon.Visibility = Visibility.Collapsed;
        RefreshRing.Visibility = Visibility.Visible;
        try
        {
            var today = DateOnly.FromDateTime(DateTime.UtcNow);
            var monthStart = new DateOnly(today.Year, today.Month, 1);
            var from = new[] { today.AddDays(-29), monthStart }.Min();
            if (HasTopUp && TopUpDay < from) from = TopUpDay;

            var days = await _client.GetDailyCostsAsync(key, from, today);
            Render(days, today);
            ErrorBar.IsOpen = false;
            FooterText.Text = $"Обновлено в {DateTime.Now:HH:mm} · каждые {_settings.RefreshMinutes} мин";
        }
        catch (Exception ex)
        {
            ErrorBar.Message = ex is ApiException ? ex.Message : "Нет связи с api.anthropic.com. " + ex.Message;
            ErrorBar.IsOpen = true;
            FooterText.Text = $"Ошибка в {DateTime.Now:HH:mm} · повтор через {_settings.RefreshMinutes} мин";
        }
        finally
        {
            _busy = false;
            RefreshRing.Visibility = Visibility.Collapsed;
            RefreshIcon.Visibility = Visibility.Visible;
        }
    }

    private bool HasTopUp => _settings.TopUpUsd > 0 && _settings.TopUpDate.HasValue;
    private DateOnly TopUpDay => DateOnly.FromDateTime(_settings.TopUpDate ?? DateTime.UtcNow);

    private void Render(List<DailyCost> days, DateOnly today)
    {
        var byDay = days.ToDictionary(d => d.Day);
        decimal Day(DateOnly d) => byDay.TryGetValue(d, out var v) ? v.Usd : 0m;

        var todaySpend = Day(today);
        var yesterday = Day(today.AddDays(-1));
        var monthStart = new DateOnly(today.Year, today.Month, 1);
        var monthDays = days.Where(d => d.Day >= monthStart && d.Day <= today).ToList();
        var month = monthDays.Sum(d => d.Usd);
        var avg7 = Enumerable.Range(1, 7).Sum(i => Day(today.AddDays(-i))) / 7m;

        // Плитки
        AnimateMoney(TodayText, todaySpend);
        TodayHint.Text = yesterday > 0 ? $"вчера {Money(yesterday)}" : "вчера $0";
        AnimateMoney(MonthText, month);
        MonthHint.Text = $"{today.Day} дн. · {today.ToString("MMMM", Ru)}";
        AnimateMoney(AvgText, avg7);

        // Главная карточка
        decimal? remaining = null;
        if (HasTopUp)
        {
            var spentSince = days.Where(d => d.Day >= TopUpDay).Sum(d => d.Usd);
            remaining = _settings.TopUpUsd - spentSince;
            var low = remaining <= _settings.LowThresholdUsd;

            HeroCard.Background = (Brush)FindResource(low ? "HeroWarnBrush" : "HeroBrush");
            HeroLabel.Text = low ? "Осталось мало" : "Осталось на счёте";
            AnimateMoney(HeroAmount, remaining.Value);
            HeroBarHost.Visibility = Visibility.Visible;
            SetHeroFraction((double)Math.Clamp(remaining.Value / _settings.TopUpUsd, 0m, 1m));
            HeroLeft.Text = $"Потрачено {Money(spentSince)}";
            HeroRight.Text = $"из {Money(_settings.TopUpUsd)} с {TopUpDay.ToString("d MMM", Ru)}";
            HeroBadge.Text = $"{Math.Clamp(remaining.Value / _settings.TopUpUsd * 100m, 0m, 100m):0}%";

            if (avg7 > 0 && remaining > 0)
            {
                var runway = (int)Math.Floor(remaining.Value / avg7);
                RunwayText.Text = runway > 365 ? "> года" : $"~{runway} дн.";
                RunwayHint.Text = runway > 365 ? "при текущем темпе" : $"до {DateTime.Today.AddDays(runway).ToString("d MMM", Ru)}";
            }
            else
            {
                RunwayText.Text = remaining <= 0 ? "0 дн." : "∞";
                RunwayHint.Text = remaining <= 0 ? "пополните счёт" : "нет расходов";
            }

            CheckLowBalance(remaining.Value);
        }
        else
        {
            HeroCard.Background = (Brush)FindResource("HeroBrush");
            HeroLabel.Text = "Потрачено в этом месяце";
            AnimateMoney(HeroAmount, month);
            HeroBarHost.Visibility = Visibility.Collapsed;
            HeroLeft.Text = "Укажите пополнение в настройках, чтобы видеть остаток";
            HeroRight.Text = "";
            HeroBadge.Text = "USD";
            RunwayText.Text = "—";
            RunwayHint.Text = "нужна сумма пополнения";
        }

        // График
        var last30 = Enumerable.Range(0, 30).Select(i => today.AddDays(i - 29))
            .Select(d => new BarPoint(d, Day(d))).ToList();
        Chart.SetData(last30);
        ChartTotal.Text = "всего " + Money(last30.Sum(p => p.Value));

        // Модели (этот месяц)
        var models = monthDays.SelectMany(d => d.ByItem)
            .GroupBy(kv => kv.Key)
            .Select(g => (Name: g.Key, Usd: g.Sum(kv => kv.Value)))
            .Where(m => m.Usd > 0.004m)
            .OrderByDescending(m => m.Usd)
            .ToList();
        if (models.Count > 7)
        {
            var rest = models.Skip(6).Sum(m => m.Usd);
            models = models.Take(6).Append(("Остальное", rest)).ToList();
        }
        var top = models.Count > 0 ? models.Max(m => m.Usd) : 1m;
        ModelsList.ItemsSource = models.Select((m, i) => new ModelRow(
            m.Name,
            Money(m.Usd),
            month > 0 ? $"{m.Usd / month * 100m:0}%" : "",
            (double)(m.Usd / top),
            Frozen(new SolidColorBrush(Palette[Math.Min(i, Palette.Length - 1)])))).ToList();
        ModelsEmpty.Visibility = models.Count == 0 ? Visibility.Visible : Visibility.Collapsed;

        // Трей
        var tip = remaining.HasValue
            ? $"Claude: осталось {Money(remaining.Value)}\nСегодня {Money(todaySpend)} · месяц {Money(month)}"
            : $"Claude: месяц {Money(month)}\nСегодня {Money(todaySpend)}";
        BalanceChanged?.Invoke(tip);
    }

    private void RenderDemo()
    {
        var today = DateOnly.FromDateTime(DateTime.UtcNow);
        var monthStart = new DateOnly(today.Year, today.Month, 1);
        _settings = new AppSettings { TopUpUsd = 100m, TopUpDate = monthStart.ToDateTime(TimeOnly.MinValue), LowAlertEnabled = false };
        var rnd = new Random(42);
        var days = Enumerable.Range(0, 45).Select(i => today.AddDays(i - 44)).Select(d =>
        {
            var weekend = d.DayOfWeek is DayOfWeek.Saturday or DayOfWeek.Sunday;
            var baseUsd = weekend ? 0.6m : 2.4m;
            var total = Math.Round(baseUsd + (decimal)rnd.NextDouble() * 2.2m, 2);
            if (d == today) total = 1.37m;
            var items = new Dictionary<string, decimal>
            {
                ["Opus 5.5"] = Math.Round(total * 0.52m, 2),
                ["Sonnet 5.5"] = Math.Round(total * 0.31m, 2),
                ["Haiku 5.5"] = Math.Round(total * 0.11m, 2),
                ["Веб-поиск"] = Math.Round(total * 0.06m, 2),
            };
            return new DailyCost(d, items.Values.Sum(), items);
        }).ToList();
        OnboardingCard.Visibility = Visibility.Collapsed;
        Render(days, today);
        FooterText.Text = $"Демо-режим · {DateTime.Now:HH:mm}";
    }

    private void CheckLowBalance(decimal remaining)
    {
        var low = remaining <= _settings.LowThresholdUsd;
        if (low && _settings.LowAlertEnabled && !_settings.LowAlertShown)
        {
            LowBalance?.Invoke("Мало средств на Claude API",
                $"Осталось {Money(remaining)} (порог {Money(_settings.LowThresholdUsd)}). Пора пополнить счёт.");
            _settings.LowAlertShown = true;
            SettingsStore.Save(_settings);
        }
        else if (!low && _settings.LowAlertShown)
        {
            _settings.LowAlertShown = false;
            SettingsStore.Save(_settings);
        }
    }

    private void ShowEmptyState()
    {
        HeroLabel.Text = "Осталось на счёте";
        HeroAmount.Text = "—";
        HeroBarHost.Visibility = Visibility.Collapsed;
        Chart.SetData(Enumerable.Range(0, 30)
            .Select(i => new BarPoint(DateOnly.FromDateTime(DateTime.UtcNow).AddDays(i - 29), 0m)).ToList());
    }

    // ───────────────────────── Анимации и формат ─────────────────────────

    private static string Money(decimal v) =>
        (v < 0 ? "−$" : "$") + Math.Abs(v).ToString(Math.Abs(v) >= 1000 ? "N0" : "N2", Ru);

    private static Brush Frozen(SolidColorBrush b) { b.Freeze(); return b; }

    private void SetHeroFraction(double f)
    {
        _heroFraction = f;
        var anim = new DoubleAnimation(HeroBarHost.ActualWidth * f, TimeSpan.FromMilliseconds(700))
        {
            EasingFunction = new CubicEase { EasingMode = EasingMode.EaseOut },
        };
        HeroBarFill.BeginAnimation(WidthProperty, anim);
    }

    /// <summary>Плавный «отсчёт» суммы от прошлого значения к новому.</summary>
    private static void AnimateMoney(System.Windows.Controls.TextBlock target, decimal to)
    {
        var from = target.Tag is decimal d ? d : 0m;
        target.Tag = to;
        if (from == to) { target.Text = Money(to); return; }

        var sw = Stopwatch.StartNew();
        const double ms = 650;
        EventHandler? handler = null;
        handler = (_, _) =>
        {
            var t = Math.Min(1, sw.ElapsedMilliseconds / ms);
            var eased = 1 - Math.Pow(1 - t, 3);
            target.Text = Money(from + (to - from) * (decimal)eased);
            if (t >= 1) CompositionTarget.Rendering -= handler;
        };
        CompositionTarget.Rendering += handler;
    }

    // ───────────────────────── Настройки ─────────────────────────

    public void OpenSettings()
    {
        _settings = SettingsStore.Load();
        KeyBox.Password = "";
        UpdateKeyStatus();
        TopUpBox.Value = _settings.TopUpUsd > 0 ? (double)_settings.TopUpUsd : null;
        TopUpDatePicker.SelectedDate = _settings.TopUpDate?.Date ?? new DateTime(DateTime.Today.Year, DateTime.Today.Month, 1);
        ThresholdBox.Value = (double)_settings.LowThresholdUsd;
        AlertToggle.IsChecked = _settings.LowAlertEnabled;
        IntervalBox.SelectedItem = IntervalBox.Items.Cast<ComboBoxItem>()
            .FirstOrDefault(i => (string)i.Tag == _settings.RefreshMinutes.ToString()) ?? IntervalBox.Items[1];
        ThemeBox.SelectedIndex = (int)_settings.Theme;
        AutostartToggle.IsChecked = Autostart.IsEnabled;

        SwitchView(SettingsView, DashboardView);
    }

    private void ShowDashboard() => SwitchView(DashboardView, SettingsView);

    private static void SwitchView(FrameworkElement show, FrameworkElement hide)
    {
        hide.Visibility = Visibility.Collapsed;
        show.Opacity = 0;
        show.RenderTransform = new TranslateTransform(0, 12);
        show.Visibility = Visibility.Visible;
        var dur = TimeSpan.FromMilliseconds(220);
        var ease = new CubicEase { EasingMode = EasingMode.EaseOut };
        show.BeginAnimation(OpacityProperty, new DoubleAnimation(0, 1, dur) { EasingFunction = ease });
        show.RenderTransform.BeginAnimation(TranslateTransform.YProperty, new DoubleAnimation(12, 0, dur) { EasingFunction = ease });
    }

    private void UpdateKeyStatus()
    {
        var (key, src) = KeyProvider.Resolve();
        KeyStatus.Text = src switch
        {
            KeySource.Stored => $"✓ Сохранён в Windows: {KeyProvider.Mask(key!)}",
            KeySource.EnvAdmin => $"✓ Берётся из переменной {KeyProvider.EnvName}: {KeyProvider.Mask(key!)}",
            KeySource.EnvApi => $"✓ Берётся из ANTHROPIC_API_KEY (это admin-ключ): {KeyProvider.Mask(key!)}",
            _ => "Ключ не задан. Вставьте Admin-ключ выше или задайте переменную ANTHROPIC_ADMIN_KEY.",
        };
        ForgetKeyButton.Visibility = src == KeySource.Stored ? Visibility.Visible : Visibility.Collapsed;
    }

    private void Refresh_Click(object sender, RoutedEventArgs e) => _ = RefreshAsync();
    private void OpenSettings_Click(object sender, RoutedEventArgs e) => OpenSettings();
    private void CloseSettings_Click(object sender, RoutedEventArgs e) => ShowDashboard();

    private void OpenConsole_Click(object sender, RoutedEventArgs e)
    {
        try { Process.Start(new ProcessStartInfo("https://platform.claude.com/settings/admin-keys") { UseShellExecute = true }); }
        catch { /* нет браузера */ }
    }

    private async void TestKey_Click(object sender, RoutedEventArgs e)
    {
        var key = KeyBox.Password?.Trim();
        if (string.IsNullOrEmpty(key)) key = KeyProvider.Resolve().Key;
        if (string.IsNullOrEmpty(key)) { KeyStatus.Text = "Сначала вставьте ключ."; return; }

        TestKeyButton.IsEnabled = false;
        KeyStatus.Text = "Проверяю…";
        try
        {
            var today = DateOnly.FromDateTime(DateTime.UtcNow);
            var d = await _client.GetDailyCostsAsync(key, today, today);
            KeyStatus.Text = $"✓ Ключ работает. Сегодня потрачено {Money(d.Sum(x => x.Usd))}.";
        }
        catch (Exception ex)
        {
            KeyStatus.Text = "✗ " + ex.Message;
        }
        finally { TestKeyButton.IsEnabled = true; }
    }

    private void ForgetKey_Click(object sender, RoutedEventArgs e)
    {
        CredentialStore.Delete();
        UpdateKeyStatus();
    }

    private async void SaveSettings_Click(object sender, RoutedEventArgs e)
    {
        var key = KeyBox.Password?.Trim();
        if (!string.IsNullOrEmpty(key))
        {
            if (!key.StartsWith("sk-ant-", StringComparison.Ordinal))
            {
                KeyStatus.Text = "✗ Это не похоже на ключ Anthropic (должен начинаться с sk-ant-admin…).";
                return;
            }
            try { CredentialStore.Write(key); }
            catch (Exception ex) { KeyStatus.Text = "✗ " + ex.Message; return; }
        }

        _settings.TopUpUsd = (decimal)Math.Max(0, TopUpBox.Value ?? 0);
        _settings.TopUpDate = TopUpDatePicker.SelectedDate?.Date;
        _settings.LowThresholdUsd = (decimal)Math.Max(0, ThresholdBox.Value ?? 0);
        _settings.LowAlertEnabled = AlertToggle.IsChecked == true;
        _settings.LowAlertShown = false;
        if (IntervalBox.SelectedItem is ComboBoxItem { Tag: string tag } && int.TryParse(tag, out var mins))
            _settings.RefreshMinutes = mins;
        _settings.Theme = (ThemeMode)Math.Max(0, ThemeBox.SelectedIndex);
        SettingsStore.Save(_settings);

        try { Autostart.Set(AutostartToggle.IsChecked == true); } catch { /* реестр недоступен */ }

        ApplyTheme(_settings.Theme);
        _timer.Interval = TimeSpan.FromMinutes(_settings.RefreshMinutes);
        ShowDashboard();
        await RefreshAsync();
    }

    // ───────────────────────── Тема ─────────────────────────

    private void ApplyTheme(ThemeMode mode)
    {
        if (IsLoaded)
        {
            try { SystemThemeWatcher.UnWatch(this); } catch (InvalidOperationException) { /* не отслеживалось */ }
        }
        var theme = mode switch
        {
            ThemeMode.Dark => ApplicationTheme.Dark,
            ThemeMode.Light => ApplicationTheme.Light,
            _ => ApplicationThemeManager.GetSystemTheme() == SystemTheme.Light ? ApplicationTheme.Light : ApplicationTheme.Dark,
        };
        ApplicationThemeManager.Apply(theme, WindowBackdropType.Mica, true);
        if (mode == ThemeMode.System)
        {
            if (IsLoaded) { try { SystemThemeWatcher.Watch(this, WindowBackdropType.Mica, true); } catch (InvalidOperationException) { } }
            else Loaded += WatchOnce;
        }
        Chart.InvalidateVisual();
    }

    private void WatchOnce(object sender, RoutedEventArgs e)
    {
        Loaded -= WatchOnce;
        if (_settings.Theme == ThemeMode.System)
            SystemThemeWatcher.Watch(this, WindowBackdropType.Mica, true);
    }
}
