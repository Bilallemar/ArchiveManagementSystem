import ClearIcon from "@mui/icons-material/Clear";
import RefreshIcon from "@mui/icons-material/Refresh";
import SearchIcon from "@mui/icons-material/Search";
import {
  Box,
  Button,
  Card,
  CardActionArea,
  InputAdornment,
  MenuItem,
  TextField,
  Typography,
} from "@mui/material";
import { useCallback, useEffect, useRef, useState } from "react";
import toast from "react-hot-toast";
import { useTranslation } from "react-i18next";
import { useNavigate, useSearchParams } from "react-router-dom";
import getAuditLogsTexts from "../../helpers/getAuditLogsTexts";
import { requestErrorText } from "../../helpers/getApiErrorText";
import {
  getAuditFilterOptions,
  getAuditSummary,
  searchAuditLogs,
} from "../../services/AuditLogApi";
import { convertHijriToGregorian } from "../../utils/hijriDateUtils";
import HijriDatePicker from "../HijriDatePicker";
import AuditLogTable from "./AuditLogTable";

const AdminAuditLogs = () => {
  const { t } = useTranslation("adminAuditLogs");
  const texts = getAuditLogsTexts(t);
  const navigate = useNavigate();

  // The filters live in the URL, so they are still there after
  // opening the history of a record and coming back.
  const [params, setParams] = useSearchParams();
  const value = (name) => params.get(name) || "";
  const page = Number(value("page")) || 0;
  const rowsPerPage = Number(value("size")) || 10;

  const [searchText, setSearchText] = useState(value("search"));
  const [logs, setLogs] = useState([]);
  const [total, setTotal] = useState(0);
  const [summary, setSummary] = useState({});
  const [options, setOptions] = useState({ usernames: [], tableNames: [] });
  const [loading, setLoading] = useState(true);
  const lastRequest = useRef(0);

  // Changing a filter goes back to the first page
  const setFilters = useCallback(
    (changes) =>
      setParams(
        (previous) => {
          const next = new URLSearchParams(previous);
          next.delete("page");
          Object.entries(changes).forEach(([name, v]) =>
            v ? next.set(name, v) : next.delete(name),
          );
          return next;
        },
        { replace: true },
      ),
    [setParams],
  );

  useEffect(() => {
    const timer = setTimeout(() => {
      if (searchText.trim() !== value("search")) {
        setFilters({ search: searchText.trim() });
      }
    }, 400);
    return () => clearTimeout(timer);
  }, [searchText]);

  const from = convertHijriToGregorian(value("from"));
  const to = convertHijriToGregorian(value("to"));
  const invalidRange = Boolean(from && to && from > to);
  const query = params.toString();

  const loadLogs = useCallback(async () => {
    if (invalidRange) return;
    const request = ++lastRequest.current;
    const filter = {
      username: value("username") || undefined,
      tableName: value("tableName") || undefined,
      search: value("search") || undefined,
      from: from || undefined,
      to: to || undefined,
    };
    setLoading(true);
    try {
      const [result, counts] = await Promise.all([
        searchAuditLogs({
          ...filter,
          action: value("action") || undefined,
          page,
          size: rowsPerPage,
        }),
        getAuditSummary(filter),
      ]);
      if (request !== lastRequest.current) return; // a newer filter is loading
      setLogs(result.content || []);
      setTotal(result.totalElements || 0);
      setSummary(counts || {});
    } catch (error) {
      if (request === lastRequest.current) {
        toast.error(requestErrorText(error, texts.error.fetchFailed));
      }
    } finally {
      if (request === lastRequest.current) setLoading(false);
    }
  }, [query]);

  useEffect(() => {
    loadLogs();
  }, [loadLogs]);

  useEffect(() => {
    getAuditFilterOptions()
      .then(setOptions)
      .catch(() => {}); // the list itself reports the error
  }, []);

  const clearFilters = () => {
    setSearchText("");
    setParams(value("size") ? { size: value("size") } : {}, { replace: true });
  };

  const hasFilter = [
    "search",
    "action",
    "tableName",
    "username",
    "from",
    "to",
  ].some((name) => params.has(name));

  const cards = [
    { action: "", label: texts.stats.totalLabel, count: summary.TOTAL, color: "primary.main" },
    { action: "CREATE", label: texts.stats.createLabel, count: summary.CREATE, color: "success.main" },
    { action: "UPDATE", label: texts.stats.updateLabel, count: summary.UPDATE, color: "info.main" },
    { action: "DELETE", label: texts.stats.deleteLabel, count: summary.DELETE, color: "error.main" },
  ];

  const renderSelect = (name, label, items, getLabel) => (
    <TextField
      select
      fullWidth
      label={label}
      value={value(name)}
      onChange={(e) => setFilters({ [name]: e.target.value })}
      InputLabelProps={{ shrink: true }}
      SelectProps={{ displayEmpty: true }}
    >
      <MenuItem value="">{texts.filters.all}</MenuItem>
      {/* keeps a value from the URL valid while the options load */}
      {[...new Set([...items, value(name)])].filter(Boolean).map((item) => (
        <MenuItem key={item} value={item}>
          {getLabel ? getLabel(item) : item}
        </MenuItem>
      ))}
    </TextField>
  );

  return (
    <Box sx={{ p: 3 }}>
      <Box
        sx={{
          display: "flex",
          justifyContent: "space-between",
          alignItems: "center",
          gap: 2,
          mb: 3,
        }}
      >
        <Typography variant="h5" fontWeight={700}>
          {texts.title}
        </Typography>
        <Button
          variant="outlined"
          startIcon={<RefreshIcon />}
          onClick={loadLogs}
          disabled={loading}
        >
          {texts.filters.refresh}
        </Button>
      </Box>

      {/* Counts; a click filters by that action */}
      <Box
        sx={{
          display: "grid",
          gridTemplateColumns: { xs: "1fr 1fr", md: "repeat(4, 1fr)" },
          gap: 2,
          mb: 3,
        }}
      >
        {cards.map(({ action, label, count, color }) => {
          const selected = value("action") === action;
          return (
            <Card
              key={action || "ALL"}
              variant="outlined"
              sx={{ borderColor: selected ? color : "divider" }}
            >
              <CardActionArea
                sx={{ p: 2 }}
                aria-pressed={selected}
                onClick={() => setFilters({ action })}
              >
                <Typography variant="body2" color="text.secondary">
                  {label}
                </Typography>
                <Typography variant="h5" fontWeight={700} sx={{ color }}>
                  {count ?? "—"}
                </Typography>
              </CardActionArea>
            </Card>
          );
        })}
      </Box>

      <Card variant="outlined">
        <Box
          sx={{
            p: 2,
            display: "grid",
            gridTemplateColumns: {
              xs: "1fr",
              sm: "1fr 1fr",
              lg: "repeat(3, 1fr)",
            },
            gap: 2,
          }}
        >
          <TextField
            fullWidth
            label={texts.filters.search}
            value={searchText}
            onChange={(e) => setSearchText(e.target.value)}
            InputLabelProps={{ shrink: true }}
            InputProps={{
              startAdornment: (
                <InputAdornment position="start">
                  <SearchIcon />
                </InputAdornment>
              ),
            }}
          />
          {renderSelect("username", texts.columns.user, options.usernames)}
          {renderSelect(
            "tableName",
            texts.columns.section,
            options.tableNames,
            texts.tableName,
          )}
          <HijriDatePicker
            label={texts.filters.from}
            value={value("from")}
            onChange={(date) => setFilters({ from: date })}
          />
          <HijriDatePicker
            label={texts.filters.to}
            value={value("to")}
            onChange={(date) => setFilters({ to: date })}
            error={invalidRange}
            helperText={invalidRange ? texts.filters.invalidRange : ""}
          />
          <Button
            startIcon={<ClearIcon />}
            onClick={clearFilters}
            disabled={!hasFilter && !searchText}
            sx={{ justifySelf: "start", height: 56 }}
          >
            {texts.filters.clear}
          </Button>
        </Box>

        <AuditLogTable
          logs={logs}
          total={total}
          page={page}
          rowsPerPage={rowsPerPage}
          loading={loading}
          onPageChange={(newPage) => {
            const next = new URLSearchParams(params);
            next.set("page", newPage);
            setParams(next, { replace: true });
          }}
          onRowsPerPageChange={(size) => setFilters({ size: String(size) })}
          onHistory={(log) =>
            navigate(
              `/admin/audit-logs/${log.recordId}?table=${encodeURIComponent(log.tableName)}`,
            )
          }
        />
      </Card>
    </Box>
  );
};

export default AdminAuditLogs;
