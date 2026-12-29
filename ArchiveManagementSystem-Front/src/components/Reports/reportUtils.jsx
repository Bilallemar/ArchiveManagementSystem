import toast from "react-hot-toast";
import api from "../../services/api";
import { toHijri } from "../../utils/hijriCalendar";

// Language of the Excel file: Dari or Pashto
export const reportLanguage = (i18n) =>
  i18n.language?.startsWith("fa") ? "fa" : "ps";

export const downloadExcel = async (url, params, fileName, texts) => {
  try {
    const response = await api.get(url, { params, responseType: "blob" });
    const href = window.URL.createObjectURL(response.data);
    const link = document.createElement("a");
    link.href = href;
    link.download = fileName;
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.URL.revokeObjectURL(href);
    toast.success(texts.downloadSuccess);
  } catch (error) {
    console.error("Report download error:", error);
    toast.error(texts.downloadError);
  }
};

// ["Kabul", "Kabul", "Herat"] -> { Kabul: 2, Herat: 1 }
export const countBy = (names) =>
  names.reduce((counts, name) => {
    const key = name?.trim() || "";
    counts[key] = (counts[key] || 0) + 1;
    return counts;
  }, {});

// The biggest groups first; the rest are added up as "other"
export const topItems = (counts, texts, limit = 7) => {
  const items = Object.entries(counts || {})
    .map(([name, value]) => ({ label: name || texts.unknown, value }))
    .sort((a, b) => b.value - a.value);
  if (items.length <= limit + 1) return items;
  const rest = items.slice(limit).reduce((sum, item) => sum + item.value, 0);
  return [...items.slice(0, limit), { label: texts.other, value: rest }];
};

const hijriMonthIndex = (isoDate) => {
  const [y, m, d] = isoDate.split("-").map(Number);
  const hijri = toHijri(new Date(y, m - 1, d));
  return hijri.year * 12 + hijri.month - 1;
};

/**
 * Turns counts per day into Hijri months for the chart.
 * Longer periods than 18 months are shown per year.
 * series: [{ byDate: { "2026-12-29": 4 } }]
 */
export const groupByHijriPeriod = (series, range, monthNames) => {
  const days = series.flatMap((s) => Object.keys(s.byDate || {})).sort();
  const start = range.dateFrom || days[0];
  const end = range.dateTo || days[days.length - 1];
  if (!start || !end) return { labels: [], values: series.map(() => []) };

  const first = hijriMonthIndex(start);
  const last = hijriMonthIndex(end);
  const yearly = last - first + 1 > 18;
  const toBucket = (monthIndex) =>
    yearly ? Math.floor(monthIndex / 12) : monthIndex;
  const offset = toBucket(first);
  const size = toBucket(last) - offset + 1;
  const severalYears = Math.floor(first / 12) !== Math.floor(last / 12);

  const labels = Array.from({ length: size }, (_, i) => {
    if (yearly) return String(offset + i);
    const index = offset + i;
    const name = monthNames[index % 12];
    return severalYears ? `${name} ${Math.floor(index / 12)}` : name;
  });
  const values = series.map((s) => {
    const buckets = new Array(size).fill(0);
    Object.entries(s.byDate || {}).forEach(([day, count]) => {
      const i = toBucket(hijriMonthIndex(day)) - offset;
      if (i >= 0 && i < size) buckets[i] += count;
    });
    return buckets;
  });
  return { labels, values, yearly };
};
