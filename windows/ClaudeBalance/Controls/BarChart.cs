using System;
using System.Collections.Generic;
using System.Globalization;
using System.Linq;
using System.Windows;
using System.Windows.Input;
using System.Windows.Media;
using System.Windows.Media.Animation;

namespace ClaudeBalance.Controls;

public sealed record BarPoint(DateOnly Day, decimal Value);

/// <summary>Столбчатый график расходов по дням: скруглённые столбцы, анимация роста, подсказка по наведению.</summary>
public sealed class BarChart : FrameworkElement
{
    private static readonly CultureInfo Ru = CultureInfo.GetCultureInfo("ru-RU");
    private IReadOnlyList<BarPoint> _points = Array.Empty<BarPoint>();
    private int _hover = -1;

    public static readonly DependencyProperty ProgressProperty = DependencyProperty.Register(
        nameof(Progress), typeof(double), typeof(BarChart),
        new FrameworkPropertyMetadata(1.0, FrameworkPropertyMetadataOptions.AffectsRender));

    public double Progress
    {
        get => (double)GetValue(ProgressProperty);
        set => SetValue(ProgressProperty, value);
    }

    public Color AccentColor { get; set; } = Color.FromRgb(0xD9, 0x77, 0x57);

    public BarChart()
    {
        Cursor = Cursors.Arrow;
        ClipToBounds = false;
    }

    public void SetData(IReadOnlyList<BarPoint> points)
    {
        _points = points;
        _hover = -1;
        var anim = new DoubleAnimation(0, 1, TimeSpan.FromMilliseconds(650))
        {
            EasingFunction = new CubicEase { EasingMode = EasingMode.EaseOut },
        };
        BeginAnimation(ProgressProperty, anim);
    }

    private const double LabelH = 18;
    private const double TopPad = 38;

    private Rect PlotRect => new(0, TopPad, Math.Max(0, ActualWidth), Math.Max(0, ActualHeight - TopPad - LabelH));

    protected override void OnMouseMove(MouseEventArgs e)
    {
        base.OnMouseMove(e);
        if (_points.Count == 0) return;
        var x = e.GetPosition(this).X;
        var slot = ActualWidth / _points.Count;
        var idx = Math.Clamp((int)(x / slot), 0, _points.Count - 1);
        if (idx != _hover) { _hover = idx; InvalidateVisual(); }
    }

    protected override void OnMouseLeave(MouseEventArgs e)
    {
        base.OnMouseLeave(e);
        _hover = -1;
        InvalidateVisual();
    }

    private Brush Res(string key, Brush fallback) => TryFindResource(key) as Brush ?? fallback;

