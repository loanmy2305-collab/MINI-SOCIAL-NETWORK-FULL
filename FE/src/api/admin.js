import { apiDelete, apiGet, apiPost, apiPut, pageParams } from "./apiResponse";

export const getAdminDashboard = (params = {}) => apiGet("/admin/dashboard", { params });

export const getAdminUsers = ({ q, role, active, page = 0, size = 20 } = {}) =>
  apiGet("/admin/users", {
    params: {
      ...pageParams({ page, size }),
      ...(q ? { q } : {}),
      ...(role ? { role } : {}),
      ...(active === true || active === false ? { active } : {}),
    },
  });

export const suspendUser = (userId, reason) =>
  apiPost(`/admin/users/${userId}/suspend`, { reason });

export const activateUser = (userId, reason) =>
  apiPost(`/admin/users/${userId}/activate`, { reason });

export const warnUser = (userId, reason) =>
  apiPost(`/admin/users/${userId}/warnings`, { reason });

export const resetUserPassword = (userId, reason) =>
  apiPost(`/admin/users/${userId}/reset-password`, { reason });

export const deleteAdminUser = (userId, reason) =>
  apiPost(`/admin/users/${userId}/delete`, { reason });

export const getAdminAuditLogs = ({ action, page = 0, size = 20 } = {}) =>
  apiGet("/admin/audit-logs", {
    params: {
      ...pageParams({ page, size }),
      ...(action ? { action } : {}),
    },
  });
export const getReports = (params = {}) => apiGet("/admin/reports", { params: pageParams(params) });
export const assignReport = (reportId, assigneeAdminId) =>
  apiPut(`/admin/reports/${reportId}/assignment`, { assigneeAdminId });
export const resolveReport = (reportId, note) => apiPut(`/admin/reports/${reportId}/resolve`, note ? { note } : undefined);
export const dismissReport = (reportId, note) => apiPut(`/admin/reports/${reportId}/dismiss`, note ? { note } : undefined);
export const deleteReport = (reportId) => apiDelete(`/admin/reports/${reportId}`);
export const deleteReportedPost = (postId) => apiDelete(`/admin/reports/posts/${postId}`);
export const deleteReportedComment = (commentId) => apiDelete(`/admin/reports/comments/${commentId}`);
