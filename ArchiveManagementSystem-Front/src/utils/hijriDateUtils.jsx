// src/utils/hijriDateUtils.js
import {
  toHijri,
  toGregorian,
  daysInHijriMonth,
  HIJRI_MONTH_NAMES_PS,
} from "./hijriCalendar";

export const HIJRI_MONTHS = HIJRI_MONTH_NAMES_PS;

// ---- internal helpers ----

/**
 * Parses a Gregorian input (Date object, "YYYY-MM-DD" string, or any
 * string Date() can parse) into a local JS Date, avoiding the classic
 * UTC-midnight timezone shift that plain `new Date("YYYY-MM-DD")` causes.
 */
function toDateObject(input) {
  if (!input) return null;
  if (input instanceof Date) return isNaN(input.getTime()) ? null : input;
  if (typeof input === "string") {
    const isoMatch = input.match(/^(\d{4})-(\d{2})-(\d{2})/);
    if (isoMatch) {
      const [, y, m, d] = isoMatch;
      return new Date(Number(y), Number(m) - 1, Number(d));
    }
    const parsed = new Date(input);
    if (!isNaN(parsed.getTime())) return parsed;
  }
  return null;
}

/** Parses "Y/M/D" (Hijri) into { year, month, day }, or null if malformed. */
function parseHijriString(hijriDate) {
  if (!hijriDate || typeof hijriDate !== "string") return null;
  const match = hijriDate.trim().match(/^(\d{1,4})\/(\d{1,2})\/(\d{1,2})$/);
  if (!match) return null;
  const year = Number(match[1]);
  const month = Number(match[2]);
  const day = Number(match[3]);
  if (month < 1 || month > 12 || day < 1) return null;
  return { year, month, day };
}

function pad2(n) {
  return String(n).padStart(2, "0");
}

// ---- public API (same exports/signatures as before) ----

/**
 * Convert Gregorian date to Hijri Qamari, e.g. "1448/1/1"
 */
export const convertGregorianToHijri = (gregorianDate) => {
  const date = toDateObject(gregorianDate);
  if (!date) return "";
  const h = toHijri(date);
  return `${h.year}/${h.month}/${h.day}`;
};

/**
 * Convert Hijri Qamari date ("Y/M/D") to Gregorian "YYYY-MM-DD"
 */
export const convertHijriToGregorian = (hijriDate) => {
  const parsed = parseHijriString(hijriDate);
  if (!parsed) return "";
  const g = toGregorian(parsed.year, parsed.month, parsed.day);
  return `${g.getFullYear()}-${pad2(g.getMonth() + 1)}-${pad2(g.getDate())}`;
};

/**
 * Format a Gregorian date for display as Hijri, e.g. "1448/1/1".
 * (Previously used the browser's built-in Islamic calendar via
 * toLocaleDateString, which is yet another independent calendar source
 * and could disagree with the rest of the system — now uses the same
 * shared conversion as everything else, guaranteeing consistency.)
 */
export const formatHijriDateForDisplay = (date) => {
  const parsedDate = toDateObject(date);
  if (!parsedDate) return "N/A";
  const h = toHijri(parsedDate);
  return `${h.year}/${h.month}/${h.day}`;
};

/**
 * Get current Hijri date as "Y/M/D"
 */
export const getCurrentHijriDate = () => {
  const h = toHijri(new Date());
  return `${h.year}/${h.month}/${h.day}`;
};

/**
 * Format a Hijri date ("Y/M/D") with a custom token format.
 * Supported tokens: iYYYY, iYY, iMMMM (month name), iMM, iM, iDD, iD
 */
export const formatHijriDate = (hijriDate, format = "iYYYY/iM/iD") => {
  const parsed = parseHijriString(hijriDate);
  if (!parsed) return "";
  const monthName = HIJRI_MONTHS[parsed.month - 1] || "";
  return format
    .replace(/iYYYY/g, String(parsed.year))
    .replace(/iYY/g, String(parsed.year).slice(-2))
    .replace(/iMMMM/g, monthName)
    .replace(/iMM/g, pad2(parsed.month))
    .replace(/iM/g, String(parsed.month))
    .replace(/iDD/g, pad2(parsed.day))
    .replace(/iD/g, String(parsed.day));
};

/**
 * Validate a Hijri date string ("Y/M/D"), including day-of-month bounds
 * for the given Hijri month/year.
 */
export const isValidHijriDate = (hijriDate) => {
  const parsed = parseHijriString(hijriDate);
  if (!parsed) return false;
  const { year, month, day } = parsed;
  if (year < 1) return false;
  const maxDay = daysInHijriMonth(year, month);
  return day >= 1 && day <= maxDay;
};

/**
 * Get the Hijri month name for a given Gregorian date string ("YYYY-MM-DD").
 */
export const getHijriMonthName = (gregorianDateStr) => {
  const date = toDateObject(gregorianDateStr);
  if (!date) return null;
  const h = toHijri(date);
  return HIJRI_MONTHS[h.month - 1] || null;
};

/**
 * Convert a Gregorian year to its (approximate) corresponding Hijri
 * year, by converting the middle of that Gregorian year (June 1).
 */
export const getHijriYear = (gregorianYear) => {
  if (!gregorianYear) return "";
  const date = new Date(Number(gregorianYear), 5, 1); // June 1, local time
  if (isNaN(date.getTime())) return gregorianYear;
  return toHijri(date).year;
};