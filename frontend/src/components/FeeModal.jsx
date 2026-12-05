import React, { useEffect, useState } from "react";
import { plusDaysIso, todayIso } from "../utils/format.js";

const MODE_TITLES = {
  "create-student": "Add Fee to Individual Student",
  "create-domain": "Add Fee to Entire Domain",
  "edit-student-fee": "Update Student Fee Details",
  "edit-bill": "Update Fee Bill (All Assigned Students)",
  "assign-bill": "Assign Existing Bill to Student",
};

export function FeeModal({
  modalState,
  students,
  domains,
  onClose,
  onSubmit,
  submitting,
  serverError,
  serverFieldErrors,
}) {
  const mode = modalState?.mode;
  const item = modalState?.item;

  const [studentId, setStudentId] = useState("");
  const [domainId, setDomainId] = useState("");
  const [description, setDescription] = useState("");
  const [amount, setAmount] = useState("");
  const [billDate, setBillDate] = useState(todayIso);
  const [deadline, setDeadline] = useState(() => plusDaysIso(30));
  const [scope, setScope] = useState("THIS_STUDENT_ONLY");
  const [localError, setLocalError] = useState(null);

  useEffect(() => {
    if (!modalState) return;
    setLocalError(null);
    if (mode === "create-student") {
      setStudentId(item?.studentId ? String(item.studentId) : students[0]?.studentId ? String(students[0].studentId) : "");
      setDescription("");
      setAmount("");
      setBillDate(todayIso());
      setDeadline(plusDaysIso(30));
    } else if (mode === "create-domain") {
      setDomainId(item?.domainId ? String(item.domainId) : domains[0]?.domainId ? String(domains[0].domainId) : "");
      setDescription("");
      setAmount("");
      setBillDate(todayIso());
      setDeadline(plusDaysIso(30));
    } else if (mode === "edit-student-fee" && item) {
      setDescription(item.description || "");
      setAmount(item.amount != null ? String(item.amount) : "");
      setBillDate(item.billDate || todayIso());
      setDeadline(item.deadline || plusDaysIso(30));
      setScope("THIS_STUDENT_ONLY");
    } else if (mode === "edit-bill" && item) {
      setDescription(item.description || "");
      setAmount(item.amount != null ? String(item.amount) : "");
      setBillDate(item.billDate || todayIso());
      setDeadline(item.deadline || plusDaysIso(30));
    } else if (mode === "assign-bill" && item) {
      setStudentId(students[0]?.studentId ? String(students[0].studentId) : "");
    }
  }, [modalState, mode, item, students, domains]);

  if (!modalState) return null;

  const handleFormSubmit = (e) => {
    e.preventDefault();
    setLocalError(null);

    if (mode === "assign-bill") {
      if (!studentId) {
        setLocalError("Please select a student.");
        return;
      }
      onSubmit({ billId: item.billId, studentId: Number(studentId) });
      return;
    }

    if (!description.trim()) {
      setLocalError("Fee description is required.");
      return;
    }
    const parsedAmount = Number(amount);
    if (!Number.isFinite(parsedAmount) || parsedAmount <= 0) {
      setLocalError("Amount must be a positive number greater than 0.");
      return;
    }
    if (!billDate || !deadline) {
      setLocalError("Both bill date and deadline are required.");
      return;
    }
    if (deadline < billDate) {
      setLocalError("Deadline date cannot be earlier than bill date.");
      return;
    }

    if (mode === "create-student") {
      if (!studentId) {
        setLocalError("Please select a student.");
        return;
      }
      onSubmit({
        studentId: Number(studentId),
        description: description.trim(),
        amount: parsedAmount,
        billDate,
        deadline,
      });
    } else if (mode === "create-domain") {
      if (!domainId) {
        setLocalError("Please select a domain.");
        return;
      }
      onSubmit({
        domainId: Number(domainId),
        description: description.trim(),
        amount: parsedAmount,
        billDate,
        deadline,
      });
    } else if (mode === "edit-student-fee") {
      onSubmit({
        studentBillId: item.studentBillId,
        description: description.trim(),
        amount: parsedAmount,
        billDate,
        deadline,
        scope,
      });
    } else if (mode === "edit-bill") {
      onSubmit({
        billId: item.billId,
        description: description.trim(),
        amount: parsedAmount,
        billDate,
        deadline,
      });
    }
  };

  const displayError = localError || serverError;

  return (
    <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="fee-modal-title">
      <div className="modal">
        <div className="modal-header">
          <h2 id="fee-modal-title">{MODE_TITLES[mode] || "Fee Details"}</h2>
          <button type="button" className="btn btn-outline btn-sm" onClick={onClose} disabled={submitting}>
            Close
          </button>
        </div>

        {displayError && (
          <div className="alert alert-error" role="alert">
            <span>{displayError}</span>
          </div>
        )}

        <form onSubmit={handleFormSubmit} noValidate>
          {mode === "create-student" && (
            <div className="form-group">
              <label htmlFor="fee-student-select">Student</label>
              <select
                id="fee-student-select"
                className="select"
                value={studentId}
                onChange={(e) => setStudentId(e.target.value)}
              >
                {students.map((s) => (
                  <option key={s.studentId} value={s.studentId}>
                    {s.rollNumber} — {s.fullName} ({s.domainProgram} {s.domainBatch})
                  </option>
                ))}
              </select>
            </div>
          )}

          {mode === "create-domain" && (
            <div className="form-group">
              <label htmlFor="fee-domain-select">Target Domain (assigns to all students in domain)</label>
              <select
                id="fee-domain-select"
                className="select"
                value={domainId}
                onChange={(e) => setDomainId(e.target.value)}
              >
                {domains.map((d) => (
                  <option key={d.domainId} value={d.domainId}>
                    {d.program} ({d.batch}) — {d.studentCount} enrolled student(s)
                  </option>
                ))}
              </select>
            </div>
          )}

          {mode === "edit-student-fee" && item && (
            <div className="alert alert-info" style={{ marginBottom: 14 }}>
              <div>
                <strong>
                  {item.rollNumber} · {item.studentName}
                </strong>
                <div style={{ fontSize: "0.8rem" }}>
                  Domain: {item.domainProgram} ({item.domainBatch}) · Paid so far: ₹
                  {Number(item.paidAmount).toFixed(2)}
                </div>
              </div>
            </div>
          )}

          {mode === "assign-bill" && item ? (
            <>
              <div className="alert alert-info">
                <div>
                  <strong>{item.description}</strong>
                  <div style={{ fontSize: "0.82rem" }}>
                    Amount: ₹{Number(item.amount).toFixed(2)} · Deadline: {item.deadline}
                  </div>
                </div>
              </div>
              <div className="form-group">
                <label htmlFor="assign-student-select">Select Student</label>
                <select
                  id="assign-student-select"
                  className="select"
                  value={studentId}
                  onChange={(e) => setStudentId(e.target.value)}
                >
                  {students.map((s) => (
                    <option key={s.studentId} value={s.studentId}>
                      {s.rollNumber} — {s.fullName} ({s.domainProgram})
                    </option>
                  ))}
                </select>
              </div>
            </>
          ) : (
            <>
              <div className="form-group">
                <label htmlFor="fee-description">Fee Description</label>
                <input
                  id="fee-description"
                  type="text"
                  className="input"
                  placeholder="e.g., Semester 2 Tuition Fee"
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  maxLength={255}
                />
                {serverFieldErrors?.description && (
                  <div className="field-error">{serverFieldErrors.description}</div>
                )}
              </div>

              <div className="form-group">
                <label htmlFor="fee-amount">Amount (INR)</label>
                <input
                  id="fee-amount"
                  type="number"
                  step="0.01"
                  min="0.01"
                  className="input"
                  placeholder="e.g., 25000.00"
                  value={amount}
                  onChange={(e) => setAmount(e.target.value)}
                />
                {serverFieldErrors?.amount && (
                  <div className="field-error">{serverFieldErrors.amount}</div>
                )}
              </div>

              <div className="form-grid-2">
                <div className="form-group">
                  <label htmlFor="fee-bill-date">Bill Date</label>
                  <input
                    id="fee-bill-date"
                    type="date"
                    className="input"
                    value={billDate}
                    onChange={(e) => setBillDate(e.target.value)}
                  />
                </div>
                <div className="form-group">
                  <label htmlFor="fee-deadline">Deadline Date</label>
                  <input
                    id="fee-deadline"
                    type="date"
                    className="input"
                    value={deadline}
                    onChange={(e) => setDeadline(e.target.value)}
                  />
                </div>
              </div>

              {mode === "edit-student-fee" && item?.sharedBill && (
                <div className="form-group">
                  <label>Update Scope (Shared Domain Bill · {item.billAssignedCount} students)</label>
                  <div className="radio-group">
                    <label className="radio-option">
                      <input
                        type="radio"
                        name="updateScope"
                        value="THIS_STUDENT_ONLY"
                        checked={scope === "THIS_STUDENT_ONLY"}
                        onChange={() => setScope("THIS_STUDENT_ONLY")}
                      />
                      <span>
                        <strong>Only {item.rollNumber}</strong> — Create an adjusted individual fee
                        record without changing other students
                      </span>
                    </label>
                    <label className="radio-option">
                      <input
                        type="radio"
                        name="updateScope"
                        value="ALL_STUDENTS_ON_BILL"
                        checked={scope === "ALL_STUDENTS_ON_BILL"}
                        onChange={() => setScope("ALL_STUDENTS_ON_BILL")}
                      />
                      <span>
                        <strong>All {item.billAssignedCount} assigned students</strong> — Update the
                        shared bill template globally
                      </span>
                    </label>
                  </div>
                </div>
              )}
            </>
          )}

          <div className="modal-footer">
            <button type="button" className="btn btn-outline" onClick={onClose} disabled={submitting}>
              Cancel
            </button>
            <button type="submit" className="btn btn-primary" disabled={submitting}>
              {submitting ? "Saving…" : "Save Changes"}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
