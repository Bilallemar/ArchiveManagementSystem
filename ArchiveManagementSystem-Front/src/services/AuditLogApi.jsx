import api from "./api";

// One page of logs, newest first
export const searchAuditLogs = async (params) =>
  (await api.get("/audit", { params })).data;

// Number of logs per action: { CREATE, UPDATE, DELETE, TOTAL }
export const getAuditSummary = async (params) =>
  (await api.get("/audit/summary", { params })).data;

// { usernames: [], tableNames: [] }
export const getAuditFilterOptions = async () =>
  (await api.get("/audit/filters")).data;
