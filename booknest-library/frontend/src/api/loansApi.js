async function request(path, options) {
  const response = await fetch(`/api${path}`, options);
  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new Error(data.error || `Yêu cầu thất bại (${response.status})`);
  }
  return data;
}

function post(path, payload) {
  return request(path, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(payload),
  });
}

export const fetchHealth = () => request("/health");
export const fetchBooks = () => request("/books");
export const fetchMembers = () => request("/members");

export function fetchLoans(filters, signal) {
  const query = new URLSearchParams(Object.entries(filters).filter(([, value]) => value !== ""));
  return request(`/loans?${query}`, { signal });
}

export const createLoan = (payload) => post("/loans", payload);
export const pickUpLoan = (id) => post(`/loans/${id}/pickup`);
export const renewLoan = (id, extraDays) => post(`/loans/${id}/renew`, { extraDays });
export const returnLoan = (id, condition) => post(`/loans/${id}/return`, { condition });
export const fetchRenewals = (id) => request(`/loans/${id}/renewals`);
export const fetchReport = (range) => request(`/loans/report?${new URLSearchParams(range)}`);
