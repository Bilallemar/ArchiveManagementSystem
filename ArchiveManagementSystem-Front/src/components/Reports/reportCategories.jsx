// Categories of each department's report, used by its own page
// and by the overall report of the admin

export const archiveCategories = (data, texts) => [
  { label: texts.incoming, value: data?.totalIncoming },
  { label: texts.outgoing, value: data?.totalOutgoing },
  { label: texts.nasharat, value: data?.totalNasharat },
];

export const hifziyaCategories = (data, texts) => [
  { label: texts.sawanih, value: data?.totalSawanih },
  { label: texts.hazari, value: data?.totalHazari },
  { label: texts.indraj, value: data?.totalIndraj },
  { label: texts.incoming, value: data?.totalWaradaSaderaIncoming },
  { label: texts.outgoing, value: data?.totalWaradaSaderaOutgoing },
  { label: texts.minotMakatib, value: data?.totalMinotMakatib },
  { label: texts.mosawaba, value: data?.totalMosawaba },
  { label: texts.yadasht, value: data?.totalYadasht },
];

export const makhzanCategories = (data, texts) => [
  { label: texts.receipts, value: data?.totalReceipts },
  { label: texts.incoming, value: data?.totalWarada },
  { label: texts.outgoing, value: data?.totalSadera },
  { label: texts.annualReports, value: data?.totalAnnualReports },
  { label: texts.submissionReports, value: data?.totalSubmissionReports },
];
