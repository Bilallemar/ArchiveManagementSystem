import { Card, Tab, Tabs } from "@mui/material";
import { useMemo, useState } from "react";
import { useTranslation } from "react-i18next";
import getReportTexts from "../../helpers/getReportTexts";
import getSystemTexts from "../../helpers/getSystemTexts";
import api from "../../services/api";
import { formatHijriDateForDisplay } from "../../utils/hijriDateUtils";
import { BarList, ChartCard, PeriodChart, StatCards } from "./ReportCharts";
import ReportLayout, { ReportRow } from "./ReportLayout";
import ReportTable from "./ReportTable";
import { makhzanCategories } from "./reportCategories";
import { 
  countBy,
  downloadExcel,
  groupByHijriPeriod,
  reportLanguage,
  topItems,
 } from "./reportUtils";
import { useReport } from "./useReport";

const loadData = async (range) =>
  (await api.get("/reports/makhzan/preview", { params: range })).data;

const hijriDate = (date) => date && formatHijriDateForDisplay(date);

export default function MakhzanReportPage() {
  const { t, i18n } = useTranslation("reports");
  const { t: tSystem } = useTranslation("system");
  const texts = useMemo(() => getReportTexts(t), [t]);
  const { months } = getSystemTexts(tSystem).calendar;
  const [tab, setTab] = useState(0);
  const reportState = useReport(loadData, texts);
  const { report } = reportState;
  const data = report?.data;

  const receipts = data?.receiptRows ?? [];
  const waradaSadera = data?.waradaSaderaRows ?? [];
  const annual = data?.annualReportRows ?? [];
  const submission = data?.submissionReportRows ?? [];

  const categories = makhzanCategories(data, texts);
  const chart = data
    ? groupByHijriPeriod([data], report.range, months)
    : { labels: [], values: [[]] };

  const provinceColumns = [
    { label: texts.colProvince, value: (row) => row.provinceName },
    { label: texts.colDistrict, value: (row) => row.districtName },
    { label: texts.colYearHijri, value: (row) => row.year },
    { label: texts.colDocKind, value: (row) => row.docTypeName },
    { label: texts.colSummaryWaseqa, value: (row) => row.summaryWaseqa },
    { label: texts.colRemarks, value: (row) => row.description },
  ];

  const sections = [
    {
      label: texts.receipts,
      rows: receipts,
      columns: [
        { label: texts.colDocNo, value: (row) => row.docNo },
        { label: texts.colDepartment, value: (row) => row.department },
        { label: texts.colOrg, value: (row) => row.orgName },
        { label: texts.colLetterNo, value: (row) => row.letterNo },
        {
          label: texts.colLetterDateHijri,
          value: (row) => hijriDate(row.letterDate),
        },
        { label: texts.colSubjectType, value: (row) => row.subjectType },
        { label: texts.colRemarks, value: (row) => row.description },
      ],
    },
    {
      label: texts.waradaSadera,
      rows: waradaSadera,
      columns: [
        { label: texts.colSerial, value: (row) => row.no },
        { label: texts.colOrg, value: (row) => row.orgName },
        { label: texts.colLetterNo, value: (row) => row.letterNumber },
        { label: texts.colDateHijri, value: (row) => hijriDate(row.date) },
        {
          label: texts.colDirection,
          value: (row) =>
            row.direction === "OUTGOING" ? texts.outgoing : texts.incoming,
        },
        { label: texts.colSubjectType, value: (row) => row.subjectType },
        { label: texts.colSummary, value: (row) => row.summary },
        { label: texts.colRemarks, value: (row) => row.description },
      ],
    },
    { label: texts.annualReports, rows: annual, columns: provinceColumns },
    {
      label: texts.submissionReports,
      rows: submission,
      columns: provinceColumns,
    },
  ];

  return (
    <ReportLayout
      title={texts.makhzanTitle}
      texts={texts}
      reportState={reportState}
      isEmpty={!data?.grandTotal}
      onDownload={(range) =>
        downloadExcel(
          "/reports/makhzan",
          { ...range, lang: reportLanguage(i18n) },
          "makhzan-report.xlsx",
          texts,
        )
      }
    >
      <StatCards
        items={[
          { label: texts.totalDocs, value: data?.grandTotal },
          ...categories,
        ]}
      />
      <ChartCard title={chart.yearly ? texts.byYear : texts.byMonth}>
        <PeriodChart
          labels={chart.labels}
          series={[{ label: texts.totalDocs, values: chart.values[0] }]}
          emptyText={texts.noDataInSection}
        />
      </ChartCard>
      <ReportRow columns={3}>
        <ChartCard title={texts.byCategory}>
          <BarList items={categories} emptyText={texts.noDataInSection} />
        </ChartCard>
        <ChartCard title={texts.topOrgs}>
          <BarList
            items={topItems(
              countBy(
                [
                  ...receipts,
                  // for outgoing letters this name is our own office
                  ...waradaSadera.filter((row) => row.direction !== "OUTGOING"),
                ].map((row) => row.orgName),
              ),
              texts,
            )}
            emptyText={texts.noDataInSection}
          />
        </ChartCard>
        <ChartCard title={texts.byProvince}>
          <BarList
            items={topItems(
              countBy([...annual, ...submission].map((row) => row.provinceName)),
              texts,
            )}
            emptyText={texts.noDataInSection}
          />
        </ChartCard>
      </ReportRow>
      <Card className="no-print" variant="outlined">
        <Tabs
          value={tab}
          onChange={(_, newTab) => setTab(newTab)}
          variant="scrollable"
          scrollButtons="auto"
          sx={{ borderBottom: 1, borderColor: "divider" }}
        >
          {sections.map(({ label, rows }) => (
            <Tab key={label} label={`${label} (${rows.length})`} />
          ))}
        </Tabs>
        <ReportTable
          key={tab}
          columns={sections[tab].columns}
          rows={sections[tab].rows}
          texts={texts}
        />
      </Card>
    </ReportLayout>
  );
}