    protected override void OnRender(DrawingContext dc)
    {
        // Прозрачный фон, чтобы ловить мышь по всей площади
        dc.DrawRectangle(Brushes.Transparent, null, new Rect(0, 0, ActualWidth, ActualHeight));
        if (_points.Count == 0 || ActualWidth < 10) return;

        var dpi = VisualTreeHelper.GetDpi(this).PixelsPerDip;
        var textSecondary = Res("TextFillColorTertiaryBrush", Brushes.Gray);
        var textPrimary = Res("TextFillColorPrimaryBrush", Brushes.White);
        var gridPen = new Pen(Res("ControlStrokeColorDefaultBrush", new SolidColorBrush(Color.FromArgb(40, 128, 128, 128))), 1) { DashStyle = new DashStyle(new double[] { 3, 4 }, 0) };
        var font = new Typeface(new FontFamily("Segoe UI Variable Text, Segoe UI"), FontStyles.Normal, FontWeights.Normal, FontStretches.Normal);
        var fontBold = new Typeface(new FontFamily("Segoe UI Variable Text, Segoe UI"), FontStyles.Normal, FontWeights.SemiBold, FontStretches.Normal);

        var plot = PlotRect;
        var max = (double)_points.Max(p => p.Value);
        var niceMax = NiceCeiling(max <= 0 ? 1 : max);

        // Сетка: верхняя и средняя линия с подписями
        foreach (var frac in new[] { 1.0, 0.5 })
        {
            var y = plot.Bottom - plot.Height * frac;
            dc.DrawLine(gridPen, new Point(0, y), new Point(ActualWidth, y));
            var label = Text("$" + (niceMax * frac).ToString(niceMax * frac < 10 ? "0.##" : "0", Ru), font, 10, textSecondary, dpi);
            dc.DrawText(label, new Point(ActualWidth - label.Width, y - label.Height - 1));
        }

        var slot = ActualWidth / _points.Count;
        var barW = Math.Max(2, Math.Min(18, slot * 0.62));
        var accent = AccentColor;
        var grad = new LinearGradientBrush(
            Color.FromArgb(255, accent.R, accent.G, accent.B),
            Color.FromArgb(150, accent.R, accent.G, accent.B), 90);
        var dim = new SolidColorBrush(Color.FromArgb(70, accent.R, accent.G, accent.B));
        var empty = new SolidColorBrush(Color.FromArgb(36, 128, 128, 128));

        for (int i = 0; i < _points.Count; i++)
        {
            var v = (double)_points[i].Value;
            var h = v <= 0 ? 3 : Math.Max(4, plot.Height * (v / niceMax) * Progress);
            var x = i * slot + (slot - barW) / 2;
            var rect = new Rect(x, plot.Bottom - h, barW, h);
            Brush fill = v <= 0 ? empty : (_hover >= 0 && _hover != i ? dim : grad);
            dc.DrawRoundedRectangle(fill, null, rect, Math.Min(4, barW / 2), Math.Min(4, barW / 2));
        }

        // Подписи дат: первая, середина, последняя
        var idxs = new[] { 0, _points.Count / 2, _points.Count - 1 }.Distinct();
        foreach (var i in idxs)
        {
            var t = Text(_points[i].Day.ToString("d MMM", Ru), font, 10, textSecondary, dpi);
            var cx = i * slot + slot / 2 - t.Width / 2;
            cx = Math.Clamp(cx, 0, ActualWidth - t.Width);
            dc.DrawText(t, new Point(cx, ActualHeight - t.Height));
        }

        // Подсказка
        if (_hover >= 0 && _hover < _points.Count)
        {
            var p = _points[_hover];
            var t1 = Text("$" + p.Value.ToString("0.00", Ru), fontBold, 12, textPrimary, dpi);
            var t2 = Text(p.Day.ToString("d MMMM, ddd", Ru), font, 10, textSecondary, dpi);
            var w = Math.Max(t1.Width, t2.Width) + 16;
            var hgt = t1.Height + t2.Height + 8;
            var cx = _hover * slot + slot / 2;
            var bx = Math.Clamp(cx - w / 2, 0, ActualWidth - w);
            var box = new Rect(bx, 0, w, hgt);
            var bg = Res("SolidBackgroundFillColorTertiaryBrush", Brushes.Black);
            dc.DrawRoundedRectangle(bg, new Pen(Res("CardStrokeColorDefaultBrush", Brushes.Gray), 1), box, 6, 6);
            dc.DrawText(t1, new Point(bx + 8, 3));
            dc.DrawText(t2, new Point(bx + 8, 3 + t1.Height));
        }
    }

    private static FormattedText Text(string s, Typeface tf, double size, Brush brush, double dpi) =>
        new(s, Ru, FlowDirection.LeftToRight, tf, size, brush, dpi);

    private static double NiceCeiling(double v)
    {
        var exp = Math.Pow(10, Math.Floor(Math.Log10(v)));
        var f = v / exp;
        var nice = f <= 1 ? 1 : f <= 2 ? 2 : f <= 2.5 ? 2.5 : f <= 5 ? 5 : 10;
        return nice * exp;
    }
}
