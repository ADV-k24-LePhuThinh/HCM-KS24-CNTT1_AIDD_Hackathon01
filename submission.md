# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 04
- **Họ và tên:** Lê Phú Thịnh
- **Lớp:** HCM-KS24-CNTT1
- **Repository GitHub:** `HCM-KS24-CNTT1_AIDD_Hackathon01` (chưa cấu hình remote, chưa có URL xác thực)
- **Hệ điều hành:** Windows
- **Môi trường kiểm:** Java 17.0.18, Gradle Wrapper 8.10.2, MySQL 8.4.9, Node.js 24.22.3, npm 11.19.1, Chrome qua Playwright

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

- [AGENTS.md](AGENTS.md) ghi quy ước dự án và các kiểm tra trước khi commit.
- [SPEC.md](SPEC.md) ghi API, trường hợp biên, phần ngoài phạm vi và quyết định về sách hỏng nhẹ trong mục «Trả sách và báo cáo».
- [PLAN.md](PLAN.md) chia nhóm việc theo thứ tự, kèm cách kiểm từng bước.

### Môi trường và cách đọc kết quả

MySQL 8.4.9 chạy riêng trên loopback cổng 3308. Nạp `booknest-library/database/init.sql` gốc vào phiên này, khởi động backend bằng `gradlew.bat bootRun` với kết nối thử, giữ `BOOKNEST_TODAY=2026-12-22`. Các đường dẫn dưới đây tương đối với `http://localhost:8080/api`. Dữ liệu đóng trong dấu ngoặc sau mã HTTP là phần chọn từ phản hồi thật. Các lệnh được gửi qua Node `fetch`; những dòng có thân JSON dùng `Content-Type: application/json`.

```text
GET /health -> 200 "2026-12-22"
MySQL 8.4.9
```

## 2. Bằng chứng chạy thật – mục 4.1

Mảng phản hồi là các mã phiếu theo thứ tự; số 20 là số phiếu khi bỏ lọc từ khoá. Khi nhận sách, mảng gồm trạng thái, ngày mượn và hạn trả. Khi tạo phiếu, mảng gồm mã, trạng thái và hạn trả.

```text
GET /loans?keyword=harry -> 200 [1,6,10,13,14,20]
GET /loans?keyword=%20%20cLeAn%20CoDe%20 -> 200 [2,9,15]
GET /loans?keyword=%20%09 -> 200 20
GET /loans?status=BORROWED&memberId=2&keyword=%20HARRY%20 -> 200 [6]
GET /loans?memberId=0 -> 400 {"error":"memberId must be a positive integer"}
GET /loans?memberId=-1 -> 400 {"error":"memberId must be a positive integer"}
GET /loans?memberId=2.5 -> 400 {"error":"memberId must be a positive integer"}
GET /loans?memberId=abc -> 400 {"error":"memberId must be a positive integer"}
GET /loans?memberId=%20 -> 400 {"error":"memberId must be a positive integer"}
GET /loans?memberId=9223372036854775808 -> 400 {"error":"memberId must be a positive integer"}
GET /loans?memberId=999 -> 404 {"error":"Member not found"}
POST /loans/1/pickup {} -> 200 ["BORROWED","2026-12-22","2027-01-05"]
POST /loans/4/pickup {} -> 200 ["BORROWED","2026-12-20","2027-01-03"]
POST /loans/1/pickup {} -> 409 {"error":"Loan must be RESERVED"}
POST /loans/2/pickup {} -> 409 {"error":"Pickup is outside the 3-day hold period"}
POST /loans/3/pickup {} -> 409 {"error":"Pickup is outside the 3-day hold period"}
POST /loans/999/pickup {} -> 404 {"error":"Loan not found"}
POST /loans {"bookId":1,"memberId":1,"borrowDate":"2026-12-22"} -> 409 {"error":"A member holds at most 3 loans (RESERVED or BORROWED)"}
POST /loans {"bookId":2,"memberId":2,"borrowDate":"2026-12-22"} -> 201 [21,"RESERVED","2027-01-05"]
```

