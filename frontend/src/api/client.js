const API_BASE = import.meta.env.VITE_API_BASE_URL || "";

export class ApiErrorResponse extends Error {
  constructor(status, message, fieldErrors = null, raw = null) {
    super(message || `Request failed with status ${status}`);
    this.status = status;
    this.fieldErrors = fieldErrors;
    this.raw = raw;
  }
}

async function request(path, { method = "GET", body = null, token = null } = {}) {
  const headers = { Accept: "application/json" };
  if (body !== null) {
    headers["Content-Type"] = "application/json";
  }
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  const res = await fetch(`${API_BASE}${path}`, {
    method,
    headers,
    body: body !== null ? JSON.stringify(body) : undefined,
  });

  if (res.status === 204) {
    return null;
  }

  const text = await res.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    data = { message: text || `HTTP ${res.status}` };
  }

  if (!res.ok) {
    throw new ApiErrorResponse(
      res.status,
      data?.message || `HTTP ${res.status} error`,
      data?.fieldErrors || null,
      data
    );
  }

  return data;
}

export const api = {
  getAuthConfig: () => request("/api/auth/config"),
  loginWithGoogle: (idToken) =>
    request("/api/auth/google", { method: "POST", body: { idToken } }),
  getMe: (token) => request("/api/auth/me", { token }),

  // Normal User endpoint
  getMyFees: (token) => request("/api/my/fees", { token }),

  // Admin endpoints (Accounts Department)
  listDomains: (token) => request("/api/admin/domains", { token }),
  listStudents: (token, params = {}) => {
    const qs = new URLSearchParams();
    if (params.domainId) qs.set("domainId", params.domainId);
    if (params.search) qs.set("search", params.search);
    const suffix = qs.toString() ? `?${qs.toString()}` : "";
    return request(`/api/admin/students${suffix}`, { token });
  },
  listBills: (token) => request("/api/admin/bills", { token }),
  listStudentBills: (token, params = {}) => {
    const qs = new URLSearchParams();
    if (params.domainId) qs.set("domainId", params.domainId);
    if (params.studentId) qs.set("studentId", params.studentId);
    if (params.billId) qs.set("billId", params.billId);
    if (params.status && params.status !== "ALL") qs.set("status", params.status);
    if (params.search) qs.set("search", params.search);
    const suffix = qs.toString() ? `?${qs.toString()}` : "";
    return request(`/api/admin/student-bills${suffix}`, { token });
  },
  createStudentFee: (token, payload) =>
    request("/api/admin/fees/student", { method: "POST", body: payload, token }),
  createDomainFee: (token, payload) =>
    request("/api/admin/fees/domain", { method: "POST", body: payload, token }),
  assignBillToStudent: (token, billId, studentId) =>
    request(`/api/admin/bills/${billId}/assign-student/${studentId}`, {
      method: "POST",
      token,
    }),
  updateStudentFee: (token, studentBillId, payload) =>
    request(`/api/admin/student-bills/${studentBillId}`, {
      method: "PUT",
      body: payload,
      token,
    }),
  updateBill: (token, billId, payload) =>
    request(`/api/admin/bills/${billId}`, {
      method: "PUT",
      body: payload,
      token,
    }),
  deleteStudentFee: (token, studentBillId) =>
    request(`/api/admin/student-bills/${studentBillId}`, {
      method: "DELETE",
      token,
    }),
  deleteBill: (token, billId) =>
    request(`/api/admin/bills/${billId}`, { method: "DELETE", token }),
};
