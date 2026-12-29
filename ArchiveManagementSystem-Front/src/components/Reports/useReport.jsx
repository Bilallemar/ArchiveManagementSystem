import { useCallback, useEffect, useRef, useState } from "react";
import toast from "react-hot-toast";
import { toHijri } from "../../utils/hijriCalendar";
import { convertHijriToGregorian } from "../../utils/hijriDateUtils";
import { getQuarterDateRange } from "../../utils/quarterUtils";

const defaultPeriod = () => ({
  mode: "year", // "year" | "quarter" | "range"
  year: toHijri(new Date()).year,
  quarter: 1,
  from: "",
  to: "",
});

// Hijri period -> Gregorian dates for the server
const toDateRange = ({ mode, year, quarter, from, to }) => {
  if (mode === "quarter") return getQuarterDateRange(year, quarter);
  if (mode === "year") {
    return {
      dateFrom: getQuarterDateRange(year, 1).dateFrom,
      dateTo: getQuarterDateRange(year, 4).dateTo,
    };
  }
  return {
    dateFrom: from ? convertHijriToGregorian(from) : undefined,
    dateTo: to ? convertHijriToGregorian(to) : undefined,
  };
};

/**
 * Period filter and data of a report page.
 * loadData(range) returns the data. The report of the current year opens by itself.
 */
export const useReport = (loadData, texts) => {
  const [period, setPeriod] = useState(defaultPeriod);
  const [report, setReport] = useState(null); // { data, range, period }
  const [loading, setLoading] = useState(false);
  const lastRequest = useRef(0);

  const range = toDateRange(period);
  const invalidRange = Boolean(
    range.dateFrom && range.dateTo && range.dateFrom > range.dateTo,
  );

  const show = useCallback(
    async (newPeriod) => {
      const usedRange = toDateRange(newPeriod);
      const request = ++lastRequest.current;
      setLoading(true);
      try {
        const data = await loadData(usedRange);
        if (request !== lastRequest.current) return;
        // Titles and downloads use the period that is on the screen,
        // not the one that is still being chosen
        setReport({ data, range: usedRange, period: newPeriod });
      } catch (error) {
        console.error("Report error:", error);
        if (request !== lastRequest.current) return;
        setReport(null);
        toast.error(texts.previewError);
      } finally {
        if (request === lastRequest.current) setLoading(false);
      }
    },
    [loadData, texts],
  );

  useEffect(() => {
    show(defaultPeriod());
  }, []);

  return { period, setPeriod, invalidRange, report, loading, show };
};
