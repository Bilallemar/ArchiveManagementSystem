import { Box, Card } from "@mui/material";
import { useEffect, useState } from "react";
import toast from "react-hot-toast";
import { useTranslation } from "react-i18next";
import { useNavigate, useParams, useSearchParams } from "react-router-dom";
import { requestErrorText } from "../../helpers/getApiErrorText";
import getAuditLogsTexts from "../../helpers/getAuditLogsTexts";
import { searchAuditLogs } from "../../services/AuditLogApi";
import PageHeader from "../PageHeader";
import AuditLogTable from "./AuditLogTable";

// All changes of one record. The table name is needed too, because
// records of different tables can have the same number.
const AuditLogsDetails = () => {
  const { recordId } = useParams();
  const [params] = useSearchParams();
  const tableName = params.get("table") || "";
  const navigate = useNavigate();
  const { t } = useTranslation("adminAuditLogs");
  const texts = getAuditLogsTexts(t);

  const [logs, setLogs] = useState([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(0);
  const [rowsPerPage, setRowsPerPage] = useState(10);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    setLoading(true);
    searchAuditLogs({
      recordId,
      tableName: tableName || undefined,
      page,
      size: rowsPerPage,
    })
      .then((result) => {
        if (!active) return;
        setLogs(result.content || []);
        setTotal(result.totalElements || 0);
      })
      .catch((error) => {
        if (active) {
          toast.error(requestErrorText(error, texts.error.fetchFailed));
        }
      })
      .finally(() => active && setLoading(false));
    return () => {
      active = false;
    };
  }, [recordId, tableName, page, rowsPerPage]);

  return (
    <Box sx={{ p: 3 }}>
      <PageHeader
        title={texts.historyTitle({
          section: texts.tableName(tableName),
          recordId,
        })}
        backLabel={texts.back}
        onBack={() => navigate(-1)}
      />
      <Card variant="outlined">
        <AuditLogTable
          logs={logs}
          total={total}
          page={page}
          rowsPerPage={rowsPerPage}
          loading={loading}
          onPageChange={setPage}
          onRowsPerPageChange={(size) => {
            setRowsPerPage(size);
            setPage(0);
          }}
        />
      </Card>
    </Box>
  );
};

export default AuditLogsDetails;
