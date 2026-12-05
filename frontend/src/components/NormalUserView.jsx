import React, { useEffect, useState } from "react";
import { api } from "../api/client.js";
import { formatCurrency, formatDate } from "../utils/format.js";

export function NormalUserView({ token }) {
  const [overview, setOverview] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [rbacTestResult, setRbacTestResult] = useState(null);

  useEffect(() => {
    let active = true;
    (async () => {
      setLoading(true);
      try {
        const data = await api.getMyFees(token);
        if (active) setOverview(data);
      } catch (err) {
        if (active) setError(err.message);
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [token]);

  const testRestrictedAdminEndpoint = async () => {
    setRbacTestResult(null);
    try {
      await api.listStudentBills(token);
    } catch (err) {
      setRbacTestResult({
        status: err.status,
        body: err.raw || { status: err.status, message: err.message },
      });
    }
  };

  if (loading) {
    return (
      <div className="panel">
        <p className="muted">Loading your account fee overview…</p>
      </div>
    );
  }

  if (error) {
    return (
      <div className="alert alert-error" role="alert">
        <span>{error}</span>
      </div>
    );
  }

  const student = overview?.student;

  return (
    <div>
      <div className="alert alert-info">
        <div>
          <strong>Normal User (Read-Only) Access</strong> — You are signed in as{" "}
          <code>{overview?.user?.email}</code> with role <code>USER</code>.
          Accounts department CRUD actions are restricted to{" "}
          <code>ADMIN</code> accounts.
        </div>
      </div>

      {student ? (
        <>
          <section className="kpi-grid">
            <div className="kpi-card">
              <div className="kpi-label">Student</div>
              <div className="kpi-value" style={{ fontSize: "1.1rem" }}>
                {student.rollNumber} · {student.fullName}
              </div>
              <small className="muted">
                {student.domainProgram} ({student.domainBatch})
              </small>
            </div>
            <div className="kpi-card">
              <div className="kpi-label">Total Billed</div>
              <div className="kpi-value">
                {formatCurrency(overview.totalBilled)}
              </div>
            </div>
            <div className="kpi-card">
              <div className="kpi-label">Total Paid</div>
              <div className="kpi-value" style={{ color: "var(--emerald)" }}>
                {formatCurrency(overview.totalPaid)}
              </div>
            </div>
            <div className="kpi-card">
              <div className="kpi-label">Pending Balance</div>
              <div className="kpi-value" style={{ color: "var(--amber)" }}>
                {formatCurrency(overview.totalPending)}
              </div>
            </div>
          </section>

          <div className="panel">
            <h2 style={{ marginTop: 0, fontSize: "1.1rem" }}>Assigned Fee Bills</h2>
            {overview.bills.length === 0 ? (
              <p className="muted">No fees assigned yet.</p>
            ) : (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Description</th>
                      <th>Amount</th>
                      <th>Paid</th>
                      <th>Remaining</th>
                      <th>Bill Date</th>
                      <th>Deadline</th>
                      <th>Status</th>
                    </tr>
                  </thead>
                  <tbody>
                    {overview.bills.map((b) => (
                      <tr key={b.studentBillId}>
                        <td>
                          <strong>{b.description}</strong>
                        </td>
                        <td>{formatCurrency(b.amount)}</td>
                        <td>{formatCurrency(b.paidAmount)}</td>
                        <td>{formatCurrency(b.remainingAmount)}</td>
                        <td>{formatDate(b.billDate)}</td>
                        <td>{formatDate(b.deadline)}</td>
                        <td>
                          <span
                            className={`status-pill status-pill--${
                              b.overdue && b.paymentStatus !== "PAID"
                                ? "overdue"
                                : b.paymentStatus.toLowerCase()
                            }`}
                          >
                            {b.paymentStatus}
                          </span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      ) : (
        <div className="panel">
          <h2 style={{ marginTop: 0, fontSize: "1.1rem" }}>
            No Linked Student Fee Profile
          </h2>
          <p className="muted" style={{ marginBottom: 0 }}>
            Your Google email <code>{overview?.user?.email}</code> is signed in
            as a <strong>Normal User</strong>, and does not have an Accounts
            department employee role or a matching record in{" "}
            <code>Students</code>.
          </p>
        </div>
      )}

      <div className="panel">
        <h3 style={{ marginTop: 0, fontSize: "1rem" }}>
          RBAC Enforcement Verification (Viva Demo)
        </h3>
        <p className="muted" style={{ marginTop: 0 }}>
          Verify that calling an Accounts Admin endpoint (
          <code>GET /api/admin/student-bills</code>) as a Normal User cleanly
          returns <code>403 Forbidden</code> without a 500 error.
        </p>
        <button
          type="button"
          className="btn btn-outline"
          onClick={testRestrictedAdminEndpoint}
        >
          Test Admin Endpoint as Normal User
        </button>

        {rbacTestResult && (
          <pre className="code-box">
            {`HTTP ${rbacTestResult.status}\n${JSON.stringify(rbacTestResult.body, null, 2)}`}
          </pre>
        )}
      </div>
    </div>
  );
}
