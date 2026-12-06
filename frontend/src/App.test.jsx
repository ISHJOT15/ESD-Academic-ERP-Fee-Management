import React from "react";
import { render, screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import App from "./App.jsx";

function jsonResponse(body, status = 200) {
  return Promise.resolve(
    new Response(body === null ? null : JSON.stringify(body), {
      status,
      headers: { "Content-Type": "application/json" },
    })
  );
}

describe("Academic ERP Module 6.2 Frontend", () => {
  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
  });

  afterEach(() => {
    vi.restoreAllMocks();
  });

  it("renders Google OAuth login screen when unauthenticated", async () => {
    vi.spyOn(globalThis, "fetch").mockImplementation((url) => {
      if (url.endsWith("/api/auth/config")) {
        return jsonResponse({ googleClientId: "", googleOAuthConfigured: false });
      }
      return jsonResponse({}, 404);
    });

    render(<App />);

    expect(
      await screen.findByText(/Accounts Fee Management Portal/i)
    ).toBeInTheDocument();
    expect(screen.getByText(/m\.ishjot@gmail\.com/i)).toBeInTheDocument();
  });

  it("renders Admin dashboard and submits bulk domain fee creation", async () => {
    localStorage.setItem("academic_erp_auth_token", "mock-admin-jwt");

    const fetchMock = vi.spyOn(globalThis, "fetch").mockImplementation((url, opts) => {
      if (url.endsWith("/api/auth/config")) {
        return jsonResponse({ googleClientId: "test-client", googleOAuthConfigured: true });
      }
      if (url.endsWith("/api/auth/me")) {
        return jsonResponse({
          email: "m.ishjot@gmail.com",
          name: "Ishjot Singh Makker",
          role: "ADMIN",
          department: "Accounts",
          employeeId: 1,
        });
      }
      if (url.endsWith("/api/admin/domains")) {
        return jsonResponse([
          { domainId: 1, program: "MTech CSE", batch: "2026", capacity: 120, qualification: "B.Tech", studentCount: 3 },
        ]);
      }
      if (url.endsWith("/api/admin/students")) {
        return jsonResponse([
          { studentId: 1, rollNumber: "MT2026038", fullName: "Ishjot Makker", email: "singhmakker.ishjot@gmail.com", domainId: 1, domainProgram: "MTech CSE", domainBatch: "2026" },
        ]);
      }
      if (url.endsWith("/api/admin/bills")) {
        return jsonResponse([
          { billId: 1, description: "Term 1 Tuition Fee", amount: 185000, billDate: "2026-08-01", deadline: "2026-08-31", assignedStudentCount: 3, totalBilledAmount: 555000, totalPaidAmount: 100000 },
        ]);
      }
      if (url.endsWith("/api/admin/student-bills")) {
        return jsonResponse([
          {
            studentBillId: 1,
            billId: 1,
            studentId: 1,
            rollNumber: "MT2026038",
            studentName: "Ishjot Makker",
            studentEmail: "singhmakker.ishjot@gmail.com",
            domainId: 1,
            domainProgram: "MTech CSE",
            domainBatch: "2026",
            description: "Term 1 Tuition Fee",
            amount: 185000,
            paidAmount: 100000,
            remainingAmount: 85000,
            billDate: "2026-08-01",
            deadline: "2026-08-31",
            paymentStatus: "PARTIAL",
            overdue: false,
            sharedBill: true,
            billAssignedCount: 3,
          },
        ]);
      }
      if (url.endsWith("/api/admin/fees/domain") && opts?.method === "POST") {
        return jsonResponse(
          {
            billId: 9,
            domainId: 1,
            domainProgram: "MTech CSE",
            domainBatch: "2026",
            description: "Lab Exam Fee",
            amount: 2500,
            assignedCount: 3,
            studentBills: [],
          },
          201
        );
      }
      return jsonResponse({}, 404);
    });

    const user = userEvent.setup();
    render(<App />);

    expect(await screen.findByText(/ADMIN · Accounts/i)).toBeInTheDocument();
    expect(await screen.findByText(/MT2026038/)).toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: /\+ Add Domain Fee \(Bulk\)/i }));
    await user.type(screen.getByLabelText(/Fee Description/i), "Lab Exam Fee");
    await user.type(screen.getByLabelText(/Amount \(INR\)/i), "2500");
    await user.click(screen.getByRole("button", { name: /Save Changes/i }));

    await waitFor(() => {
      expect(fetchMock).toHaveBeenCalledWith(
        "/api/admin/fees/domain",
        expect.objectContaining({ method: "POST" })
      );
    });
    expect(await screen.findByText(/Added "Lab Exam Fee".*to 3 student\(s\)/i)).toBeInTheDocument();
  });

  it("renders Normal User read-only view and demonstrates 403 RBAC check", async () => {
    localStorage.setItem("academic_erp_auth_token", "mock-user-jwt");

    vi.spyOn(globalThis, "fetch").mockImplementation((url) => {
      if (url.endsWith("/api/auth/config")) {
        return jsonResponse({ googleClientId: "test-client", googleOAuthConfigured: true });
      }
      if (url.endsWith("/api/auth/me")) {
        return jsonResponse({
          email: "singhmakker.ishjot@gmail.com",
          name: "Ishjot Student",
          role: "USER",
          studentId: 1,
          rollNumber: "MT2026038",
        });
      }
      if (url.endsWith("/api/my/fees")) {
        return jsonResponse({
          user: { email: "singhmakker.ishjot@gmail.com", name: "Ishjot Student", role: "USER" },
          student: { studentId: 1, rollNumber: "MT2026038", fullName: "Ishjot Student", domainProgram: "MTech CSE", domainBatch: "2026" },
          totalBilled: 185000,
          totalPaid: 100000,
          totalPending: 85000,
          bills: [],
          payments: [],
        });
      }
      if (url.endsWith("/api/admin/student-bills")) {
        return jsonResponse(
          { status: 403, error: "Forbidden", message: "Access denied: Only Accounts department employees (ADMIN) can manage fee details." },
          403
        );
      }
      return jsonResponse({}, 404);
    });

    const user = userEvent.setup();
    render(<App />);

    expect(await screen.findByText(/Normal User \(Read-Only\) Access/i)).toBeInTheDocument();
    expect(screen.queryByRole("button", { name: /\+ Add Student Fee/i })).not.toBeInTheDocument();

    await user.click(screen.getByRole("button", { name: /Test Admin Endpoint as Normal User/i }));
    expect(await screen.findByText(/HTTP 403/i)).toBeInTheDocument();
  });
});
