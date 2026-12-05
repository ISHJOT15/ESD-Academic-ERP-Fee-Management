import React, { useCallback, useEffect, useMemo, useState } from "react";
import { api } from "../api/client.js";
import { formatCurrency, formatDate } from "../utils/format.js";
import { FeeModal } from "./FeeModal.jsx";

function StatusBadge({ status, overdue }) {
  if (overdue && status !== "PAID") {
    return (
      <span className="status-pill status-pill--overdue">
        {status} · OVERDUE
      </span>
    );
  }
  const mod = status ? status.toLowerCase() : "unpaid";
  return <span className={`status-pill status-pill--${mod}`}>{status}</span>;
}

export function AdminDashboard({ token }) {
  const [activeTab, setActiveTab] = useState("ledger");
  const [domains, setDomains] = useState([]);
  const [students, setStudents] = useState([]);
  const [bills, setBills] = useState([]);
  const [studentBills, setStudentBills] = useState([]);
  const [loading, setLoading] = useState(true);

  const [search, setSearch] = useState("");
  const [domainFilter, setDomainFilter] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");

  const [banner, setBanner] = useState(null);
  const [modalState, setModalState] = useState(null);
  const [submitting, setSubmitting] = useState(false);
  const [modalError, setModalError] = useState(null);
  const [modalFieldErrors, setModalFieldErrors] = useState(null);

  const loadAll = useCallback(async () => {
    setLoading(true);
    try {
      const [doms, studs, billList, sbList] = await Promise.all([
        api.listDomains(token),
        api.listStudents(token),
        api.listBills(token),
        api.listStudentBills(token),
      ]);
      setDomains(doms);
      setStudents(studs);
      setBills(billList);
      setStudentBills(sbList);
    } catch (err) {
      setBanner({ type: "error", message: err.message });
    } finally {
      setLoading(false);
    }
  }, [token]);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  const filteredLedger = useMemo(() => {
    const q = search.trim().toLowerCase();
    return studentBills.filter((row) => {
      if (domainFilter && String(row.domainId) !== domainFilter) return false;
      if (statusFilter === "OVERDUE" && !row.overdue) return false;
      if (statusFilter !== "ALL" && statusFilter !== "OVERDUE" && row.paymentStatus !== statusFilter) {
        return false;
      }
      if (!q) return true;
      return (
        row.rollNumber.toLowerCase().includes(q) ||
        row.studentName.toLowerCase().includes(q) ||
        row.studentEmail.toLowerCase().includes(q) ||
        row.description.toLowerCase().includes(q) ||
        row.domainProgram.toLowerCase().includes(q)
      );
    });
  }, [studentBills, search, domainFilter, statusFilter]);

  const stats = useMemo(() => {
    const totalBilled = studentBills.reduce((s, r) => s + Number(r.amount || 0), 0);
    const totalPaid = studentBills.reduce((s, r) => s + Number(r.paidAmount || 0), 0);
    const totalPending = studentBills.reduce((s, r) => s + Number(r.remainingAmount || 0), 0);
    const overdueCount = studentBills.filter((r) => r.overdue).length;
    return { totalBilled, totalPaid, totalPending, overdueCount };
  }, [studentBills]);

  const openModal = (mode, item = null) => {
    setModalError(null);
    setModalFieldErrors(null);
    setModalState({ mode, item });
  };

  const handleModalSubmit = async (payload) => {
    setSubmitting(true);
    setModalError(null);
    setModalFieldErrors(null);
    try {
      const mode = modalState.mode;
      if (mode === "create-student") {
        const created = await api.createStudentFee(token, payload);
        setBanner({
          type: "success",
          message: `Added fee "${created.description}" (${formatCurrency(created.amount)}) to ${created.rollNumber}.`,
        });
      } else if (mode === "create-domain") {
        const res = await api.createDomainFee(token, payload);
        setBanner({
          type: "success",
          message: `Added "${res.description}" (${formatCurrency(res.amount)}) to ${res.assignedCount} student(s) in ${res.domainProgram} (${res.domainBatch}).`,
        });
      } else if (mode === "edit-student-fee") {
        const { studentBillId, ...body } = payload;
        const updated = await api.updateStudentFee(token, studentBillId, body);
        setBanner({
          type: "success",
          message: `Updated fee "${updated.description}" (${formatCurrency(updated.amount)}) for ${updated.rollNumber}.`,
        });
      } else if (mode === "edit-bill") {
        const { billId, ...body } = payload;
        const updated = await api.updateBill(token, billId, body);
        setBanner({
          type: "success",
          message: `Updated bill "${updated.description}" across ${updated.assignedStudentCount} assigned student(s).`,
        });
      } else if (mode === "assign-bill") {
        const assigned = await api.assignBillToStudent(token, payload.billId, payload.studentId);
        setBanner({
          type: "success",
          message: `Assigned "${assigned.description}" to ${assigned.rollNumber}.`,
        });
      }
      setModalState(null);
      await loadAll();
    } catch (err) {
      setModalError(err.message || "Operation failed");
      setModalFieldErrors(err.fieldErrors || null);
    } finally {
      setSubmitting(false);
    }
  };

  const handleDeleteStudentFee = async (row) => {
    if (
      !window.confirm(
        `Delete fee "${row.description}" (${formatCurrency(row.amount)}) for ${row.rollNumber} (${row.studentName})?`
      )
    ) {
      return;
    }
    try {
      await api.deleteStudentFee(token, row.studentBillId);
      setBanner({
        type: "success",
        message: `Removed "${row.description}" from ${row.rollNumber}.`,
      });
      await loadAll();
    } catch (err) {
      setBanner({ type: "error", message: err.message });
    }
  };

  const handleDeleteBill = async (bill) => {
    if (
      !window.confirm(
        `Delete bill "${bill.description}" and unlink all ${bill.assignedStudentCount} student(s)?`
      )
    ) {
      return;
    }
    try {
      await api.deleteBill(token, bill.billId);
      setBanner({
        type: "success",
        message: `Deleted bill "${bill.description}".`,
      });
      await loadAll();
    } catch (err) {
      setBanner({ type: "error", message: err.message });
    }
  };

  return (
    <div>
      <section className="kpi-grid" aria-label="Accounts fee metrics">
        <div className="kpi-card">
          <div className="kpi-label">Active Fee Assignments</div>
          <div className="kpi-value">{studentBills.length}</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Total Billed</div>
          <div className="kpi-value">{formatCurrency(stats.totalBilled)}</div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Total Collected</div>
          <div className="kpi-value" style={{ color: "var(--emerald)" }}>
            {formatCurrency(stats.totalPaid)}
          </div>
        </div>
        <div className="kpi-card">
          <div className="kpi-label">Pending Balance ({stats.overdueCount} overdue)</div>
          <div className="kpi-value" style={{ color: "var(--amber)" }}>
            {formatCurrency(stats.totalPending)}
          </div>
        </div>
      </section>

      {banner && (
        <div
          className={`alert ${banner.type === "error" ? "alert-error" : "alert-success"}`}
          role="alert"
        >
          <span>{banner.message}</span>
          <button
            type="button"
            className="btn btn-outline btn-sm"
            onClick={() => setBanner(null)}
          >
            Dismiss
          </button>
        </div>
      )}

      <div className="panel">
        <div className="toolbar">
          <div className="tabs" role="tablist">
            <button
              type="button"
              role="tab"
              aria-selected={activeTab === "ledger"}
              className={`tab-btn ${activeTab === "ledger" ? "active" : ""}`}
              onClick={() => setActiveTab("ledger")}
            >
              Student Fee Ledger ({studentBills.length})
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={activeTab === "bills"}
              className={`tab-btn ${activeTab === "bills" ? "active" : ""}`}
              onClick={() => setActiveTab("bills")}
            >
              Fee Bills / Templates ({bills.length})
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={activeTab === "directory"}
              className={`tab-btn ${activeTab === "directory" ? "active" : ""}`}
              onClick={() => setActiveTab("directory")}
            >
              Domains &amp; Students ({students.length})
            </button>
          </div>

          <div className="actions-row">
            <button
              type="button"
              className="btn btn-primary"
              onClick={() => openModal("create-student")}
            >
              + Add Student Fee
            </button>
            <button
              type="button"
              className="btn btn-secondary"
              onClick={() => openModal("create-domain")}
            >
              + Add Domain Fee (Bulk)
            </button>
          </div>
        </div>

        {activeTab === "ledger" && (
          <>
            <div className="filters-row">
              <input
                type="search"
                className="input"
                placeholder="Search by roll number, student name, email, or fee description…"
                aria-label="Search student fees"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
              <select
                className="select"
                aria-label="Filter by domain"
                value={domainFilter}
                onChange={(e) => setDomainFilter(e.target.value)}
              >
                <option value="">All Domains</option>
                {domains.map((d) => (
                  <option key={d.domainId} value={String(d.domainId)}>
                    {d.program} ({d.batch})
                  </option>
                ))}
              </select>
              <select
                className="select"
                aria-label="Filter by payment status"
                value={statusFilter}
                onChange={(e) => setStatusFilter(e.target.value)}
              >
                <option value="ALL">All Statuses</option>
                <option value="UNPAID">Unpaid</option>
                <option value="PARTIAL">Partial</option>
                <option value="PAID">Paid</option>
                <option value="OVERDUE">Overdue</option>
              </select>
              <button
                type="button"
                className="btn btn-outline"
                onClick={() => {
                  setSearch("");
                  setDomainFilter("");
                  setStatusFilter("ALL");
                }}
              >
                Clear
              </button>
            </div>

            {loading ? (
              <p className="muted">Loading fee assignments…</p>
            ) : filteredLedger.length === 0 ? (
              <p className="muted">No student fee records match the selected filters.</p>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Student</th>
                      <th>Domain</th>
                      <th>Fee Description</th>
                      <th>Amount</th>
                      <th>Paid / Due</th>
                      <th>Dates</th>
                      <th>Status</th>
                      <th>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {filteredLedger.map((row) => (
                      <tr key={row.studentBillId}>
                        <td>
                          <strong>{row.rollNumber}</strong>
                          <div>{row.studentName}</div>
                          <small className="muted">{row.studentEmail}</small>
                        </td>
                        <td>
                          {row.domainProgram}
                          <div>
                            <small className="muted">Batch {row.domainBatch}</small>
                          </div>
                        </td>
                        <td>
                          <strong>{row.description}</strong>
                          {row.sharedBill && (
                            <div>
                              <span className="tag-shared">
                                Shared bill ({row.billAssignedCount} students)
                              </span>
                            </div>
                          )}
                        </td>
                        <td>
                          <strong>{formatCurrency(row.amount)}</strong>
                        </td>
                        <td>
                          <div>Paid: {formatCurrency(row.paidAmount)}</div>
                          <small className="muted">
                            Due: {formatCurrency(row.remainingAmount)}
                          </small>
                        </td>
                        <td>
                          <div>Bill: {formatDate(row.billDate)}</div>
                          <small className="muted">
                            Due: {formatDate(row.deadline)}
                          </small>
                        </td>
                        <td>
                          <StatusBadge
                            status={row.paymentStatus}
                            overdue={row.overdue}
                          />
                        </td>
                        <td>
                          <div className="actions-row">
                            <button
                              type="button"
                              className="btn btn-outline btn-sm"
                              onClick={() => openModal("edit-student-fee", row)}
                            >
                              Edit
                            </button>
                            <button
                              type="button"
                              className="btn btn-danger btn-sm"
                              onClick={() => handleDeleteStudentFee(row)}
                            >
                              Delete
                            </button>
                          </div>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </>
        )}

        {activeTab === "bills" && (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Bill ID</th>
                  <th>Description</th>
                  <th>Unit Amount</th>
                  <th>Assigned Students</th>
                  <th>Total Billed / Paid</th>
                  <th>Dates</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {bills.map((bill) => (
                  <tr key={bill.billId}>
                    <td>#{bill.billId}</td>
                    <td>
                      <strong>{bill.description}</strong>
                    </td>
                    <td>{formatCurrency(bill.amount)}</td>
                    <td>{bill.assignedStudentCount}</td>
                    <td>
                      <div>Billed: {formatCurrency(bill.totalBilledAmount)}</div>
                      <small className="muted">
                        Paid: {formatCurrency(bill.totalPaidAmount)}
                      </small>
                    </td>
                    <td>
                      <div>Bill: {formatDate(bill.billDate)}</div>
                      <small className="muted">Due: {formatDate(bill.deadline)}</small>
                    </td>
                    <td>
                      <div className="actions-row">
                        <button
                          type="button"
                          className="btn btn-outline btn-sm"
                          onClick={() => openModal("edit-bill", bill)}
                        >
                          Edit Bill
                        </button>
                        <button
                          type="button"
                          className="btn btn-outline btn-sm"
                          onClick={() => openModal("assign-bill", bill)}
                        >
                          + Assign Student
                        </button>
                        <button
                          type="button"
                          className="btn btn-danger btn-sm"
                          onClick={() => handleDeleteBill(bill)}
                        >
                          Delete Bill
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {activeTab === "directory" && (
          <div style={{ display: "grid", gap: 20 }}>
            <div>
              <h3 style={{ marginTop: 0 }}>Academic Domains</h3>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Domain</th>
                      <th>Batch</th>
                      <th>Qualification</th>
                      <th>Enrolled / Capacity</th>
                      <th>Quick Action</th>
                    </tr>
                  </thead>
                  <tbody>
                    {domains.map((d) => (
                      <tr key={d.domainId}>
                        <td>
                          <strong>{d.program}</strong>
                        </td>
                        <td>{d.batch}</td>
                        <td>{d.qualification}</td>
                        <td>
                          {d.studentCount} / {d.capacity}
                        </td>
                        <td>
                          <button
                            type="button"
                            className="btn btn-secondary btn-sm"
                            onClick={() =>
                              openModal("create-domain", { domainId: d.domainId })
                            }
                          >
                            + Add Domain Fee
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>

            <div>
              <h3>Students Directory</h3>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Roll Number</th>
                      <th>Name &amp; Email</th>
                      <th>Domain</th>
                      <th>CGPA / Credits</th>
                      <th>Quick Action</th>
                    </tr>
                  </thead>
                  <tbody>
                    {students.map((s) => (
                      <tr key={s.studentId}>
                        <td>
                          <strong>{s.rollNumber}</strong>
                        </td>
                        <td>
                          <div>{s.fullName}</div>
                          <small className="muted">{s.email}</small>
                        </td>
                        <td>
                          {s.domainProgram} ({s.domainBatch})
                        </td>
                        <td>
                          CGPA {s.cgpa ?? "—"} · {s.totalCredits} cr
                        </td>
                        <td>
                          <button
                            type="button"
                            className="btn btn-primary btn-sm"
                            onClick={() =>
                              openModal("create-student", { studentId: s.studentId })
                            }
                          >
                            + Add Fee
                          </button>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        )}
      </div>

      <FeeModal
        modalState={modalState}
        students={students}
        domains={domains}
        onClose={() => setModalState(null)}
        onSubmit={handleModalSubmit}
        submitting={submitting}
        serverError={modalError}
        serverFieldErrors={modalFieldErrors}
      />
    </div>
  );
}
