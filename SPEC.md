# BookNest specification

## Tìm, lọc và nhận sách

`GET /api/loans` nhận `status`, `keyword`, `memberId` tùy chọn, kết hợp bằng AND, sắp theo ID. Bỏ khoảng trắng hai đầu từ khoá và so khớp chuỗi con không phân biệt hoa thường. Từ khoá toàn khoảng trắng tương đương bỏ lọc. `memberId` phải là số nguyên dương trong miền BIGINT, xảy ra 400 nếu sai hoặc 404 nếu không tồn tại. `POST /api/loans/{id}/pickup` chỉ chuyển RESERVED thành BORROWED trong khoảng ngày hẹn đến ngày hẹn + 2, tính cả hai đầu. Giữ nguyên hai ngày của phiếu.

## Gia hạn

`POST /api/loans/{id}/renew` nhận một đối tượng JSON với `extraDays` kiểu số nguyên JSON, từ 1 đến 7. Thiếu, null, chuỗi và số thập phân đều lỗi 400. Chỉ BORROWED, tối đa hai lần, trễ tối đa năm ngày. Tổng ngày gia hạn của các phiếu BORROWED cùng thành viên sau thao tác phải ≤ 10. Ngày hạn chưa quá hạn (kể cả đúng hạn) cộng từ hạn cũ, còn quá hạn cộng từ TODAY. Trễ được chặn âm ở 0, ba ngày đầu tính 1x, từ ngày thứ tư tính 2x, trần mỗi lần là giá sách. Ghi lần gia hạn và phiếu trong cùng giao dịch. Phản hồi `loan`, `fine`, `history`. `GET /api/loans/{id}/renewals` đọc lịch sử theo thứ tự ghi; những lần gia hạn cũ chỉ có cột tổng trong dữ liệu gốc thì không suy đoán lịch sử.

## Trả sách và báo cáo

`POST /api/loans/{id}/return` chỉ áp dụng cho BORROWED. Bỏ thân yêu cầu hoặc bỏ trường `condition` mặc định GOOD. Khi gửi trường, chỉ chấp nhận chuỗi GOOD hoặc MINOR_DAMAGE. Lưu ngày TODAY, tình trạng, phạt trễ, phí hỏng và số điểm đổi thực tế; trả `loan`. GOOD được +10 nếu không trễ, 0 nếu trễ 1–3 ngày và −10 từ ngày thứ tư, với sàn 0 điểm. Sau khi trả không nhận hay gia hạn được nữa.

**Câu hỏi:** Trả sách hỏng nhẹ có phí và ảnh hưởng điểm ra sao? **Quyết định:** thu 10% giá sách, làm tròn xuống VND. Không thưởng +10 khi trả đúng hạn hoặc sớm; giữ quy tắc điểm đối với trả trễ. **Lý do:** phí tỷ lệ theo giá thay sách và điểm thưởng đúng hạn dành cho sách nguyên vẹn. **Ca kiểm:** trả #11 đúng kỳ với MINOR_DAMAGE, giá 240.000 VND, phí 24.000, phạt trễ 0, điểm không đổi. Phí hỏng không tính vào báo cáo.

`GET /api/loans/report?from=YYYY-MM-DD&to=YYYY-MM-DD` kiểm tra đúng định dạng, lịch thực và `from ≤ to`. Tính cả hai đầu. Gom các phiếu RETURNED theo thành viên có phiếu trong khoảng và sắp theo ID thành viên. Trả `rows` gồm `memberId`, `memberName`, `returnedCount`, `lateCount` dựa trên ngày trả sau hạn, `totalFine` bằng tổng `renewalFine + lateFine`.

Mọi thao tác trên ID phiếu dương không tồn tại trả 404. Trạng thái hoặc giới hạn không thoả trả 409. Trên React, hiển thị lỗi API cùng thao tác, tải lại phiếu và điểm từ server sau khi ghi, đọc lịch sử đã ghi từ MySQL.

Ngoài phạm vi: quản lý tồn kho từng bản, huỷ phiếu, tích hợp thanh toán, xác thực và xếp hạng. Không sửa dữ liệu mẫu hoặc các phiếu lịch sử để bổ sung dữ liệu suy đoán.
