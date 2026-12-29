import { useEffect, useState } from "react";
import { createLoan, fetchBooks, fetchHealth, fetchLoans, fetchMembers } from "./api/loansApi";
import LoanActions from "./LoanActions";
import LoanReport from "./LoanReport";
import { money } from "./format";

const STATUS_LABELS = {
  RESERVED: "Đã đặt",
  BORROWED: "Đang mượn",
  RETURNED: "Đã trả",
  CANCELLED: "Đã huỷ",
};

export default function App() {
  const [today, setToday] = useState("");
  const [books, setBooks] = useState([]);
  const [members, setMembers] = useState([]);
  const [loans, setLoans] = useState([]);
  const [form, setForm] = useState({ memberId: "", bookId: "", borrowDate: "" });
  const [filters, setFilters] = useState({ status: "", keyword: "", memberId: "" });
  const [revision, setRevision] = useState(0);
  const [banner, setBanner] = useState(null);
  const [listError, setListError] = useState("");
  const [loading, setLoading] = useState(true);
  const [creating, setCreating] = useState(false);

  useEffect(() => {
    Promise.all([fetchHealth(), fetchBooks()])
      .then(([health, catalog]) => {
        setToday(health.today);
        setBooks(catalog.books);
        setForm((previous) => ({ ...previous, borrowDate: previous.borrowDate || health.today }));
      })
      .catch((issue) => setBanner({ type: "err", text: issue.message }));
  }, []);

  useEffect(() => {
    let active = true;
    fetchMembers().then(({ members: latest }) => {
      if (active) setMembers(latest);
    }).catch((issue) => {
      if (active) setBanner({ type: "err", text: issue.message });
    });
    return () => { active = false; };
  }, [revision]);

  useEffect(() => {
    const controller = new AbortController();
    setLoading(true);
    setListError("");
    fetchLoans(filters, controller.signal)
      .then((data) => { if (!controller.signal.aborted) setLoans(data.loans); })
      .catch((issue) => { if (!controller.signal.aborted) setListError(issue.message); })
      .finally(() => { if (!controller.signal.aborted) setLoading(false); });
    return () => controller.abort();
  }, [filters, revision]);

  function onChange(text) {
    setBanner({ type: "ok", text });
    setRevision((value) => value + 1);
  }

  async function handleCreate(event) {
    event.preventDefault();
    setCreating(true);
    try {
      const data = await createLoan({ ...form, memberId: Number(form.memberId), bookId: Number(form.bookId) });
      setForm({ memberId: "", bookId: "", borrowDate: today });
      onChange(`Đã tạo phiếu #${data.loan.id}, hạn trả ${data.loan.dueDate}.`);
    } catch (issue) {
      setBanner({ type: "err", text: issue.message });
    } finally {
      setCreating(false);
    }
  }

  return (
    <main>
      <h1>BookNest</h1>
      <p className="meta">Quản lý mượn sách thư viện · Ngày hệ thống: {today || "…"}</p>
      {banner && <div className={`banner ${banner.type}`} role={banner.type === "err" ? "alert" : "status"}>{banner.text}</div>}
      <section className="card">
        <h2>Tạo phiếu đặt giữ</h2>
        <form className="form-grid" onSubmit={handleCreate}>
          <label>Thành viên <select required value={form.memberId} onChange={(e) => setForm({ ...form, memberId: e.target.value })}>
            <option value="">Chọn thành viên</option>
            {members.map((member) => <option key={member.id} value={member.id}>{member.fullName} ({member.points} điểm)</option>)}
          </select></label>
          <label>Sách <select required value={form.bookId} onChange={(e) => setForm({ ...form, bookId: e.target.value })}>
            <option value="">Chọn sách</option>
            {books.map((book) => <option key={book.id} value={book.id}>{book.title}</option>)}
          </select></label>
          <label>Ngày hẹn lấy <input type="date" required min={today || undefined} value={form.borrowDate} onChange={(e) => setForm({ ...form, borrowDate: e.target.value })} /></label>
          <button disabled={creating || !today}>Tạo phiếu</button>
        </form>
      </section>
      <section className="card">
        <h2>Danh sách phiếu</h2>
        <div className="filter-row">
          <select aria-label="Lọc theo trạng thái" value={filters.status} onChange={(e) => setFilters({ ...filters, status: e.target.value })}>
            <option value="">Tất cả trạng thái</option>
            {Object.entries(STATUS_LABELS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </select>
          <select aria-label="Lọc theo thành viên" value={filters.memberId} onChange={(e) => setFilters({ ...filters, memberId: e.target.value })}>
            <option value="">Tất cả thành viên</option>
            {members.map((member) => <option key={member.id} value={member.id}>{member.fullName}</option>)}
          </select>
          <input aria-label="Tìm theo tên sách" placeholder="Tìm theo tên sách" value={filters.keyword} onChange={(e) => setFilters({ ...filters, keyword: e.target.value })} />
        </div>
        {listError && <p className="banner err" role="alert">{listError}</p>}
        <div className="table-wrap" aria-busy={loading}>
          <table>
            <thead><tr><th>ID</th><th>Sách</th><th>Thành viên</th><th>Ngày mượn</th><th>Hạn trả</th><th>Phạt</th><th>Trạng thái</th><th>Thao tác</th></tr></thead>
            <tbody>
              {!listError && loans.map((loan) => (
                <tr key={loan.id}>
                  <td>{loan.id}</td><td>{loan.book.title}</td><td>{loan.member.fullName}</td>
                  <td className="date">{loan.borrowDate}</td><td className="date">{loan.dueDate}</td>
                  <td>{money(loan.renewalFine + loan.lateFine)}</td><td>{STATUS_LABELS[loan.status]}</td>
                  <td><LoanActions loan={loan} onChange={onChange} /></td>
                </tr>
              ))}
              {!listError && !loans.length && <tr><td colSpan={8}>{loading ? "Đang tải phiếu…" : "Không tìm thấy phiếu."}</td></tr>}
            </tbody>
          </table>
        </div>
      </section>
      <LoanReport key={revision} />
    </main>
  );
}
