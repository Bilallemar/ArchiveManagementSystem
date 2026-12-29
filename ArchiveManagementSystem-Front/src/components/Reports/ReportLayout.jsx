import DownloadIcon from "@mui/icons-material/Download";
import PrintIcon from "@mui/icons-material/Print";
import SearchIcon from "@mui/icons-material/Search";
import {
  Alert,
  Box,
  Button,
  Card,
  CircularProgress,
  GlobalStyles,
  LinearProgress,
  MenuItem,
  TextField,
  ToggleButton,
  ToggleButtonGroup,
  Typography,
} from "@mui/material";
import { useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { getSidebarTexts } from "../../helpers/SidebarLayoutTexts";
import { useMyContext } from "../../store/ContextApi";
import { getCurrentHijriDate } from "../../utils/hijriDateUtils";
import HijriDatePicker from "../HijriDatePicker";

// On paper only the report itself is left, without menus and filters
const printStyles = (
  <GlobalStyles
    styles={{
      ".print-only": { display: "none" },
      "@page": { size: "A4", margin: "12mm" },
      "@media print": {
        ".print-only": { display: "block" },
        "nav, header, .no-print": { display: "none !important" },
        "body, main": { backgroundColor: "#fff !important" },
        main: {
          width: "100% !important",
          margin: "0 !important",
          padding: "0 !important",
          zoom: 0.82, // summary and charts fit on one page
        },
        "*": {
          printColorAdjust: "exact",
          WebkitPrintColorAdjust: "exact",
        },
      },
    }}
  />
);

const periodLabel = ({ mode, year, quarter, from, to }, texts) => {
  if (mode === "year") return texts.yearPeriod(year);
  if (mode === "quarter") return `${texts.quarterLabel(quarter)} ${year}`;
  if (!from && !to) return texts.allTime;
  return [from && texts.fromDate(from), to && texts.toDate(to)]
    .filter(Boolean)
    .join(" ");
};

/**
 * Same frame for every report: title, print and Excel buttons,
 * period filter, and the messages for "loading" and "nothing found".
 */
const ReportLayout = ({
  title,
  texts,
  reportState,
  isEmpty,
  onDownload, // optional
  extraFilter,
  children,
}) => {
  const { period, setPeriod, invalidRange, report, loading, show } =
    reportState;
  const { t: tSidebar } = useTranslation("SidebarLayout");
  const sidebar = getSidebarTexts(tSidebar);
  const { mode, toggleTheme } = useMyContext();
  const toggleRef = useRef(toggleTheme);
  toggleRef.current = toggleTheme;
  const [downloading, setDownloading] = useState(false);
  const [printing, setPrinting] = useState(false);

  // Paper is white: a dark page is switched to light while printing
  useEffect(() => {
    if (!printing) return undefined;
    const wasDark = mode === "dark";
    if (wasDark) toggleRef.current();
    const timer = setTimeout(() => {
      window.print();
      if (wasDark) toggleRef.current();
      setPrinting(false);
    }, 400);
    return () => clearTimeout(timer);
  }, [printing]);

  const change = (changes) => setPeriod((old) => ({ ...old, ...changes }));

  const handleDownload = async () => {
    setDownloading(true);
    await onDownload(report.range);
    setDownloading(false);
  };

  const hasData = Boolean(report) && !isEmpty;

  return (
    <Box sx={{ p: 2, maxWidth: 1400, mx: "auto" }}>
      {printStyles}

      <Box className="print-only" sx={{ textAlign: "center", mb: 3 }}>
        <Typography variant="body1">{sidebar.appSubTitle}</Typography>
        <Typography variant="h6">{sidebar.appName}</Typography>
        <Typography variant="h5" sx={{ mt: 1 }}>
          {title}
        </Typography>
        {report && (
          <Typography variant="body2">
            {texts.period}: {periodLabel(report.period, texts)} —{" "}
            {texts.generatedOn}: {getCurrentHijriDate()}
          </Typography>
        )}
      </Box>

      <Box
        className="no-print"
        sx={{
          display: "flex",
          flexWrap: "wrap",
          justifyContent: "space-between",
          alignItems: "center",
          gap: 2,
          mb: 3,
        }}
      >
        <Box>
          <Typography variant="h4" fontWeight="bold">
            {title}
          </Typography>
          {report && (
            <Typography variant="body2" color="text.secondary">
              {texts.period}: {periodLabel(report.period, texts)}
            </Typography>
          )}
        </Box>
        <Box sx={{ display: "flex", gap: 1 }}>
          <Button
            variant="outlined"
            startIcon={<PrintIcon />}
            onClick={() => setPrinting(true)}
            disabled={!hasData || printing}
          >
            {texts.print}
          </Button>
          {onDownload && (
            <Button
              variant="contained"
              startIcon={
                downloading ? (
                  <CircularProgress size={18} color="inherit" />
                ) : (
                  <DownloadIcon />
                )
              }
              onClick={handleDownload}
              disabled={!hasData || downloading}
            >
              {texts.downloadExcel}
            </Button>
          )}
        </Box>
      </Box>

      <Card className="no-print" variant="outlined" sx={{ p: 2, mb: 3 }}>
        <Box
          component="form"
          onSubmit={(e) => {
            e.preventDefault();
            show(period);
          }}
          sx={{ display: "flex", flexWrap: "wrap", gap: 2 }}
        >
          <ToggleButtonGroup
            exclusive
            value={period.mode}
            onChange={(_, newMode) => newMode && change({ mode: newMode })}
            sx={{ height: 56 }}
          >
            <ToggleButton value="year">{texts.filterYear}</ToggleButton>
            <ToggleButton value="quarter">{texts.filterQuarter}</ToggleButton>
            <ToggleButton value="range">{texts.filterRange}</ToggleButton>
          </ToggleButtonGroup>

          {period.mode !== "range" && (
            <TextField
              type="number"
              label={texts.yearHijri}
              value={period.year}
              onChange={(e) => change({ year: Number(e.target.value) })}
              inputProps={{ min: 1300, max: 1600 }}
              required
              sx={{ width: 140 }}
            />
          )}
          {period.mode === "quarter" && (
            <TextField
              select
              label={texts.quarter}
              value={period.quarter}
              onChange={(e) => change({ quarter: Number(e.target.value) })}
              sx={{ width: 160 }}
            >
              {[1, 2, 3, 4].map((n) => (
                <MenuItem key={n} value={n}>
                  {texts.quarterLabel(n)}
                </MenuItem>
              ))}
            </TextField>
          )}
          {period.mode === "range" && (
            <>
              <Box sx={{ width: 200 }}>
                <HijriDatePicker
                  label={texts.startDate}
                  value={period.from}
                  onChange={(from) => change({ from })}
                />
              </Box>
              <Box sx={{ width: 200 }}>
                <HijriDatePicker
                  label={texts.endDate}
                  value={period.to}
                  onChange={(to) => change({ to })}
                  error={invalidRange}
                  helperText={invalidRange ? texts.invalidRange : ""}
                />
              </Box>
            </>
          )}
          {extraFilter}
          <Button
            type="submit"
            variant="contained"
            startIcon={<SearchIcon />}
            disabled={loading || invalidRange}
            sx={{ height: 56, px: 3 }}
          >
            {texts.show}
          </Button>
        </Box>
      </Card>

      <Box className="no-print" sx={{ height: 4, mb: 1 }}>
        {loading && <LinearProgress />}
      </Box>

      {report && isEmpty && (
        <Alert severity="info">{texts.noDocsFound}</Alert>
      )}
      {hasData && (
        <Box sx={{ display: "grid", gap: 2, opacity: loading ? 0.5 : 1 }}>
          {children}
        </Box>
      )}
    </Box>
  );
};

// Two cards next to each other on wide screens
export const ReportRow = ({ children, columns = 2 }) => (
  <Box
    sx={{
      display: "grid",
      gridTemplateColumns: { xs: "1fr", lg: `repeat(${columns}, 1fr)` },
      gap: 2,
      "& > *": { minWidth: 0 },
      "@media print": { gridTemplateColumns: `repeat(${columns}, 1fr)` },
    }}
  >
    {children}
  </Box>
);

export default ReportLayout;
