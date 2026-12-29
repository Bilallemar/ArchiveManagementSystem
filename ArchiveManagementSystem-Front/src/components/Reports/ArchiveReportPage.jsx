import { Card, MenuItem, TextField, Typography } from "@mui/material";
import { useCallback, useMemo, useState } from "react";
import { useTranslation } from "react-i18next";
import getReportTexts from "../../helpers/getReportTexts";
import getSystemTexts from "../../helpers/getSystemTexts";
import api from "../../services/api";
import { formatHijriDateForDisplay } from "../../utils/hijriDateUtils";
import { BarList, ChartCard, PeriodChart, StatCards } from "./ReportCharts";
import ReportLayout, { ReportRow } from "./ReportLayout";
import ReportTable from "./ReportTable";
import { archiveCategories } from "./reportCategories";
import { 
  countBy,
  downloadExcel,
  groupByHijriPeriod,
  reportLanguage,
  topItems,
 } from "./reportUtils";
import { useReport } from "./useReport";

const isOutgoing = (row) => row.direction === "OUTGOING";

export default function ArchiveReportPage() {
  const { t, i18n } = useTranslation("reports");
  const { t: tSystem } = useTranslation("system");
  const texts = useMemo(() => getReportTexts(t), [t]);
  const { months } = getSystemTexts(tSystem).calendar;
  const [direction, setDirection] = useState("");

  const loadData = useCallback(
    async (range) =>
      (
        await api.get("/reports/archive/preview", {
          params: { ...range, direction: direction || undefined },
        })
      ).data,
    [direction],
  );
  const reportState = useReport(loadData, texts);
  const { report } = reportState;
  const data = report?.data;
  const rows = data?.rows ?? [];

  const categories = archiveCategories(data, texts);
  const chart = data
    ? groupByHijriPeriod([data], report.range, months)
    : { labels: [], values: [[]] };

  const columns = [
    {
      label: texts.colCategory,
      value: (row) =>
        row.category === "NASHARAT" ? texts.nasharat : texts.archive,
    },
    { label: texts.colLetterNo, value: (row) => row.docNo },
    { label: texts.colSender, value: (row) => row.senderOrgName },
    { label: texts.colReceiver, value: (row) => row.receiverOrgName },
    { label: texts.colDocType, value: (row) => row.docTypeName },
    {
      label: texts.colDirection,
      value: (row) =>
        row.direction && (isOutgoing(row) ? texts.outgoing : texts.incoming),
    },
    {
      label: texts.colSendDate,
      value: (row) => row.sendDate && formatHijriDateForDisplay(row.sendDate),
    },
    { label: texts.colRemarks, value: (row) => row.description },
  ];

  return (
    <ReportLayout
      title={texts.archiveTitle}
      texts={texts}
      reportState={reportState}
      isEmpty={!data?.total}
      onDownload={(range) =>
        downloadExcel(
          "/reports/archive",
          {
            ...range,
            direction: direction || undefined,
            lang: reportLanguage(i18n),
          },
          "archive-report.xlsx",
          texts,
        )
      }
      extraFilter={
        <TextField
          select
          label={texts.directionLabel}
          value={direction}
          onChange={(e) => setDirection(e.target.value)}
          InputLabelProps={{ shrink: true }}
          SelectProps={{ displayEmpty: true }}
          sx={{ width: 260 }}
        >
          <MenuItem value="">{texts.allDirections}</MenuItem>
          <MenuItem value="INCOMING">{texts.incoming}</MenuItem>
          <MenuItem value="OUTGOING">{texts.outgoing}</MenuItem>
        </TextField>
      }
    >
      <StatCards
        items={[{ label: texts.totalDocs, value: data?.total }, ...categories]}
      />
      <ChartCard title={chart.yearly ? texts.byYear : texts.byMonth}>
        <PeriodChart
          labels={chart.labels}
          series={[{ label: texts.totalDocs, values: chart.values[0] }]}
          emptyText={texts.noDataInSection}
        />
      </ChartCard>
      <ReportRow>
        <ChartCard title={texts.byCategory}>
          <BarList items={categories} emptyText={texts.noDataInSection} />
        </ChartCard>
        <ChartCard title={texts.topOrgs}>
          <BarList
            items={topItems(
              // the organization on the other side of the letter
              countBy(
                rows.map((row) =>
                  isOutgoing(row) ? row.receiverOrgName : row.senderOrgName,
                ),
              ),
              texts,
            )}
            emptyText={texts.noDataInSection}
          />
        </ChartCard>
      </ReportRow>
      <Card className="no-print" variant="outlined">
        <Typography variant="h6" sx={{ p: 2 }}>
          {texts.details}
        </Typography>
        <ReportTable columns={columns} rows={rows} texts={texts} />
      </Card>
    </ReportLayout>
  );
}
