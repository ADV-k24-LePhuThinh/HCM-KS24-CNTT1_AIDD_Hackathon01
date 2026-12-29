import { useState } from "react";
import { fetchRenewals, pickUpLoan, renewLoan, returnLoan } from "./api/loansApi";
import { money } from "./format";

export default function LoanActions({ loan, onChange }) {
  const [action, setAction] = useState("");
  const [days, setDays] = useState("1");
  const [condition, setCondition] = useState("GOOD");
  const [history, setHistory] = useState(null);
  const [feedback, setFeedback] = useState(null);
  const [busy, setBusy] = useState(false);

  async function run(work) {
    setBusy(true);
    setFeedback(null);
    try {
      await work();
    } catch (issue) {
      setFeedback({ error: true, text: issue.message });
    } finally {
      setBusy(false);
    }
  }

  function complete(text) {
    setAction("");
    setFeedback({ text });
    onChange(text);
  }

  return (
    <div className="loan-actions">
      <div className="action-row">
        {loan.status === "RESERVED" && (
          <button disabled={busy} onClick={() => run(async () => {
            await pickUpLoan(loan.id);
            complete(`Đã nhận sách cho phiếu #${loan.id}.`);
          })}>Nhận sách</button>
        )}
        {loan.status === "BORROWED" && <>
          <button disabled={busy} onClick={() => setAction("renew")}>Gia hạn</button>
          <button disabled={busy} onClick={() => setAction("return")}>Trả sách</button>
        </>}
        <button className="secondary" disabled={busy} aria-expanded={history !== null} onClick={() => {
          if (history !== null) {
            setHistory(null);
          } else {
            run(async () => setHistory((await fetchRenewals(loan.id)).history));
          }
        }}>{history === null ? "Lịch sử gia hạn" : "Đóng lịch sử"}</button>
      </div>
      {action === "renew" && (
        <form className="action-row" onSubmit={(event) => {
          event.preventDefault();
          run(async () => {
            const result = await renewLoan(loan.id, Number(days));
            setHistory(result.history);
            complete(`Đã gia hạn #${loan.id} đến ${result.loan.dueDate}. Phạt lần này ${money(result.fine)}.`);
          });
        }}>
          <label>Số ngày <input type="number" min="1" max="7" step="1" required value={days} onChange={(e) => setDays(e.target.value)} /></label>
          <button disabled={busy}>Xác nhận gia hạn</button>
          <button type="button" className="secondary" disabled={busy} onClick={() => setAction("")}>Đóng</button>
        </form>
      )}
      {action === "return" && (
        <form className="action-row" onSubmit={(event) => {
          event.preventDefault();
          run(async () => {
            const result = (await returnLoan(loan.id, condition)).loan;
            complete(`Đã trả #${loan.id}. Phạt trễ ${money(result.lateFine)}, phí hỏng ${money(result.damageFee)}, thay đổi ${result.pointsChange} điểm.`);
          });
        }}>
          <label>Tình trạng <select value={condition} onChange={(e) => setCondition(e.target.value)}>
            <option value="GOOD">Bình thường</option><option value="MINOR_DAMAGE">Hỏng nhẹ</option>
          </select></label>
          <button disabled={busy}>Xác nhận trả</button>
          <button type="button" className="secondary" disabled={busy} onClick={() => setAction("")}>Đóng</button>
        </form>
      )}
      {feedback?.error && <p className="banner err" role="alert">{feedback.text}</p>}
      {history !== null && (
        <div aria-label={`Lịch sử phiếu ${loan.id}`}>
          {history.length ? (
            <ol className="history">
              {history.map((item) => (
                <li key={item.id}>{item.renewedOn}: {item.oldDueDate} → {item.newDueDate} (+{item.extraDays} ngày, phạt {money(item.fine)})</li>
              ))}
            </ol>
          ) : <p>Chưa có lần gia hạn được ghi lịch sử.</p>}
        </div>
      )}
    </div>
  );
}
