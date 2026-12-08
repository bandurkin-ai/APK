using System;
using System.IO;
using System.Text.Json;
using Microsoft.Win32;

namespace ClaudeBalance.Services;

public enum ThemeMode { System, Dark, Light }

public sealed class AppSettings
{
    /// <summary>Сколько внесено на счёт, $. 0 — не задано.</summary>
    public decimal TopUpUsd { get; set; }
    /// <summary>С какой даты (UTC) считать расходы против пополнения.</summary>
    public DateTime? TopUpDate { get; set; }
    public decimal LowThresholdUsd { get; set; } = 5m;
    public bool LowAlertEnabled { get; set; } = true;
    public int RefreshMinutes { get; set; } = 15;
    public ThemeMode Theme { get; set; } = ThemeMode.System;
    public bool LowAlertShown { get; set; }
}

public static class SettingsStore
{
    private static readonly string Dir = Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData), "ClaudeBalance");
    private static readonly string FilePath = Path.Combine(Dir, "settings.json");
    private static readonly JsonSerializerOptions Opts = new() { WriteIndented = true };

    public static AppSettings Load()
    {
        try
        {
            if (File.Exists(FilePath))
                return JsonSerializer.Deserialize<AppSettings>(File.ReadAllText(FilePath), Opts) ?? new AppSettings();
        }
        catch { /* битый файл — начинаем с нуля */ }
        return new AppSettings();
    }

    public static void Save(AppSettings s)
    {
        Directory.CreateDirectory(Dir);
        File.WriteAllText(FilePath, JsonSerializer.Serialize(s, Opts));
    }
}

/// <summary>Автозапуск через HKCU\...\Run.</summary>
public static class Autostart
{
    private const string RunKey = @"Software\Microsoft\Windows\CurrentVersion\Run";
    private const string Name = "ClaudeBalance";

    public static bool IsEnabled
    {
        get
        {
            using var k = Registry.CurrentUser.OpenSubKey(RunKey);
            return k?.GetValue(Name) is string;
        }
    }

    public static void Set(bool enabled)
    {
        using var k = Registry.CurrentUser.CreateSubKey(RunKey);
        if (enabled && Environment.ProcessPath is { } exe)
            k.SetValue(Name, $"\"{exe}\" --tray");
        else
            k.DeleteValue(Name, false);
    }
}
