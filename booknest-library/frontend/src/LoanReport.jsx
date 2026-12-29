import { useState } from "react";
import { fetchReport } from "./api/loansApi";
import { money } from "./format";

export default function LoanReport() {
  const [range, setRange] = useState({ from: "", to: "" });
  const [result, setResult] = useState(null);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function handleSubmit(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    setResult(null);
    try {
      const { rows } = await fetchReport(range);
      setResult({ ...range, rows });
    } catch (issue) {
      setError(issue.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <section className="card">
      <h2>Báo cáo trả sách theo thành viên</h2>
      <form className="filter-row" onSubmit={handleSubmit}>
        <label>Từ ngày <input type="date" required value={range.from} onChange={(e) => setRange({ ...range, from: e.target.value })} /></label>
        <label>Đến ngày <input type="date" required value={range.to} onChange={(e) => setRange({ ...range, to: e.target.value })} /></label>
        <button disabled={busy}>Xem báo cáo</button>
      </form>
      {error && <p className="banner err" role="alert">{error}</p>}
      {result && (
        <div className="table-wrap">
          <table>
            <caption>{result.from} đến {result.to}</caption>
            <thead><tr><th>Mã thành viên</th><th>Thành viên</th><th>Đã trả</th><th>Trả trễ</th><th>Tổng phạt</th></tr></thead>
            <tbody>
              {result.rows.map((row) => (
                <tr key={row.memberId}>
                  <td>{row.memberId}</td><td>{row.memberName}</td><td>{row.returnedCount}</td>
                  <td>{row.lateCount}</td><td>{money(row.totalFine)}</td>
                </tr>
              ))}
              {!result.rows.length && <tr><td colSpan={5}>Không có phiếu trả trong khoảng đã chọn.</td></tr>}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
}
