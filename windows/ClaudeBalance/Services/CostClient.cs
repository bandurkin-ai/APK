using System;
using System.Collections.Generic;
using System.Globalization;
using System.Linq;
using System.Net;
using System.Net.Http;
using System.Text.Json;
using System.Text.RegularExpressions;
using System.Threading;
using System.Threading.Tasks;

namespace ClaudeBalance.Services;

/// <summary>Расходы за один день (UTC), в долларах, с разбивкой по моделям/статьям.</summary>
public sealed record DailyCost(DateOnly Day, decimal Usd, IReadOnlyDictionary<string, decimal> ByItem);

public sealed class ApiException : Exception
{
    public ApiException(string message) : base(message) { }
}

/// <summary>
/// Клиент Admin API Anthropic: GET /v1/organizations/cost_report.
/// Суммы приходят в центах (десятичная строка), бакеты по суткам UTC.
/// </summary>
public sealed class CostClient
{
    private static readonly HttpClient Http = new()
    {
        BaseAddress = new Uri("https://api.anthropic.com/"),
        Timeout = TimeSpan.FromSeconds(30),
    };

    public async Task<List<DailyCost>> GetDailyCostsAsync(string adminKey, DateOnly fromUtc, DateOnly toUtcInclusive, CancellationToken ct = default)
    {
        var days = new SortedDictionary<DateOnly, Dictionary<string, decimal>>();
        for (var d = fromUtc; d <= toUtcInclusive; d = d.AddDays(1))
            days[d] = new Dictionary<string, decimal>();

        string start = fromUtc.ToString("yyyy-MM-dd", CultureInfo.InvariantCulture) + "T00:00:00Z";
        string end = toUtcInclusive.AddDays(1).ToString("yyyy-MM-dd", CultureInfo.InvariantCulture) + "T00:00:00Z";
        string? page = null;
        int guard = 0;

        do
        {
            var url = $"v1/organizations/cost_report?starting_at={Uri.EscapeDataString(start)}&ending_at={Uri.EscapeDataString(end)}" +
                      "&bucket_width=1d&limit=31&group_by%5B%5D=description";
            if (page != null) url += "&page=" + Uri.EscapeDataString(page);

            using var req = new HttpRequestMessage(HttpMethod.Get, url);
            req.Headers.Add("x-api-key", adminKey);
            req.Headers.Add("anthropic-version", "2023-06-01");
            req.Headers.UserAgent.ParseAdd("ClaudeBalance/1.0");

            using var resp = await Http.SendAsync(req, ct).ConfigureAwait(false);
            var body = await resp.Content.ReadAsStringAsync(ct).ConfigureAwait(false);
            if (!resp.IsSuccessStatusCode)
                throw new ApiException(DescribeError(resp.StatusCode, body));

            using var doc = JsonDocument.Parse(body);
            var root = doc.RootElement;
            foreach (var bucket in root.GetProperty("data").EnumerateArray())
            {
                var startsAt = DateTimeOffset.Parse(bucket.GetProperty("starting_at").GetString()!, CultureInfo.InvariantCulture).UtcDateTime;
                var day = DateOnly.FromDateTime(startsAt);
                if (!days.TryGetValue(day, out var items))
                    days[day] = items = new Dictionary<string, decimal>();

                foreach (var r in bucket.GetProperty("results").EnumerateArray())
                {
                    var amountStr = r.TryGetProperty("amount", out var a) ? a.GetString() : null;
                    if (!decimal.TryParse(amountStr, NumberStyles.Float, CultureInfo.InvariantCulture, out var cents)) continue;
                    var usd = cents / 100m;
                    var key = ItemName(r);
                    items[key] = items.GetValueOrDefault(key) + usd;
                }
            }

            bool hasMore = root.TryGetProperty("has_more", out var hm) && hm.ValueKind == JsonValueKind.True;
            page = hasMore && root.TryGetProperty("next_page", out var np) && np.ValueKind == JsonValueKind.String ? np.GetString() : null;
        } while (page != null && ++guard < 50);

        return days.Select(kv => new DailyCost(kv.Key, kv.Value.Values.Sum(), kv.Value)).ToList();
    }

    private static string ItemName(JsonElement r)
    {
        string? Str(string name) => r.TryGetProperty(name, out var v) && v.ValueKind == JsonValueKind.String ? v.GetString() : null;

        var model = Str("model");
        if (!string.IsNullOrWhiteSpace(model)) return PrettyModel(model!);

        return Str("cost_type") switch
        {
            "web_search" => "Веб-поиск",
            "code_execution" => "Выполнение кода",
            "session_usage" => "Сессии агентов",
            _ => Str("description") is { Length: > 0 } d ? d : "Прочее",
        };
    }

    /// <summary>claude-opus-5-5 → «Opus 5.5», claude-3-5-sonnet-20241022 → «Sonnet 3.5».</summary>
    public static string PrettyModel(string id)
    {
        var s = Regex.Replace(id.ToLowerInvariant(), @"-\d{8}$", "");
        if (s.StartsWith("claude-")) s = s[7..];
        var parts = s.Split('-', StringSplitOptions.RemoveEmptyEntries);
        var words = parts.Where(p => !p.All(char.IsDigit)).ToList();
        var nums = parts.Where(p => p.All(char.IsDigit)).ToList();
        if (words.Count == 0) return id;
        var name = string.Join(" ", words.Select(w => char.ToUpperInvariant(w[0]) + w[1..]));
        return nums.Count > 0 ? $"{name} {string.Join(".", nums)}" : name;
    }

    private static string DescribeError(HttpStatusCode code, string body)
    {
        string? apiMsg = null;
        try
        {
            using var doc = JsonDocument.Parse(body);
            if (doc.RootElement.TryGetProperty("error", out var e) && e.TryGetProperty("message", out var m))
                apiMsg = m.GetString();
        }
        catch { /* не JSON */ }

        var hint = code switch
        {
            HttpStatusCode.Unauthorized => "Ключ не принят. Нужен Admin-ключ вида sk-ant-admin…",
            HttpStatusCode.Forbidden => "Нет доступа. Отчёты о расходах доступны только Admin-ключу организации.",
            HttpStatusCode.NotFound => "Метод не найден. Проверьте, что используется Admin-ключ (sk-ant-admin…).",
            (HttpStatusCode)429 => "Слишком много запросов. Повторю позже.",
            _ when (int)code >= 500 => "Сервер Anthropic временно недоступен.",
            _ => $"Ошибка API ({(int)code}).",
        };
        return apiMsg is { Length: > 0 } ? $"{hint}\n{apiMsg}" : hint;
    }
}
