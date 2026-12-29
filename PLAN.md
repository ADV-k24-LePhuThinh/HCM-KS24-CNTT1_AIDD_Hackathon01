# BookNest implementation plan

1. Chốt quy ước và API. Đối chiếu `sample-agent.diff` với đề, bảo toàn tệp gốc. Kiểm Git bỏ qua `.env` và output build.
2. Sửa tìm và ghép ba bộ lọc, nhận sách. Kiểm khoảng ngày gồm đầu/cuối, trước ngày hẹn, hết hạn và sai trạng thái. Giữ nguyên luồng tạo phiếu.
3. Thêm gia hạn và lịch sử ở MySQL. Kiểm đúng hạn, quá hạn 3/4/5/6 ngày, đủ 10/vượt 10 ngày, lần hai/lần ba, payload sai, đọc lịch sử lại.
4. Thêm trả sách và báo cáo. Kiểm sàn điểm, trần tiền phạt, hỏng nhẹ, ngày báo cáo sai và tổng phí hai đầu khoảng.
5. Kết nối React, kiểm thao tác và tải lại bằng trình duyệt. Chạy `npm run build`, ghi lệnh và đầu ra API/Git vào `submission.md`. Commit theo nhóm và kiểm Git sạch trước bàn giao.
