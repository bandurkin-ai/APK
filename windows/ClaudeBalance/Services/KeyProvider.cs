using System;

namespace ClaudeBalance.Services;

public enum KeySource { None, Stored, EnvAdmin, EnvApi }

/// <summary>Где взять ключ: сохранённый в Windows → ANTHROPIC_ADMIN_KEY → ANTHROPIC_API_KEY (если это admin-ключ).</summary>
public static class KeyProvider
{
    public const string EnvName = "ANTHROPIC_ADMIN_KEY";

    public static (string? Key, KeySource Source) Resolve()
    {
        var stored = CredentialStore.Read();
        if (!string.IsNullOrWhiteSpace(stored)) return (stored.Trim(), KeySource.Stored);

        var env = Env(EnvName);
        if (!string.IsNullOrWhiteSpace(env)) return (env!.Trim(), KeySource.EnvAdmin);

        var api = Env("ANTHROPIC_API_KEY");
        if (!string.IsNullOrWhiteSpace(api) && api!.Trim().StartsWith("sk-ant-admin", StringComparison.Ordinal))
            return (api.Trim(), KeySource.EnvApi);

        return (null, KeySource.None);
    }

    /// <summary>Читает переменную из процесса, затем из пользователя и машины (на случай, если её задали после входа).</summary>
    public static string? Env(string name) =>
        Environment.GetEnvironmentVariable(name)
        ?? Environment.GetEnvironmentVariable(name, EnvironmentVariableTarget.User)
        ?? Environment.GetEnvironmentVariable(name, EnvironmentVariableTarget.Machine);

    public static string Mask(string key) =>
        key.Length <= 18 ? "••••" : key[..14] + "…" + key[^4..];
}
