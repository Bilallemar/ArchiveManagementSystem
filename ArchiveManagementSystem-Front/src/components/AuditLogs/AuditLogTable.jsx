import HistoryIcon from "@mui/icons-material/History";
import {
  Box,
  IconButton,
  LinearProgress,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TablePagination,
  TableRow,
  Tooltip,
  Typography,
} from "@mui/material";
import moment from "moment";
import { useTranslation } from "react-i18next";
import getAuditLogsTexts from "../../helpers/getAuditLogsTexts";
import { formatHijriDateForDisplay } from "../../utils/hijriDateUtils";

const ACTION_COLORS = {
  CREATE: "success.main",
  UPDATE: "info.main",
  DELETE: "error.main",
};

const AuditLogTable = ({
  logs,
  total,
  page,
  rowsPerPage,
  loading,
  onPageChange,
  onRowsPerPageChange,
  onHistory, // optional: shows a history button on each row
}) => {
  const { t, i18n } = useTranslation("adminAuditLogs");
  const texts = getAuditLogsTexts(t);
  const align = i18n.dir() === "rtl" ? "right" : "left";

  const headers = [
    texts.columns.time,
    texts.columns.user,
    texts.columns.action,
    texts.columns.section,
    texts.columns.record,
    texts.columns.details,
  ];

  return (
    <>
      <Box sx={{ height: 4 }}>{loading && <LinearProgress />}</Box>
      <TableContainer>
        <Table size="small" sx={{ minWidth: 900 }}>
          <TableHead>
            <TableRow>
              {headers.map((header) => (
                <TableCell
                  key={header}
                  align={align}
                  sx={{ fontWeight: 600, py: 1.5, whiteSpace: "nowrap" }}
                >
                  {header}
                </TableCell>
              ))}
              {onHistory && <TableCell />}
            </TableRow>
          </TableHead>
          <TableBody sx={{ opacity: loading ? 0.5 : 1 }}>
            {logs.length === 0 && !loading && (
              <TableRow>
                <TableCell colSpan={7} align="center" sx={{ py: 6 }}>
                  <Typography color="text.secondary">{texts.noData}</Typography>
                </TableCell>
              </TableRow>
            )}
            {logs.map((log) => (
              <TableRow key={log.id} hover>
                <TableCell align={align} sx={{ whiteSpace: "nowrap" }}>
                  {log.timestamp ? (
                    <Tooltip title={moment(log.timestamp).format("YYYY-MM-DD")}>
                      <Box sx={{ display: "inline-flex", gap: 1 }}>
                        <span>{formatHijriDateForDisplay(log.timestamp)}</span>
                        <Box component="span" sx={{ color: "text.secondary" }}>
                          {moment(log.timestamp).format("HH:mm")}
                        </Box>
                      </Box>
                    </Tooltip>
                  ) : (
                    texts.unknown
                  )}
                </TableCell>
                <TableCell align={align}>
                  {log.username || texts.unknown}
                </TableCell>
                <TableCell align={align}>
                  {/* Not a Chip: rtl.css paints every Chip blue */}
                  <Box
                    component="span"
                    sx={{
                      display: "inline-block",
                      px: 1.25,
                      py: 0.25,
                      border: 1,
                      borderRadius: 4,
                      fontSize: "0.8125rem",
                      whiteSpace: "nowrap",
                      color: ACTION_COLORS[log.action] || "text.secondary",
                    }}
                  >
                    {texts.actionName(log.action)}
                  </Box>
                </TableCell>
                <TableCell align={align}>
                  {texts.tableName(log.tableName)}
                </TableCell>
                <TableCell align={align}>
                  {log.recordId || texts.unknown}
                </TableCell>
                <TableCell
                  align={align}
                  sx={{ maxWidth: 360, wordBreak: "break-word" }}
                >
                  {log.recordContent || texts.unknown}
                </TableCell>
                {onHistory && (
                  <TableCell align="center" sx={{ width: 56 }}>
                    <Tooltip title={texts.button.history}>
                      <span>
                        <IconButton
                          size="small"
                          color="primary"
                          aria-label={texts.button.history}
                          disabled={!log.recordId || !log.tableName}
                          onClick={() => onHistory(log)}
                        >
                          <HistoryIcon fontSize="small" />
                        </IconButton>
                      </span>
                    </Tooltip>
                  </TableCell>
                )}
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </TableContainer>
      <TablePagination
        component="div"
        count={total}
        page={page}
        rowsPerPage={rowsPerPage}
        rowsPerPageOptions={[10, 25, 50, 100]}
        onPageChange={(_, newPage) => onPageChange(newPage)}
        onRowsPerPageChange={(e) => onRowsPerPageChange(Number(e.target.value))}
        labelRowsPerPage={texts.pagination.rowsPerPage}
        labelDisplayedRows={({ from, to, count }) =>
          texts.pagination.displayedRows({ from, to, count })
        }
      />
    </>
  );
};

export default AuditLogTable;
