package com.MCIT.ArchiveManagementSystem.util;

import java.time.LocalDate;
import java.time.temporal.JulianFields;

/**
 * Deterministic Hijri <-> Gregorian conversion using the classic
 * "tabular civil" Islamic calendar algorithm (30-year cycle, civil
 * epoch JDN 1948440). This is implemented identically on the frontend
 * (see hijriCalendar.js) so that a given Gregorian date always
 * converts to the exact same Hijri date everywhere in the system —
 * forms, tables, filters, dashboards, and generated reports.
 *
 * NOTE: This tabular calendar is an arithmetic approximation. It will
 * not always match the real Umm al-Qura (Saudi) civil calendar, which
 * depends on periodically-revised moon-sighting-adjusted tables. It
 * was chosen specifically because it reproduces exactly, with zero
 * drift, in both Java and JavaScript without shipping a shared data
 * table — guaranteeing frontend/backend consistency.
 */
public final class HijriDateConverter {

  private static final long ISLAMIC_EPOCH_JDN = 1948440L;

  private HijriDateConverter() {
  }

  public static int[] toHijri(LocalDate gregorianDate) {
    long jdn = gregorianDate.getLong(JulianFields.JULIAN_DAY);
    return jdnToHijri(jdn);
  }

  public static LocalDate toGregorian(int hijriYear, int hijriMonth, int hijriDay) {
    long jdn = hijriToJdn(hijriYear, hijriMonth, hijriDay);
    return LocalDate.MIN.with(JulianFields.JULIAN_DAY, jdn);
  }

  public static int daysInHijriMonth(int hijriYear, int hijriMonth) {
    long start = hijriToJdn(hijriYear, hijriMonth, 1);
    int nextMonth = hijriMonth == 12 ? 1 : hijriMonth + 1;
    int nextYear = hijriMonth == 12 ? hijriYear + 1 : hijriYear;
    long end = hijriToJdn(nextYear, nextMonth, 1);
    return (int) (end - start);
  }

  /** Formats as "YYYY/M/D" (no leading zeros), e.g. "1448/1/1". */
  public static String format(LocalDate gregorianDate) {
    int[] h = toHijri(gregorianDate);
    return h[0] + "/" + h[1] + "/" + h[2];
  }

  // ---- core arithmetic (must mirror hijriCalendar.js exactly) ----

  private static long hijriToJdn(int year, int month, int day) {
    return ((11L * year + 3) / 30) + (354L * year) + (30L * month)
        - ((month - 1) / 2) + day + ISLAMIC_EPOCH_JDN - 385;
  }

  private static int[] jdnToHijri(long jdn) {
    long days = jdn - ISLAMIC_EPOCH_JDN + 10632;
    long n = (days - 1) / 10631;
    days = days - 10631 * n + 354;
    long j = ((10985 - days) / 5316) * ((50 * days) / 17719)
        + (days / 5670) * ((43 * days) / 15238);
    days = days - ((30 - j) / 15) * ((17719 * j) / 50)
        - (j / 16) * ((15238 * j) / 43) + 29;
    long month = (24 * days) / 709;
    long day = days - (709 * month) / 24;
    long year = 30 * n + j - 30;
    return new int[] { (int) year, (int) month, (int) day };
  }
}