## 3. Bằng chứng chạy thật – mục 4.2

Mỗi dòng gia hạn thành công có hạn mới, phạt lần này, tổng ngày đã gia hạn, số lần gia hạn và hạn cũ trong lịch sử. #30–#32 chỉ được thêm vào cơ sở dữ liệu để kiểm các mốc còn thiếu trong bộ mẫu. Bảng `loan_renewals` được Hibernate tạo khi backend khởi động với `ddl-auto=update`.

```text
POST /loans/5/renew {} -> 400 {"error":"extraDays must be a JSON integer from 1 to 7"}
POST /loans/5/renew {"extraDays":null} -> 400 {"error":"extraDays must be a JSON integer from 1 to 7"}
POST /loans/5/renew {"extraDays":"3"} -> 400 {"error":"extraDays must be a JSON integer from 1 to 7"}
POST /loans/5/renew {"extraDays":2.5} -> 400 {"error":"extraDays must be a JSON integer from 1 to 7"}
POST /loans/5/renew {"extraDays":0} -> 400 {"error":"extraDays must be a JSON integer from 1 to 7"}
POST /loans/5/renew {"extraDays":8} -> 400 {"error":"extraDays must be a JSON integer from 1 to 7"}
POST /loans/999/renew {"extraDays":1} -> 404 {"error":"Loan not found"}
POST /loans/2/renew {"extraDays":1} -> 409 {"error":"Loan must be BORROWED"}
POST /loans/12/renew {"extraDays":1} -> 409 {"error":"Loan must be BORROWED"}
POST /loans/13/renew {"extraDays":1} -> 409 {"error":"Loan must be BORROWED"}
POST /loans/7/renew {"extraDays":1} -> 409 {"error":"Loan is more than 5 days overdue"}
POST /loans/9/renew {"extraDays":1} -> 409 {"error":"Loan has already been renewed twice"}
POST /loans/5/renew {"extraDays":3} -> 200 ["2026-12-27",0,3,1,"2026-12-24"]
POST /loans/5/renew {"extraDays":2} -> 200 ["2026-12-29",0,5,2,"2026-12-27"]
POST /loans/5/renew {"extraDays":1} -> 409 {"error":"Loan has already been renewed twice"}
POST /loans/6/renew {"extraDays":7} -> 200 ["2026-12-29",15000,7,1,"2026-12-19"]
POST /loans/10/renew {"extraDays":4} -> 409 {"error":"Member renewal limit is 10 days across borrowed loans"}
POST /loans/10/renew {"extraDays":3} -> 200 ["2026-12-29",0,3,1,"2026-12-26"]
POST /loans/10/renew {"extraDays":1} -> 409 {"error":"Member renewal limit is 10 days across borrowed loans"}
GET /loans/5/renewals -> 200 [["2026-12-24","2026-12-27",3,0,"2026-12-22"],["2026-12-27","2026-12-29",2,0,"2026-12-22"]]
MySQL loan_renewals WHERE loan_id=5 -> "2026-12-24\t2026-12-27\t3\t0\t2026-12-22\r\n2026-12-27\t2026-12-29\t2\t0\t2026-12-22"
Fixture test duy nhất: thêm #30 (sách 7, thành viên 4, hạn 12-18), #31 (sách 7, thành viên 4, hạn 12-17), #32 (sách 7, thành viên 4, hạn 12-20); đều BORROWED.
POST /loans/30/renew {"extraDays":1} -> 200 ["2026-12-23",25000,1,1,"2026-12-18"]
POST /loans/31/renew {"extraDays":2} -> 200 ["2026-12-24",35000,2,1,"2026-12-17"]
```

## 4. Bằng chứng chạy thật – mục 4.3 và React

Mảng trả sách gồm trạng thái, ngày trả, phạt trễ, phí hỏng, thay đổi điểm, điểm mới và tình trạng. Mỗi dòng báo cáo gồm mã thành viên, số phiếu trả, số phiếu trễ, tổng phạt VND.

