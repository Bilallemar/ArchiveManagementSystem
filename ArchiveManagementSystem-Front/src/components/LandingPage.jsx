import ArchiveIcon from "@mui/icons-material/Archive";
import DateRangeIcon from "@mui/icons-material/DateRange";
import DescriptionIcon from "@mui/icons-material/Description";
import EventNoteIcon from "@mui/icons-material/EventNote";
import FolderIcon from "@mui/icons-material/Folder";
import LocalShippingIcon from "@mui/icons-material/LocalShipping";
import MailOutlineIcon from "@mui/icons-material/MailOutline";
import SearchIcon from "@mui/icons-material/Search";
import StorageIcon from "@mui/icons-material/Storage";
import TrendingDownIcon from "@mui/icons-material/TrendingDown";
import TrendingUpIcon from "@mui/icons-material/TrendingUp";
import {
  Alert,
  Box,
  Button,
  Card,
  CircularProgress,
  Grid,
  Typography,
  useTheme,
} from "@mui/material";
import { useCallback, useEffect, useMemo, useState } from "react";
import { useTranslation } from "react-i18next";
import getSystemTexts from "../helpers/getSystemTexts";
import LandingPageTexts from "../helpers/LandingPageTexts";
import api from "../services/api";
import {
  convertHijriToGregorian,
  getCurrentHijriDate,
  getHijriMonthName,
  HIJRI_MONTHS,
} from "../utils/hijriDateUtils";
import { hasManagement, isAdmin } from "../utils/managementUtils";
import HijriDatePicker from "./HijriDatePicker";

const FIELD_HEIGHT = 52;

function hexToRgba(hex, alpha) {
  const h = hex.replace("#", "");
  const r = parseInt(h.substring(0, 2), 16);
  const g = parseInt(h.substring(2, 4), 16);
  const b = parseInt(h.substring(4, 6), 16);
  return `rgba(${r},${g},${b},${alpha})`;
}

// Backend sends stable keys in card.title, so the icon is chosen by key.
const CARD_ICONS = {
  totalArchive: ArchiveIcon,
  totalHifziya: FolderIcon,
  totalMakhzan: StorageIcon,
  totalIncoming: MailOutlineIcon,
  totalOutgoing: LocalShippingIcon,
  totalNasharat: DescriptionIcon,
  sawanih: DescriptionIcon,
  hazari: EventNoteIcon,
  waradaSadera: LocalShippingIcon,
  minotMakatib: DescriptionIcon,
  shuraAali: ArchiveIcon,
  receipts: DescriptionIcon,
  annualReports: DateRangeIcon,
  submissionReports: StorageIcon,
};

const getCardIcon = (key) => CARD_ICONS[key] || DescriptionIcon;

