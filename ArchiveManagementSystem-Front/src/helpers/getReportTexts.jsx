// src/helpers/reports/getReportTexts.js
const getReportTexts = (t) => ({
  // Shared filter / actions
  filterRange: t("filterRange"),
  filterQuarter: t("filterQuarter"),
  yearHijri: t("yearHijri"),
  quarter: t("quarter"),
  quarterLabel: (n) => t(`quarters.${n}`),
  startDate: t("startDate"),
  endDate: t("endDate"),
  search: t("search"),
  loading: t("loading"),
  reset: t("reset"),
  download: t("download"),
  close: t("close"),

  // Messages
  downloadSuccess: t("downloadSuccess"),
  previewError: t("previewError"),
  downloadError: t("downloadError"),
  noDocsFound: t("noDocsFound"),
  noDataInSection: t("noDataInSection"),

  // Shared words
  totalDocs: t("totalDocs"),
  incoming: t("incoming"),
  outgoing: t("outgoing"),
  nasharat: t("nasharat"),
  archive: t("archive"),

  // Shared table columns
  colNo: t("colNo"),
  colRemarks: t("colRemarks"),
  colDirection: t("colDirection"),
  colDocType: t("colDocType"),
  colLetterNo: t("colLetterNo"),
  colOrg: t("colOrg"),

  // Archive report
  archiveTitle: t("archiveTitle"),
  archiveHint: t("archiveHint"),
  allDirections: t("allDirections"),
  directionLabel: t("directionLabel"),
  colCategory: t("colCategory"),
  colSender: t("colSender"),
  colReceiver: t("colReceiver"),
  colSendDate: t("colSendDate"),

  // Hifziya report
  hifziyaTitle: t("hifziyaTitle"),
  hifziyaReady: t("hifziyaReady"),
  totalLabel: t("totalLabel"),
  sawanih: t("sawanih"),
  hazari: t("hazari"),
  indraj: t("indraj"),
  minotMakatib: t("minotMakatib"),
  mosawaba: t("mosawaba"),
  yadasht: t("yadasht"),

  // Makhzan report
  makhzanTitle: t("makhzanTitle"),
  makhzanHint: t("makhzanHint"),
  receipts: t("receipts"),
  waradaSadera: t("waradaSadera"),
  annualReports: t("annualReports"),
  submissionReports: t("submissionReports"),
  colDocNo: t("colDocNo"),
  colDepartment: t("colDepartment"),
  colLetterDateHijri: t("colLetterDateHijri"),
  colSubjectType: t("colSubjectType"),
  colSerial: t("colSerial"),
  colDateHijri: t("colDateHijri"),
  colSummary: t("colSummary"),
  colProvince: t("colProvince"),
  colDistrict: t("colDistrict"),
  colYearHijri: t("colYearHijri"),
  colDocKind: t("colDocKind"),
  colSummaryWaseqa: t("colSummaryWaseqa"),

  // Report layout and charts
  filterYear: t("filterYear"),
  show: t("show"),
  print: t("print"),
  downloadExcel: t("downloadExcel"),
  period: t("period"),
  generatedOn: t("generatedOn"),
  allTime: t("allTime"),
  fromDate: (date) => t("fromDate", { date }),
  toDate: (date) => t("toDate", { date }),
  yearPeriod: (year) => t("yearPeriod", { year }),
  invalidRange: t("invalidRange"),
  byCategory: t("byCategory"),
  byMonth: t("byMonth"),
  byYear: t("byYear"),
  topOrgs: t("topOrgs"),
  byProvince: t("byProvince"),
  other: t("other"),
  unknown: t("unknown"),
  details: t("details"),
  openReport: t("openReport"),
  rowsPerPage: t("rowsPerPage"),
  displayedRows: (range) => t("displayedRows", range),

  // Overall report (admin)
  overviewTitle: t("overviewTitle"),
  byMonthDepartments: t("byMonthDepartments"),
  departments: {
    archive: t("departments.archive"),
    hifziya: t("departments.hifziya"),
    makhzan: t("departments.makhzan"),
  },

  // Narrative dialog
  narrativeDefaultTitle: t("narrativeDefaultTitle"),
  introduction: t("introduction"),
  conclusion: t("conclusion"),
  generating: t("generating"),
  noReportData: t("noReportData"),
});

export default getReportTexts;