// Deterministic Hijri <-> Gregorian conversion using the classic
// "tabular civil" Islamic calendar algorithm (30-year cycle, civil
// epoch JDN 1948440). Implemented identically on the backend (see
// HijriDateConverter.java) so a given Gregorian date always converts
// to the exact same Hijri date everywhere: forms, tables, filters,
// dashboards, and generated reports.
//
// This is an arithmetic approximation and will not always match the
// real Umm al-Qura (Saudi) civil calendar. It was chosen specifically
// because it reproduces identically in Java and JavaScript with zero
// drift — perfect frontend/backend agreement is the priority here.

const ISLAMIC_EPOCH_JDN = 1948440;

function gregorianToJdn(year, month, day) {
  const a = Math.floor((14 - month) / 12);
  const y = year + 4800 - a;
  const m = month + 12 * a - 3;
  return (
    day +
    Math.floor((153 * m + 2) / 5) +
    365 * y +
    Math.floor(y / 4) -
    Math.floor(y / 100) +
    Math.floor(y / 400) -
    32045
  );
}

function jdnToGregorian(jdn) {
  const a = jdn + 32044;
  const b = Math.floor((4 * a + 3) / 146097);
  const c = a - Math.floor((146097 * b) / 4);
  const d = Math.floor((4 * c + 3) / 1461);
  const e = c - Math.floor((1461 * d) / 4);
  const m = Math.floor((5 * e + 2) / 153);
  const day = e - Math.floor((153 * m + 2) / 5) + 1;
  const month = m + 3 - 12 * Math.floor(m / 10);
  const year = 100 * b + d - 4800 + Math.floor(m / 10);
  return { year, month, day };
}

function hijriToJdn(year, month, day) {
  return (
    Math.floor((11 * year + 3) / 30) +
    354 * year +
    30 * month -
    Math.floor((month - 1) / 2) +
    day +
    ISLAMIC_EPOCH_JDN -
    385
  );
}

function jdnToHijri(jdn) {
  let days = jdn - ISLAMIC_EPOCH_JDN + 10632;
  const n = Math.floor((days - 1) / 10631);
  days = days - 10631 * n + 354;
  const j =
    Math.floor((10985 - days) / 5316) * Math.floor((50 * days) / 17719) +
    Math.floor(days / 5670) * Math.floor((43 * days) / 15238);
  days =
    days -
    Math.floor((30 - j) / 15) * Math.floor((17719 * j) / 50) -
    Math.floor(j / 16) * Math.floor((15238 * j) / 43) +
    29;
  const month = Math.floor((24 * days) / 709);
  const day = days - Math.floor((709 * month) / 24);
  const year = 30 * n + j - 30;
  return { year, month, day };
}

/** JS Date -> { year, month, day } Hijri. */
export function toHijri(gregorianDate) {
  const jdn = gregorianToJdn(
    gregorianDate.getFullYear(),
    gregorianDate.getMonth() + 1,
    gregorianDate.getDate(),
  );
  return jdnToHijri(jdn);
}

/** { year, month, day } Hijri -> JS Date (local midnight). */
export function toGregorian(hijriYear, hijriMonth, hijriDay) {
  const jdn = hijriToJdn(hijriYear, hijriMonth, hijriDay);
  const { year, month, day } = jdnToGregorian(jdn);
  return new Date(year, month - 1, day);
}

export function daysInHijriMonth(hijriYear, hijriMonth) {
  const start = hijriToJdn(hijriYear, hijriMonth, 1);
  const nextMonth = hijriMonth === 12 ? 1 : hijriMonth + 1;
  const nextYear = hijriMonth === 12 ? hijriYear + 1 : hijriYear;
  const end = hijriToJdn(nextYear, nextMonth, 1);
  return end - start;
}

/** "YYYY-MM-DD" Gregorian -> "YYYY/M/D" Hijri. */
export function gregorianStringToHijriString(isoDateStr) {
  const [y, m, d] = isoDateStr.split("-").map(Number);
  const h = jdnToHijri(gregorianToJdn(y, m, d));
  return `${h.year}/${h.month}/${h.day}`;
}

/** "YYYY/M/D" Hijri -> "YYYY-MM-DD" Gregorian. */
export function hijriStringToGregorianString(hijriStr) {
  const [y, m, d] = hijriStr.split("/").map(Number);
  const g = jdnToGregorian(hijriToJdn(y, m, d));
  const pad = (n) => String(n).padStart(2, "0");
  return `${g.year}-${pad(g.month)}-${pad(g.day)}`;
}

export const HIJRI_MONTH_NAMES_PS = [
  "محرم", "صفر", "ربیع الاول", "ربیع الثانی", "جمادی الاول", "جمادی الثانی",
  "رجب", "شعبان", "رمضان", "شوال", "ذوالقعده", "ذوالحجه",
];