export default function LandingPage() {
  const { t } = useTranslation("landingPage");
  const { t: tSystem } = useTranslation("system");
  const text = useMemo(() => LandingPageTexts(t), [t]);

  // Translates a key sent by the backend (card title, series label, pie label).
  const tk = useCallback(
    (key) => t(`dashboardKeys.${key}`, { defaultValue: key }),
    [t],
  );

  const theme = useTheme();
  const userIsAdmin = isAdmin();
  const userHasManagement = hasManagement();

  const [chartData, setChartData] = useState({
    months: [],
    cards: [],
    chartSeries: [],
    pieSegments: [],
  });

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [hijriMonthly, setHijriMonthly] = useState(null);

  const [filterDateFrom, setFilterDateFrom] = useState("");
  const [filterDateTo, setFilterDateTo] = useState("");
  const [appliedRange, setAppliedRange] = useState(null);
  const [filtering, setFiltering] = useState(false);

  const currentHijriYear = useMemo(() => {
    try {
      return getCurrentHijriDate().split("/")[0];
    } catch {
      return new Date().getFullYear();
    }
  }, []);

  const loadData = async (gregorianDateFrom, gregorianDateTo) => {
    try {
      setLoading(true);
      setError(null);

      const params = {};
      if (gregorianDateFrom && gregorianDateTo) {
        params.dateFrom = gregorianDateFrom;
        params.dateTo = gregorianDateTo;
      }

      const res = await api.get("/dashboard/stats", { params });
      setChartData(res.data);

      if (userIsAdmin) {
        const hijriRes = await api.get("/dashboard/hijri-monthly", { params });
        setHijriMonthly(hijriRes.data);
      }
    } catch (err) {
      console.error("Dashboard load error:", err);
      if (err.response?.status === 401) setError(text.sessionExpired);
      else if (err.response?.status === 403) setError(text.accessDenied);
      else setError(text.dashboardLoadError);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [userIsAdmin]);

  const handleApplyFilter = async () => {
    if (!filterDateFrom || !filterDateTo) return;
    setFiltering(true);
    const gFrom = convertHijriToGregorian(filterDateFrom);
    const gTo = convertHijriToGregorian(filterDateTo);
    await loadData(gFrom, gTo);
    setAppliedRange({ from: filterDateFrom, to: filterDateTo });
    setFiltering(false);
  };

  const handleClearFilter = async () => {
    setFilterDateFrom("");
    setFilterDateTo("");
    setAppliedRange(null);
    setFiltering(true);
    await loadData();
    setFiltering(false);
  };

  // Admin: bar chart months come from the dedicated Hijri endpoint.
  // Managers: months are YYYY-MM strings from chartData, converted to Hijri month names.
  const chartMonths = useMemo(() => {
    const { months } = getSystemTexts(tSystem).calendar;
    const translateMonth = (name) => months[HIJRI_MONTHS.indexOf(name)] || name;
    if (userIsAdmin) {
      return (hijriMonthly?.months || []).map(translateMonth);
    }
    return (chartData.months || []).map((ym) =>
      translateMonth(getHijriMonthName(ym + "-01") || ym),
    );
  }, [chartData.months, userIsAdmin, hijriMonthly, tSystem]);

  // Admin's bars come from hijriMonthly; managers' bars come directly from chartData.chartSeries.
  const chartBars = useMemo(() => {
    if (userIsAdmin) {
      if (!hijriMonthly) return [];
      return [
        {
          data: hijriMonthly.archiveData,
          color: "#3B82F6",
          label: tk("archive"),
        },
        {
          data: hijriMonthly.hifziyaData,
          color: "#10B981",
          label: tk("hifziya"),
        },
        {
          data: hijriMonthly.makhzanData,
          color: "#F59E0B",
          label: tk("makhzan"),
        },
      ];
    }
    return (chartData.chartSeries || []).map((s) => ({
      data: s.data,
      color: s.color,
      label: tk(s.label),
    }));
  }, [userIsAdmin, hijriMonthly, chartData.chartSeries, tk]);

  const allBarValues = chartBars.flatMap((b) => b.data || []);
  const maxBarValue = Math.max(...allBarValues, 1);
  const yAxisSteps = [
    maxBarValue,
    Math.round(maxBarValue * 0.75),
    Math.round(maxBarValue * 0.5),
    Math.round(maxBarValue * 0.25),
    0,
  ];

  const donutSegments = chartData.pieSegments || [];
  const totalDonut = donutSegments.reduce((sum, s) => sum + s.value, 0);
  const showDonut = totalDonut > 0;
  const circumference = 471;
  let runningOffset = 0;
  const donutArcs = donutSegments.map((seg) => {
    const fraction = totalDonut > 0 ? seg.value / totalDonut : 0;
    const dash = fraction * circumference;
    const offset = -runningOffset;
    runningOffset += dash;
    return { ...seg, dash, offset };
  });

  const MiniSparkline = ({ data, color }) => {
    if (!data || data.length < 2) return null;
    const max = Math.max(...data);
    const min = Math.min(...data);
    const range = max - min || 1;
    const W = 60,
      H = 32;
    const points = data
      .map((v, i) => {
        const x = (i / (data.length - 1)) * W;
        const y = H - ((v - min) / range) * H;
        return `${x},${y}`;
      })
      .join(" ");
    return (
      <svg width={W} height={H}>
        <polyline
          points={points}
          fill="none"
          stroke={color}
          strokeWidth="2"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
      </svg>
    );
  };

  if (loading) {
    return (
      <Box
        sx={{
          display: "flex",
          alignItems: "center",
          justifyContent: "center",
          minHeight: "100vh",
          bgcolor: theme.palette.background.default,
        }}
      >
        <CircularProgress size={48} thickness={4} sx={{ color: "#3B82F6" }} />
      </Box>
    );
  }
  if (error) {
    return (
      <Box
        sx={{
          p: 3,
          bgcolor: theme.palette.background.default,
          minHeight: "100vh",
        }}
      >
        <Alert severity="error" sx={{ borderRadius: 2 }}>
          {error}
        </Alert>
      </Box>
    );
  }
  if (!userHasManagement && !userIsAdmin) {
    return (
      <Box
        sx={{
          p: 3,
          bgcolor: theme.palette.background.default,
          minHeight: "100vh",
        }}
      >
        <Alert severity="warning" sx={{ borderRadius: 2 }}>
          {text.noManagementAssigned}
        </Alert>
      </Box>
    );
  }

  const cards = chartData.cards || [];

  return (
    <Box
      sx={{
        minHeight: "100vh",
        bgcolor: theme.palette.background.default,
        p: { xs: 2, sm: 3, md: 4 },
      }}
      dir="rtl"
    >
      <Box sx={{ maxWidth: "1400px", mx: "auto" }}>
        {/* ── DATE RANGE FILTER ── */}
        <Card
          sx={{
            bgcolor: theme.palette.background.paper,
            borderRadius: 4,
            p: 3,
            mb: 3,
            boxShadow: "0 1px 3px rgba(0,0,0,0.1)",
            border: `1px solid ${theme.palette.divider}`,
          }}
        >
          <Box sx={{ display: "flex", alignItems: "center", gap: 1, mb: 2 }}>
            <DateRangeIcon
              sx={{ color: theme.palette.text.secondary, fontSize: 20 }}
            />
            <Typography sx={{ fontSize: "0.95rem", fontWeight: 600 }}>
              {text.chartDateFilter}
            </Typography>
          </Box>
          <Grid container spacing={2} alignItems="center">
            {/* Start date */}
            <Grid item xs={12} sm={6} md={3}>
              <HijriDatePicker
                fullWidth
                size="small"
                name="filterDateFrom"
                type="date"
                InputLabelProps={{ shrink: true }}
                label={text.startDate}
                value={filterDateFrom}
                onChange={setFilterDateFrom}
              />
            </Grid>

            {/* End date */}
            <Grid item xs={12} sm={6} md={3}>
              <HijriDatePicker
                fullWidth
                size="small"
                name="filterDateTo"
                type="date"
                InputLabelProps={{ shrink: true }}
                label={text.endDate}
                value={filterDateTo}
                onChange={setFilterDateTo}
              />
            </Grid>

            {/* Filter */}
            <Grid item xs={12} sm={6} md={3}>
              <Button
                variant="contained"
                fullWidth
                startIcon={
                  filtering ? (
                    <CircularProgress size={16} color="inherit" />
                  ) : (
                    <SearchIcon />
                  )
                }
                onClick={handleApplyFilter}
                disabled={filtering || !filterDateFrom || !filterDateTo}
                sx={{
                  height: FIELD_HEIGHT,
                  bgcolor: "#2196F3",
                  "&:hover": { bgcolor: "#1e88e5" },
                }}
              >
                {text.filter}
              </Button>
            </Grid>

            {/* Clear */}
            <Grid item xs={12} sm={6} md={3}>
              <Button
                variant="outlined"
                fullWidth
                onClick={handleClearFilter}
                disabled={filtering || !appliedRange}
                sx={{
                  height: FIELD_HEIGHT,
                }}
              >
                {text.clear}
              </Button>
            </Grid>
          </Grid>
        </Card>

        {/* ── STAT CARDS ── */}
        <Grid container spacing={3} sx={{ mb: 3 }}>
          {cards.map((card, idx) => {
            const pct =
              card.value > 0
                ? ((card.weeklyValue / card.value) * 100).toFixed(1)
                : "0.0";

            const isPos = card.weeklyValue > 0;
            const CardIcon = getCardIcon(card.title);
            return (
              <Grid
                item
                xs={12}
                md={
                  cards.length <= 3
                    ? 4
                    : cards.length === 4
                      ? 3
                      : cards.length === 5
                        ? 2.4
                        : 4
                }
                key={idx}
              >
                <Card
                  sx={{
                    bgcolor: theme.palette.background.paper,
                    borderRadius: 4,
                    p: 3,
                    boxShadow: "0 1px 3px rgba(0,0,0,0.1)",
                    border: `1px solid ${theme.palette.divider}`,
                    transition: "all 0.3s",
                    "&:hover": {
                      boxShadow: "0 20px 25px -5px rgba(0,0,0,0.1)",
                    },
                  }}
                >
                  <Box
                    sx={{ display: "flex", justifyContent: "space-between" }}
                  >
                    <Box sx={{ flex: 1 }}>
                      <Typography
                        sx={{
                          fontSize: "0.875rem",
                          fontWeight: 600,
                          color: theme.palette.text.secondary,
                          mb: 1,
                        }}
                      >
                        {tk(card.title)}
                      </Typography>
                      <Typography
                        sx={{
                          fontSize: "2.25rem",
                          fontWeight: 700,
                          color: theme.palette.text.primary,
                          mb: 1.5,
                        }}
                      >
                        {(card.value || 0).toLocaleString()}
                      </Typography>
                      <Box
                        sx={{ display: "flex", alignItems: "center", gap: 0.5 }}
                      >
                        {isPos ? (
                          <TrendingUpIcon
                            sx={{ fontSize: 16, color: "#10B981" }}
                          />
                        ) : (
                          <TrendingDownIcon
                            sx={{ fontSize: 16, color: "#EF4444" }}
                          />
                        )}
                        <Typography
                          component="span"
                          sx={{
                            fontSize: "0.875rem",
                            fontWeight: 600,
                            color: isPos ? "#10B981" : "#EF4444",
                          }}
                        >
                          {isPos ? "+" : ""}
                          {pct}%
                        </Typography>
                        <Typography
                          component="span"
                          sx={{
                            fontSize: "0.875rem",
                            color: theme.palette.text.secondary,
                            ml: 0.5,
                          }}
                        >
                          {card.showYear ? text.thisYear : text.thisMonth}
                        </Typography>
                      </Box>
                    </Box>
                    <Box
                      sx={{
                        width: 64,
                        height: 64,
                        bgcolor: hexToRgba(card.color, 0.08),
                        borderRadius: "50%",
                        display: "flex",
                        alignItems: "center",
                        justifyContent: "center",
                        flexShrink: 0,
                      }}
                    >
                      <CardIcon
                        sx={{
                          fontSize: 32,
                          color: card.color,
                        }}
                      />
                    </Box>
                  </Box>
                </Card>
              </Grid>
            );
          })}
        </Grid>

        {/* ── CHARTS ROW ── */}
        <Grid container spacing={3}>
          {showDonut && (
            <Grid item xs={12} lg={4}>
              <Card
                sx={{
                  bgcolor: theme.palette.background.paper,
                  borderRadius: 4,
                  p: 3,
                  boxShadow: "0 1px 3px rgba(0,0,0,0.1)",
                  border: `1px solid ${theme.palette.divider}`,
                  height: "100%",
                }}
              >
                <Typography
                  sx={{
                    fontSize: "1.125rem",
                    fontWeight: 700,
                    color: theme.palette.text.primary,
                    mb: 3,
                  }}
                >
                  {text.documentDistribution}
                </Typography>
                <Box
                  sx={{
                    position: "relative",
                    display: "flex",
                    justifyContent: "center",
                    mb: 3,
                  }}
                >
                  <svg width="220" height="220" viewBox="0 0 220 220">
                    {donutArcs.map((arc, i) => (
                      <circle
                        key={i}
                        cx="110"
                        cy="110"
                        r="75"
                        fill="none"
                        stroke={arc.color}
                        strokeWidth="35"
                        strokeDasharray={`${arc.dash} ${circumference}`}
                        strokeDashoffset={arc.offset}
                        transform="rotate(-90 110 110)"
                      />
                    ))}
                  </svg>
                  <Box
                    sx={{
                      position: "absolute",
                      top: "50%",
                      left: "50%",
                      transform: "translate(-50%,-50%)",
                      textAlign: "center",
                    }}
                  >
                    <Typography
                      sx={{
                        fontSize: "0.75rem",
                        color: theme.palette.text.secondary,
                        mb: 0.5,
                      }}
                    >
                      {text.total}
                    </Typography>
                    <Typography
                      sx={{
                        fontSize: "1.875rem",
                        fontWeight: 700,
                        color: theme.palette.text.primary,
                      }}
                    >
                      {totalDonut.toLocaleString()}
                    </Typography>
                  </Box>
                </Box>
                <Box
                  sx={{ display: "flex", flexDirection: "column", gap: 1.5 }}
                >
                  {donutSegments.map((item, i) => (
                    <Box
                      key={i}
                      sx={{
                        display: "flex",
                        alignItems: "center",
                        justifyContent: "space-between",
                      }}
                    >
                      <Box
                        sx={{ display: "flex", alignItems: "center", gap: 1 }}
                      >
                        <Box
                          sx={{
                            width: 12,
                            height: 12,
                            bgcolor: item.color,
                            borderRadius: "50%",
                          }}
                        />
                        <Typography
                          sx={{
                            fontSize: "0.875rem",
                            color: theme.palette.text.secondary,
                          }}
                        >
                          {tk(item.label)}
                        </Typography>
                      </Box>
                      <Typography
                        sx={{
                          fontSize: "0.875rem",
                          fontWeight: 600,
                          color: theme.palette.text.primary,
                        }}
                      >
                        {item.value.toLocaleString()}
                      </Typography>
                    </Box>
                  ))}
                </Box>
              </Card>
            </Grid>
          )}

          <Grid item xs={12} lg={showDonut ? 8 : 12}>
            <Card
              sx={{
                bgcolor: theme.palette.background.paper,
                borderRadius: 4,
                p: 3,
                boxShadow: "0 1px 3px rgba(0,0,0,0.1)",
                border: `1px solid ${theme.palette.divider}`,
                height: "100%",
              }}
            >
              <Box
                sx={{
                  display: "flex",
                  justifyContent: "space-between",
                  alignItems: "center",
                  mb: 3,
                }}
              >
                <Typography
                  sx={{
                    fontSize: "1.125rem",
                    fontWeight: 700,
                    color: theme.palette.text.primary,
                  }}
                >
                  {text.documentsByMonth}
                </Typography>
                <Box
                  sx={{ px: 1.5, py: 0.5, bgcolor: "surface.badge", borderRadius: 2 }}
                >
                  <Typography
                    sx={{
                      fontSize: "0.875rem",
                      fontWeight: 600,
                      color: "#3B82F6",
                    }}
                  >
                    {appliedRange
                      ? `${appliedRange.from} — ${appliedRange.to}`
                      : userIsAdmin
                        ? (hijriMonthly?.hijriYear ?? currentHijriYear)
                        : currentHijriYear}
                  </Typography>
                </Box>
              </Box>

              {chartMonths.length === 0 ? (
                <Box
                  sx={{
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                    height: 288,
                  }}
                >
                  <Typography sx={{ color: theme.palette.text.secondary }}>
                    {text.noData}
                  </Typography>
                </Box>
              ) : (
                <Box sx={{ position: "relative", height: 320 }}>
                  <Box
                    sx={{
                      position: "absolute",
                      left: 0,
                      top: 0,
                      bottom: 32,
                      display: "flex",
                      flexDirection: "column",
                      justifyContent: "space-between",
                    }}
                  >
                    {yAxisSteps.map((v, i) => (
                      <Typography
                        key={i}
                        sx={{
                          fontSize: "0.65rem",
                          color: theme.palette.text.secondary,
                        }}
                      >
                        {v}
                      </Typography>
                    ))}
                  </Box>

                  <Box
                    sx={{
                      ml: 5,
                      height: "calc(100% - 32px)",
                      display: "flex",
                      alignItems: "flex-end",
                      gap: "4px",
                    }}
                  >
                    {chartMonths.map((month, idx) => (
                      <Box
                        key={idx}
                        sx={{
                          flex: 1,
                          display: "flex",
                          flexDirection: "column",
                          alignItems: "center",
                          height: "100%",
                          justifyContent: "flex-end",
                        }}
                      >
                        <Box
                          sx={{
                            width: "100%",
                            display: "flex",
                            alignItems: "flex-end",
                            justifyContent: "center",
                            gap: "1px",
                            height: "100%",
                          }}
                        >
                          {chartBars.map((bar, barIdx) => {
                            const val = (bar.data && bar.data[idx]) || 0;
                            const h =
                              maxBarValue > 0 ? (val / maxBarValue) * 100 : 0;
                            return (
                              <Box
                                key={barIdx}
                                title={`${month} — ${bar.label}: ${val}`}
                                sx={{
                                  flex: 1,
                                  bgcolor:
                                    h > 0 ? bar.color : theme.palette.divider,
                                  borderRadius: "3px 3px 0 0",
                                  height: h > 0 ? `${h}%` : "2px",
                                  transition: "height 0.4s ease",
                                  cursor: "pointer",
                                  "&:hover": { opacity: 0.75 },
                                }}
                              />
                            );
                          })}
                        </Box>
                      </Box>
                    ))}
                  </Box>

                  <Box sx={{ ml: 5, height: 32, display: "flex", gap: "4px" }}>
                    {chartMonths.map((month, idx) => (
                      <Box
                        key={idx}
                        sx={{
                          flex: 1,
                          display: "flex",
                          justifyContent: "center",
                          alignItems: "flex-end",
                        }}
                      >
                        <Typography
                          sx={{
                            fontSize: "0.6rem",
                            color: theme.palette.text.secondary,
                            textAlign: "center",
                          }}
                        >
                          {month}
                        </Typography>
                      </Box>
                    ))}
                  </Box>
                </Box>
              )}

              <Box
                sx={{
                  display: "flex",
                  justifyContent: "center",
                  flexWrap: "wrap",
                  gap: 2,
                  mt: 2,
                }}
              >
                {chartBars.map((bar, i) => (
                  <Box
                    key={i}
                    sx={{ display: "flex", alignItems: "center", gap: 0.75 }}
                  >
                    <Box
                      sx={{
                        width: 10,
                        height: 10,
                        bgcolor: bar.color,
                        borderRadius: "50%",
                      }}
                    />
                    <Typography
                      sx={{
                        fontSize: "0.8rem",
                        color: theme.palette.text.secondary,
                      }}
                    >
                      {bar.label}
                    </Typography>
                  </Box>
                ))}
              </Box>
            </Card>
          </Grid>
        </Grid>
      </Box>
    </Box>
  );
}
