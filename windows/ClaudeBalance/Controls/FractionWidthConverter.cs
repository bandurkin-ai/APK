using System;
using System.Globalization;
using System.Windows.Data;

namespace ClaudeBalance.Controls;

/// <summary>[доля 0..1, ширина контейнера] → ширина полосы.</summary>
public sealed class FractionWidthConverter : IMultiValueConverter
{
    public static readonly FractionWidthConverter Instance = new();

    public object Convert(object[] values, Type targetType, object parameter, CultureInfo culture)
    {
        if (values.Length < 2 || values[0] is not double f || values[1] is not double w) return 0d;
        return Math.Max(0, Math.Min(1, f)) * Math.Max(0, w);
    }

    public object[] ConvertBack(object value, Type[] targetTypes, object parameter, CultureInfo culture) =>
        throw new NotSupportedException();
}
