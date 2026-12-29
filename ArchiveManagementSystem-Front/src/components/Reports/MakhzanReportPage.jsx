import DownloadIcon from "@mui/icons-material/Download";
import SearchIcon from "@mui/icons-material/Search";
import {
  Alert,
  Box,
  Button,
  Card,
  CardContent,
  Chip,
  CircularProgress,
  FormControl,
  Grid,
  InputLabel,
  MenuItem,
  Paper,
  Select,
  Tab,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Tabs,
  TextField,
  ToggleButton,
  ToggleButtonGroup,
  Typography,
} from "@mui/material";
import { useMemo, useState } from "react";
import toast from "react-hot-toast";
import { useTranslation } from "react-i18next";
import getReportTexts from "../../helpers/getReportTexts";
import api from "../../services/api";
import { toHijri } from "../../utils/hijriCalendar";
import {
  convertHijriToGregorian,
  formatHijriDateForDisplay,
} from "../../utils/hijriDateUtils";
import { getQuarterDateRange, QUARTER_OPTIONS } from "../../utils/quarterUtils";
import HijriDatePicker from "../HijriDatePicker";

const FIELD_HEIGHT = 40;

export default function MakhzanReportPage() {
  const { t, i18n } = useTranslation("reports");
  const texts = useMemo(() => getReportTexts(t), [t]);
  const dir = i18n.dir();
  const cellAlign = dir === "rtl" ? "right" : "left";
  const rawLang = i18n.language?.split("-")[0]?.toLowerCase() || "ps";
  const lang = ["fa", "dr", "prs"].includes(rawLang) ? "fa" : "ps";

  const [filterMode, setFilterMode] = useState("range");

  const [dateFrom, setDateFrom] = useState("");
  const [dateTo, setDateTo] = useState("");

  const [quarterYear, setQuarterYear] = useState(toHijri(new Date()).year);
  const [quarter, setQuarter] = useState(1);

  const [reportData, setReportData] = useState(null);
  const [hasSearched, setHasSearched] = useState(false);
  const [loadingPreview, setLoadingPreview] = useState(false);
  const [downloading, setDownloading] = useState(false);
  const [activeTab, setActiveTab] = useState(0);

  const directionText = (d) => {
    const v = String(d || "").toUpperCase();
    if (v.includes("INCOMING")) return texts.incoming;
    if (v.includes("OUTGOING")) return texts.outgoing;
    return d;
  };

  const handleHijriDateChange = (setter) => (hijriDate) => setter(hijriDate);

  const buildParams = () => {
    if (filterMode === "quarter") {
      const { dateFrom: qFrom, dateTo: qTo } = getQuarterDateRange(
        quarterYear,
        quarter,
      );
      return { dateFrom: qFrom, dateTo: qTo };
    }
    return {
      dateFrom: dateFrom ? convertHijriToGregorian(dateFrom) : undefined,
      dateTo: dateTo ? convertHijriToGregorian(dateTo) : undefined,
    };
  };

  const handleSearch = async () => {
    try {
      setLoadingPreview(true);
      setHasSearched(true);
      const response = await api.get("/reports/makhzan/preview", {
        params: buildParams(),
      });
      setReportData(response.data);
      setActiveTab(0);
    } catch (err) {
      console.error("Report preview error:", err);
      toast.error(texts.previewError);
    } finally {
      setLoadingPreview(false);
    }
  };

  const handleReset = () => {
    setDateFrom("");
    setDateTo("");
    setQuarterYear(toHijri(new Date()).year);
    setQuarter(1);
    setReportData(null);
    setHasSearched(false);
    setActiveTab(0);
  };

  const handleDownload = async () => {
    try {
      setDownloading(true);
      const response = await api.get("/reports/makhzan", {
        params: { ...buildParams(), lang },
        responseType: "blob",
      });

      const url = window.URL.createObjectURL(
        new Blob([response.data], {
          type: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
        }),
      );
      const link = document.createElement("a");
      link.href = url;
      link.setAttribute("download", "makhzan-report.xlsx");
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);

      toast.success(texts.downloadSuccess);
    } catch (err) {
      console.error("Report download error:", err);
      toast.error(texts.downloadError);
    } finally {
      setDownloading(false);
    }
  };

  const receiptRows = reportData?.receiptRows ?? [];
  const waradaSaderaRows = reportData?.waradaSaderaRows ?? [];
  const annualReportRows = reportData?.annualReportRows ?? [];
  const submissionReportRows = reportData?.submissionReportRows ?? [];
  const grandTotal = reportData?.grandTotal ?? 0;

  const tabRowCounts = [
    receiptRows.length,
    waradaSaderaRows.length,
    annualReportRows.length,
    submissionReportRows.length,
  ];
  const activeRows = [
    receiptRows,
    waradaSaderaRows,
    annualReportRows,
    submissionReportRows,
  ][activeTab];

  return (
    <Box sx={{ p: 2, maxWidth: 1400, mx: "auto" }} dir={dir}>
      <Box sx={{ mb: 4 }}>
        <Typography variant="h4" fontWeight="bold">
          {texts.makhzanTitle}
        </Typography>
      </Box>

      <Card
        sx={{
          borderRadius: 2,
          mb: 3,
          boxShadow:
            "0px 4px 15px rgba(0,0,0,0.07), 0px 8px 10px rgba(0,0,0,0.04)",
        }}
      >
        <CardContent sx={{ p: { xs: 3, md: 5 } }}>
          <Grid container spacing={2} alignItems="center">
            <Grid item xs={12}>
              <ToggleButtonGroup
                size="small"
                value={filterMode}
                exclusive
                onChange={(e, val) => val && setFilterMode(val)}
                sx={{ mb: 2 }}
              >
                <ToggleButton value="range">{texts.filterRange}</ToggleButton>
                <ToggleButton value="quarter">
                  {texts.filterQuarter}
                </ToggleButton>
              </ToggleButtonGroup>
            </Grid>

            {filterMode === "quarter" ? (
              <>
                <Grid item xs={12} sm={6} md={3}>
                  <TextField
                    fullWidth
                    size="small"
                    type="number"
                    label={texts.yearHijri}
                    value={quarterYear}
                    onChange={(e) => setQuarterYear(Number(e.target.value))}
                  />
                </Grid>
                <Grid item xs={12} sm={6} md={3}>
                  <FormControl fullWidth size="small">
                    <InputLabel>{texts.quarter}</InputLabel>
                    <Select
                      value={quarter}
                      label={texts.quarter}
                      onChange={(e) => setQuarter(Number(e.target.value))}
                    >
                      {QUARTER_OPTIONS.map((q) => (
                        <MenuItem key={q.value} value={q.value}>
                          {texts.quarterLabel(q.value)}
                        </MenuItem>
                      ))}
                    </Select>
                  </FormControl>
                </Grid>
              </>
            ) : (
              <>
                <Grid item xs={12} sm={6} md={3}>
                  <HijriDatePicker
                    fullWidth
                    size="small"
                    label={texts.startDate}
                    value={dateFrom}
                    onChange={handleHijriDateChange(setDateFrom)}
                  />
                </Grid>
                <Grid item xs={12} sm={6} md={3}>
                  <HijriDatePicker
                    fullWidth
                    size="small"
                    label={texts.endDate}
                    value={dateTo}
                    onChange={handleHijriDateChange(setDateTo)}
                  />
                </Grid>
              </>
            )}

            <Grid item xs={12} sm={6} md={3}>
              <Button
                variant="contained"
                fullWidth
                startIcon={
                  loadingPreview ? (
                    <CircularProgress size={18} color="inherit" />
                  ) : (
                    <SearchIcon />
                  )
                }
                onClick={handleSearch}
                disabled={loadingPreview}
                sx={{
                  height: FIELD_HEIGHT,
                  bgcolor: "#2196F3",
                  "&:hover": { bgcolor: "#1e88e5" },
                }}
              >
                {loadingPreview ? texts.loading : texts.search}
              </Button>
            </Grid>

            <Grid item xs={12}>
              <Box
                sx={{
                  display: "flex",
                  justifyContent: "flex-end",
                  alignItems: "center",
                  gap: 2,
                  mt: 1,
                }}
              >
                {hasSearched && (
                  <Button
                    variant="outlined"
                    onClick={handleReset}
                    disabled={loadingPreview}
                    sx={{ height: FIELD_HEIGHT }}
                  >
                    {texts.reset}
                  </Button>
                )}
                <Button
                  variant="outlined"
                  startIcon={
                    downloading ? (
                      <CircularProgress size={18} color="inherit" />
                    ) : (
                      <DownloadIcon />
                    )
                  }
                  onClick={handleDownload}
                  disabled={downloading || !hasSearched || grandTotal === 0}
                  sx={{ height: FIELD_HEIGHT }}
                >
                  {downloading ? texts.loading : texts.download}
                </Button>
              </Box>
            </Grid>

            {reportData && (
              <Grid item xs={12}>
                <Box sx={{ display: "flex", gap: 1, flexWrap: "wrap", mt: 1 }}>
                  <Chip
                    size="small"
                    label={`${texts.totalDocs}: ${grandTotal}`}
                  />
                  <Chip
                    size="small"
                    color="success"
                    variant="outlined"
                    label={`${texts.incoming}: ${reportData.totalWarada}`}
                  />
                  <Chip
                    size="small"
                    color="info"
                    variant="outlined"
                    label={`${texts.outgoing}: ${reportData.totalSadera}`}
                  />
                  <Chip
                    size="small"
                    variant="outlined"
                    label={`${texts.receipts}: ${reportData.totalReceipts}`}
                  />
                  <Chip
                    size="small"
                    variant="outlined"
                    label={`${texts.annualReports}: ${reportData.totalAnnualReports}`}
                  />
                  <Chip
                    size="small"
                    variant="outlined"
                    label={`${texts.submissionReports}: ${reportData.totalSubmissionReports}`}
                  />
                </Box>
              </Grid>
            )}
          </Grid>
        </CardContent>
      </Card>

      <Card sx={{ borderRadius: 2, overflow: "hidden" }}>
        {!hasSearched ? (
          <Alert severity="info" sx={{ borderRadius: 0 }}>
            {texts.makhzanHint}
          </Alert>
        ) : loadingPreview ? (
          <Box sx={{ display: "flex", justifyContent: "center", p: 5 }}>
            <CircularProgress size={28} />
          </Box>
        ) : grandTotal === 0 ? (
          <Alert severity="warning" sx={{ borderRadius: 0 }}>
            {texts.noDocsFound}
          </Alert>
        ) : (
          <>
            <Tabs
              value={activeTab}
              onChange={(e, val) => setActiveTab(val)}
              variant="scrollable"
              scrollButtons="auto"
              sx={{
                borderBottom: 1,
                borderColor: "divider",
                bgcolor: "surface.soft",
              }}
            >
              <Tab label={`${texts.receipts} (${tabRowCounts[0]})`} />
              <Tab label={`${texts.waradaSadera} (${tabRowCounts[1]})`} />
              <Tab label={`${texts.annualReports} (${tabRowCounts[2]})`} />
              <Tab label={`${texts.submissionReports} (${tabRowCounts[3]})`} />
            </Tabs>

            {activeRows.length === 0 ? (
              <Alert severity="info" sx={{ borderRadius: 0 }}>
                {texts.noDataInSection}
              </Alert>
            ) : activeTab === 0 ? (
              <TableContainer component={Paper} elevation={0}>
                <Table size="small">
                  <TableHead>
                    <TableRow sx={{ bgcolor: "surface.header" }}>
                      <TableCell align={cellAlign}>{texts.colNo}</TableCell>
                      <TableCell align={cellAlign}>{texts.colDocNo}</TableCell>
                      <TableCell align={cellAlign}>
                        {texts.colDepartment}
                      </TableCell>
                      <TableCell align={cellAlign}>{texts.colOrg}</TableCell>
                      <TableCell align={cellAlign}>
                        {texts.colLetterNo}
                      </TableCell>
                      <TableCell align={cellAlign}>
                        {texts.colLetterDateHijri}
                      </TableCell>
                      <TableCell align={cellAlign}>
                        {texts.colSubjectType}
                      </TableCell>
                      <TableCell align={cellAlign}>
                        {texts.colRemarks}
                      </TableCell>
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {receiptRows.map((row, idx) => (
                      <TableRow key={idx} hover>
                        <TableCell align={cellAlign}>{idx + 1}</TableCell>
                        <TableCell align={cellAlign}>{row.docNo}</TableCell>
                        <TableCell align={cellAlign}>
                          {row.department}
                        </TableCell>
                        <TableCell align={cellAlign}>{row.orgName}</TableCell>
                        <TableCell align={cellAlign}>{row.letterNo}</TableCell>
                        <TableCell align={cellAlign}>
                          {formatHijriDateForDisplay(row.letterDate)}
                        </TableCell>
                        <TableCell align={cellAlign}>
                          {row.subjectType}
                        </TableCell>
                        <TableCell align={cellAlign}>
                          {row.description || "-"}
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </TableContainer>
            ) : activeTab === 1 ? (
              <TableContainer component={Paper} elevation={0}>
                <Table size="small">
                  <TableHead>
                    <TableRow sx={{ bgcolor: "surface.header" }}>
                      <TableCell align={cellAlign}>{texts.colNo}</TableCell>
                      <TableCell align={cellAlign}>{texts.colSerial}</TableCell>
                      <TableCell align={cellAlign}>{texts.colOrg}</TableCell>
                      <TableCell align={cellAlign}>
                        {texts.colLetterNo}
                      </TableCell>
                      <TableCell align={cellAlign}>
                        {texts.colDateHijri}
                      </TableCell>
                      <TableCell align={cellAlign}>
                        {texts.colDirection}
                      </TableCell>
                      <TableCell align={cellAlign}>
                        {texts.colSubjectType}
                      </TableCell>
                      <TableCell align={cellAlign}>
                        {texts.colSummary}
                      </TableCell>
                      <TableCell align={cellAlign}>
                        {texts.colRemarks}
                      </TableCell>
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {waradaSaderaRows.map((row, idx) => (
                      <TableRow key={idx} hover>
                        <TableCell align={cellAlign}>{idx + 1}</TableCell>
                        <TableCell align={cellAlign}>{row.no}</TableCell>
                        <TableCell align={cellAlign}>{row.orgName}</TableCell>
                        <TableCell align={cellAlign}>
                          {row.letterNumber}
                        </TableCell>
                        <TableCell align={cellAlign}>
                          {formatHijriDateForDisplay(row.date)}
                        </TableCell>
                        <TableCell align={cellAlign}>
                          <Chip
                            size="small"
                            label={directionText(row.direction)}
                            color={
                              row.direction?.toUpperCase().includes("INCOMING")
                                ? "success"
                                : "info"
                            }
                            variant="outlined"
                          />
                        </TableCell>
                        <TableCell align={cellAlign}>
                          {row.subjectType}
                        </TableCell>
                        <TableCell align={cellAlign}>{row.summary}</TableCell>
                        <TableCell align={cellAlign}>
                          {row.description || "-"}
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </TableContainer>
            ) : (
              <TableContainer component={Paper} elevation={0}>
                <Table size="small">
                  <TableHead>
                    <TableRow sx={{ bgcolor: "surface.header" }}>
                      <TableCell align={cellAlign}>{texts.colNo}</TableCell>
                      <TableCell align={cellAlign}>
                        {texts.colProvince}
                      </TableCell>
                      <TableCell align={cellAlign}>
                        {texts.colDistrict}
                      </TableCell>
                      <TableCell align={cellAlign}>
                        {texts.colYearHijri}
                      </TableCell>
                      <TableCell align={cellAlign}>
                        {texts.colDocKind}
                      </TableCell>
                      <TableCell align={cellAlign}>
                        {texts.colSummaryWaseqa}
                      </TableCell>
                      <TableCell align={cellAlign}>
                        {texts.colRemarks}
                      </TableCell>
                    </TableRow>
                  </TableHead>
                  <TableBody>
                    {(activeTab === 2
                      ? annualReportRows
                      : submissionReportRows
                    ).map((row, idx) => (
                      <TableRow key={idx} hover>
                        <TableCell align={cellAlign}>{idx + 1}</TableCell>
                        <TableCell align={cellAlign}>
                          {row.provinceName}
                        </TableCell>
                        <TableCell align={cellAlign}>
                          {row.districtName}
                        </TableCell>
                        <TableCell align={cellAlign}>{row.year}</TableCell>
                        <TableCell align={cellAlign}>
                          {row.docTypeName}
                        </TableCell>
                        <TableCell align={cellAlign}>
                          {row.summaryWaseqa}
                        </TableCell>
                        <TableCell align={cellAlign}>
                          {row.description || "-"}
                        </TableCell>
                      </TableRow>
                    ))}
                  </TableBody>
                </Table>
              </TableContainer>
            )}
          </>
        )}
      </Card>
    </Box>
  );
}
