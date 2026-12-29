import {
  Box,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TablePagination,
  TableRow,
  Typography,
} from "@mui/material";
import { useEffect, useState } from "react";
import { useTranslation } from "react-i18next";

/**
 * Detailed list of a report, shown page by page.
 * columns: [{ label, value: (row) => text }]
 */
const ReportTable = ({ columns, rows, texts }) => {
  const { i18n } = useTranslation("reports");
  const align = i18n.dir() === "rtl" ? "right" : "left";
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);

  useEffect(() => setPage(0), [rows]);

  if (rows.length === 0) {
    return (
      <Box sx={{ p: 4, textAlign: "center" }}>
        <Typography color="text.secondary">{texts.noDataInSection}</Typography>
      </Box>
    );
  }

  const start = page * rowsPerPage;
  return (
    <>
      <TableContainer>
        <Table size="small" sx={{ minWidth: 800 }}>
          <TableHead>
            <TableRow sx={{ bgcolor: "surface.header" }}>
              <TableCell align={align}>{texts.colNo}</TableCell>
              {columns.map((column) => (
                <TableCell
                  key={column.label}
                  align={align}
                  sx={{ fontWeight: 600, py: 1.5 }}
                >
                  {column.label}
                </TableCell>
              ))}
            </TableRow>
          </TableHead>
          <TableBody>
            {rows.slice(start, start + rowsPerPage).map((row, index) => (
              <TableRow key={start + index} hover>
                <TableCell align={align}>{start + index + 1}</TableCell>
                {columns.map((column) => (
                  <TableCell
                    key={column.label}
                    align={align}
                    sx={{ maxWidth: 280, wordBreak: "break-word" }}
                  >
                    {column.value(row) || "—"}
                  </TableCell>
                ))}
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </TableContainer>
      <TablePagination
        component="div"
        count={rows.length}
        page={page}
        rowsPerPage={rowsPerPage}
        rowsPerPageOptions={[10, 25, 50, 100]}
        onPageChange={(_, newPage) => setPage(newPage)}
        onRowsPerPageChange={(e) => {
          setRowsPerPage(Number(e.target.value));
          setPage(0);
        }}
        labelRowsPerPage={texts.rowsPerPage}
        labelDisplayedRows={texts.displayedRows}
      />
    </>
  );
};

export default ReportTable;
