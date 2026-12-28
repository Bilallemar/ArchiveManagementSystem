import { toGregorian, daysInHijriMonth } from "./hijriCalendar";

// Hijri calendar quarters:
// Q1: محرم - ربیع الاول (months 1-3)
// Q2: ربیع الثانی - جمادی الاخر (months 4-6)
// Q3: رجب - رمضان (months 7-9)
// Q4: شوال - ذوالحجه (months 10-12)
const QUARTER_MONTHS = {
  1: { startMonth: 1, endMonth: 3 },
  2: { startMonth: 4, endMonth: 6 },
  3: { startMonth: 7, endMonth: 9 },
  4: { startMonth: 10, endMonth: 12 },
};

const QUARTER_LABELS_PS = {
  1: "لومړۍ ربع",
  2: "دویمه ربع",
  3: "دریمه ربع",
  4: "څلورمه ربع",
};

function pad(n) {
  return String(n).padStart(2, "0");
}

function toIsoString(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

/**
 * Returns { dateFrom, dateTo } as Gregorian "YYYY-MM-DD" strings for a
 * given HIJRI year + quarter (1-4). The Hijri quarter boundaries are
 * converted to Gregorian here because the database stores plain
 * Gregorian LocalDate values — Hijri is a display/input concern only.
 * Use for Archive report (date-range based).
 */
export function getQuarterDateRange(hijriYear, quarter) {
  const { startMonth, endMonth } = QUARTER_MONTHS[quarter];
  const dateFrom = toIsoString(toGregorian(hijriYear, startMonth, 1));
  const lastDay = daysInHijriMonth(hijriYear, endMonth);
  const dateTo = toIsoString(toGregorian(hijriYear, endMonth, lastDay));
  return { dateFrom, dateTo };
}

/**
 * Returns { monthFrom, monthTo } (1-12, Hijri months) for a given quarter.
 * Use for Makhzan/Hifziya reports (year + month-range based).
 */
export function getQuarterMonthRange(quarter) {
  const { startMonth, endMonth } = QUARTER_MONTHS[quarter];
  return { monthFrom: startMonth, monthTo: endMonth };
}

/**
 * Human-readable Pashto label for the selected Hijri quarter/year,
 * e.g. "دویمه ربع د ١٤٤٨ کال"
 */
export function getQuarterLabel(hijriYear, quarter) {
  return `${QUARTER_LABELS_PS[quarter]} د ${hijriYear} کال`;
}

export const QUARTER_OPTIONS = [
  { value: 1, label: "ربع اول (محرم-ربع الاول)" },
  { value: 2, label: "ربع دوم (ربع الثانی-جمادالاخر)" },
  { value: 3, label: "ربع سوم (رجب -رمضان)" },
  { value: 4, label: "ربع چلورم (شوال-ذولحجه)" },
];