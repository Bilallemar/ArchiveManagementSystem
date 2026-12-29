// src/utils/getAuditLogsTexts.js
const getAuditLogsTexts = (t) => ({
  // Page / Titles
  title: t("title"),
  description: t("description"),

  // Statistics Cards
  stats: {
    create: t("stats.create"),
    createLabel: t("stats.create.label"),
    update: t("stats.update"),
    updateLabel: t("stats.update.label"),
    delete: t("stats.delete"),
    deleteLabel: t("stats.delete.label"),
    total: t("stats.total"),
    totalLabel: t("stats.total.label"),
  },

  // Table Headers
  table: {
    action: t("table.action"),
    username: t("table.username"),
    tableModel: t("table.tableModel"),
    recordId: t("table.recordId"),
    content: t("table.content"),
    timestamp: t("table.timestamp"),
    actions: t("table.actions"),
  },

  // Buttons & Actions
  button: {
    view: t("button.view"),
    history: t("button.history"),
  },

  columns: {
    time: t("columns.time"),
    user: t("columns.user"),
    action: t("columns.action"),
    section: t("columns.section"),
    record: t("columns.record"),
    details: t("columns.details"),
  },

  filters: {
    title: t("filters.title"),
    search: t("filters.search"),
    all: t("filters.all"),
    from: t("filters.from"),
    to: t("filters.to"),
    clear: t("filters.clear"),
    refresh: t("filters.refresh"),
    invalidRange: t("filters.invalidRange"),
  },

  // A value without a translation is shown as it is stored
  actionName: (action) => t(`actionNames.${action}`, action || "—"),
  tableName: (table) => t(`tableNames.${table}`, table || "—"),
  historyTitle: (opts) => t("historyTitle", opts),
  back: t("back"),

  // States & Messages
  unknown: t("unknown"),
  noData: t("noData"),
  loading: t("loading"),

  // Errors
  error: {
    fetchFailed: t("error.fetchFailed"),
  },

  // Pagination
  pagination: {
    rowsPerPage: t("pagination.rowsPerPage"),
    displayedRows: (opts) => t("pagination.displayedRows", opts),
  },
});

export default getAuditLogsTexts;