```text
GET /loans/report?from=2026-12-01&to=2026-12-21 -> 200 [[1,1,0,0],[2,1,1,70000],[3,1,1,56000],[4,1,1,10000]]
GET /loans/report?from=2026-12-01 -> 400 {"error":"to must be a valid YYYY-MM-DD date"}
GET /loans/report?from=2026-2-12&to=2026-12-22 -> 400 {"error":"from must be a valid YYYY-MM-DD date"}
GET /loans/report?from=2026-02-30&to=2026-12-22 -> 400 {"error":"from is not a valid calendar date"}
GET /loans/report?from=2026-12-23&to=2026-12-22 -> 400 {"error":"from must be on or before to"}
POST /loans/20/return {"condition":"BROKEN"} -> 400 {"error":"condition must be GOOD or MINOR_DAMAGE"}
POST /loans/2/return {} -> 409 {"error":"Loan must be BORROWED"}
POST /loans/999/return {} -> 404 {"error":"Loan not found"}
POST /loans/7/return {} -> 200 ["RETURNED","2026-12-22",33000,0,-8,0,"GOOD"]
POST /loans/20/return {} -> 200 ["RETURNED","2026-12-22",0,0,10,10,"GOOD"]
POST /loans/11/return {"condition":"MINOR_DAMAGE"} -> 200 ["RETURNED","2026-12-22",0,24000,0,10,"MINOR_DAMAGE"]
POST /loans/32/return {} -> 200 ["RETURNED","2026-12-22",10000,0,0,25,"GOOD"]
POST /loans/8/return {"condition":"GOOD"} -> 200 ["RETURNED","2026-12-22",79000,0,-10,15,"GOOD"]
POST /loans/20/renew {"extraDays":1} -> 409 {"error":"Loan must be BORROWED"}
POST /loans/20/pickup {} -> 409 {"error":"Loan must be RESERVED"}
GET /loans/report?from=2026-12-22&to=2026-12-22 -> 200 [[4,2,2,89000],[5,3,1,33000]]
POST /loans/10/return {} -> 200 ["RETURNED","2026-12-22",0,0,10,15,"GOOD"]
POST /loans/9/renew {"extraDays":1} -> 409 {"error":"Loan has already been renewed twice"}
POST /loans/3/renew {"extraDays":1} -> 409 {"error":"Loan must be BORROWED"}

API assertions passed.
```

Kết quả chạy Chrome trên `http://127.0.0.1:5173`. Phiếu #21 do ca API tạo, được đưa về trạng thái đặt giữ trước khi chạy lại luồng Chrome.

```text
Chrome: lọc RESERVED + thành viên 2 + "  hOw To WiN  " -> chỉ hiện phiếu #21.
Chrome: nhận #21, gia hạn 3 ngày, tải lại và mở lịch sử -> 2027-01-05 → 2027-01-08, phạt 0 VND.
Chrome: trả #21 hỏng nhẹ -> phí 8.600 VND, tải lại vẫn hiện Đã trả.
Chrome: báo cáo ngày 22/12 ghi thành viên 2 có 1 phiếu, 0 trễ, 0 VND; tạo phiếu #33 thành công. Console error/pageerror: 0.
```

Phiếu #21 thêm 3 ngày sau khi #6 đã gia hạn 7 ngày. Phiếu #15 đã trả, dù có 4 ngày gia hạn, không bị cộng vào giới hạn 10 ngày của thành viên 2.

## 5. Phản biện mã do agent sinh ra (mục 4.4)

Ví dụ bên dưới là hậu quả suy ra từ đoạn mã `sample-agent.diff`. Đối chiếu bản sửa với các phản hồi và dữ liệu MySQL ở mục 3.

| Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|
| Dòng 286–289: `findLoan(loanId)` rồi tính số ngày trễ, thiếu kiểm tra `loan.getStatus()`. | Gửi `{"extraDays":1}` cho phiếu #2 đang `RESERVED` khi mới nạp dữ liệu có thể cập nhật hạn 2027-01-07 thành 2027-01-08 và ghi lịch sử dù chưa nhận sách. | Ngay sau khi tìm được phiếu, yêu cầu trạng thái `BORROWED`. Các trạng thái khác trả 409 trước khi cập nhật. |
| Dòng 299: `usedDays + extraDays >= MEMBER_RENEWAL_DAY_QUOTA`. | Với thành viên 3, #9 đã dùng 7 ngày. Gửi `{"extraDays":3}` cho #10 đạt đúng 10 ngày nhưng mã trả 409. | Dùng `>` để chỉ từ chối tổng vượt 10; tiếp tục chỉ cộng các phiếu `BORROWED`. |
| Dòng 306 và 314: `loan.setDueDate(newDueDate)` rồi `log.setOldDueDate(loan.getDueDate())`. | Gia hạn #5 thêm 3 ngày ghi cả hạn cũ và hạn mới là 2026-12-27. Hạn cũ đúng là 2026-12-24. | Ghi `log.setOldDueDate(oldDueDate)` từ biến lấy trước lúc cập nhật và ghi hạn mới vào trường riêng. |

## 6. Git, phạm vi sửa và build (mục 4.5)

Ảnh chụp trạng thái Git ở commit chức năng cuối, ngay trước commit bổ sung phiếu nộp.

```text
git log --oneline
93ac9eb Support both loopback origins in browser verification
2bce8c4 Connect pickup, renewal, return, and reports to the React interface
0cee52f Process returns and aggregate per-member reports
8d7adb7 Apply renewal limits and store transactional renewal history
3510d23 Fix loan search, combine member filters, and allow pickup
aa5ac71 Specify BookNest rules, edge cases, and verification plan
eecfbfe Import unchanged BookNest starter kit

git diff --stat eecfbfe HEAD
 AGENTS.md                                          |   8 +
 PLAN.md                                            |   7 +
 SPEC.md                                            |  21 +++
 .../main/java/com/booknest/config/CorsConfig.java  |   2 +-
 .../com/booknest/controller/LoanController.java    |  49 +++++-
 .../java/com/booknest/dto/MemberLoanReportRow.java |   4 +
 .../java/com/booknest/dto/RenewLoanResponse.java   |   7 +
 .../main/java/com/booknest/model/LoanRenewal.java  |  50 ++++++
 .../booknest/repository/LoanRenewalRepository.java |   9 +
 .../com/booknest/repository/LoanRepository.java    |  24 +++
 .../com/booknest/repository/MemberRepository.java  |   9 +
 .../java/com/booknest/service/LoanService.java     | 164 +++++++++++++++--
 booknest-library/frontend/index.html               |   1 +
 booknest-library/frontend/src/App.jsx              | 195 ++++++++++-----------
 booknest-library/frontend/src/LoanActions.jsx      |  94 ++++++++++
 booknest-library/frontend/src/LoanReport.jsx       |  54 ++++++
 booknest-library/frontend/src/api/loansApi.js      |  51 +++---
 booknest-library/frontend/src/format.js            |   3 +
 booknest-library/frontend/src/styles.css           |  17 ++
 19 files changed, 626 insertions(+), 143 deletions(-)

git status --short --branch
## main
```

Phạm vi sửa gồm nghiệp vụ backend, cấu hình CORS hai địa chỉ cục bộ, React và tài liệu. `sample-agent.diff`, `database/init.sql` và giá trị ngày trong `.env` được giữ nguyên. `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/` và `frontend/dist/` được Git bỏ qua.

```text
backend> .\gradlew.bat build
BUILD SUCCESSFUL in 12s
5 actionable tasks: 2 executed, 3 up-to-date

frontend> npm run build
vite v5.4.21 building for production...
✓ 35 modules transformed.
dist/index.html                   0.46 kB │ gzip:  0.30 kB
dist/assets/index-8rSd868T.css    1.64 kB │ gzip:  0.72 kB
dist/assets/index-DZrFrufo.js   151.69 kB │ gzip: 48.86 kB
✓ built in 605ms
```
