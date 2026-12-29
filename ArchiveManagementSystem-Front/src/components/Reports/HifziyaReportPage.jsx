import { useMemo } from "react";
import { useTranslation } from "react-i18next";
import getReportTexts from "../../helpers/getReportTexts";
import getSystemTexts from "../../helpers/getSystemTexts";
import api from "../../services/api";
import { BarList, ChartCard, PeriodChart, StatCards } from "./ReportCharts";
import ReportLayout, { ReportRow } from "./ReportLayout";
import { hifziyaCategories } from "./reportCategories";
import { 
  downloadExcel,
  groupByHijriPeriod,
  reportLanguage,
  topItems,
 } from "./reportUtils";
import { useReport } from "./useReport";

const loadData = async (range) =>
  (await api.get("/reports/hifziya/preview", { params: range })).data;

export default function HifziyaReportPage() {
  const { t, i18n } = useTranslation("reports");
  const { t: tSystem } = useTranslation("system");
  const texts = useMemo(() => getReportTexts(t), [t]);
  const { months } = getSystemTexts(tSystem).calendar;
  const reportState = useReport(loadData, texts);
  const { report } = reportState;
  const data = report?.data;

  const categories = hifziyaCategories(data, texts);
  const chart = data
    ? groupByHijriPeriod([data], report.range, months)
    : { labels: [], values: [[]] };

  return (
    <ReportLayout
      title={texts.hifziyaTitle}
      texts={texts}
      reportState={reportState}
      isEmpty={!data?.grandTotal}
      onDownload={(range) =>
        downloadExcel(
          "/reports/hifziya",
          { ...range, lang: reportLanguage(i18n) },
          "hifziya-report.xlsx",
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
      <ReportRow>
        <ChartCard title={texts.byCategory}>
          <BarList items={categories} emptyText={texts.noDataInSection} />
        </ChartCard>
        <ChartCard title={texts.topOrgs}>
          <BarList
            items={topItems(data?.byOrg, texts)}
            emptyText={texts.noDataInSection}
          />
        </ChartCard>
      </ReportRow>
    </ReportLayout>
  );
}
