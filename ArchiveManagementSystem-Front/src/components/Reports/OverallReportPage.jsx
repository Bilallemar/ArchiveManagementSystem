import DownloadIcon from "@mui/icons-material/Download";
import { Box, Button } from "@mui/material";
import { useMemo } from "react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router-dom";
import getReportTexts from "../../helpers/getReportTexts";
import getSystemTexts from "../../helpers/getSystemTexts";
import api from "../../services/api";
import { BarList, ChartCard, PeriodChart, StatCards } from "./ReportCharts";
import ReportLayout, { ReportRow } from "./ReportLayout";
import {
  archiveCategories,
  hifziyaCategories,
  makhzanCategories,
} from "./reportCategories";
import { 
  downloadExcel,
  groupByHijriPeriod,
  reportLanguage,
 } from "./reportUtils";
import { useReport } from "./useReport";

const DEPARTMENTS = ["archive", "hifziya", "makhzan"];

const CATEGORIES = {
  archive: archiveCategories,
  hifziya: hifziyaCategories,
  makhzan: makhzanCategories,
};

// The same numbers as the report of each department, so they always agree
const loadData = (range) =>
  Promise.all(
    DEPARTMENTS.map(
      async (name) =>
        (await api.get(`/reports/${name}/preview`, { params: range })).data,
    ),
  );

export default function OverallReportPage() {
  const { t, i18n } = useTranslation("reports");
  const { t: tSystem } = useTranslation("system");
  const texts = useMemo(() => getReportTexts(t), [t]);
  const { months } = getSystemTexts(tSystem).calendar;
  const reportState = useReport(loadData, texts);
  const { report } = reportState;

  const departments = DEPARTMENTS.map((name, i) => {
    const data = report?.data[i];
    return {
      name,
      data,
      label: texts.departments[name],
      total: data?.grandTotal ?? data?.total ?? 0,
    };
  });
  const total = departments.reduce((sum, d) => sum + d.total, 0);
  const chart = report
    ? groupByHijriPeriod(report.data, report.range, months)
    : { labels: [], values: [[], [], []] };

  return (
    <ReportLayout
      title={texts.overviewTitle}
      texts={texts}
      reportState={reportState}
      isEmpty={total === 0}
    >
      <StatCards
        items={[
          { label: texts.totalDocs, value: total },
          ...departments.map((d, i) => ({
            label: d.label,
            value: d.total,
            series: i,
          })),
        ]}
      />
      <ChartCard title={texts.byMonthDepartments}>
        <PeriodChart
          labels={chart.labels}
          series={departments.map((d, i) => ({
            label: d.label,
            values: chart.values[i],
          }))}
          emptyText={texts.noDataInSection}
        />
      </ChartCard>
      <ReportRow columns={3}>
        {departments.map(({ name, label, data }, i) => (
          <ChartCard key={name} title={label}>
            <BarList
              items={CATEGORIES[name](data, texts)}
              emptyText={texts.noDataInSection}
              series={i}
            />
            <Box className="no-print" sx={{ display: "flex", gap: 1, mt: 2 }}>
              <Button size="small" component={Link} to={`/reports/${name}`}>
                {texts.openReport}
              </Button>
              <Button
                size="small"
                startIcon={<DownloadIcon />}
                onClick={() =>
                  downloadExcel(
                    `/reports/${name}`,
                    { ...report.range, lang: reportLanguage(i18n) },
                    `${name}-report.xlsx`,
                    texts,
                  )
                }
              >
                Excel
              </Button>
            </Box>
          </ChartCard>
        ))}
      </ReportRow>
    </ReportLayout>
  );
}
