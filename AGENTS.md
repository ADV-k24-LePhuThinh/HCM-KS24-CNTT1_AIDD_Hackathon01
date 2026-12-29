# BookNest project rules

- Dùng Java 17, Gradle Wrapper và React/Vite. Giữ nguyên hợp đồng API cũ. Mã mới, SQL và tên tệp dùng tên tiếng Anh có nghĩa.
- Lấy ngày nghiệp vụ từ `BOOKNEST_TODAY`. Không ghi cứng ngày, ID, mức phạt hoặc điểm của dữ liệu mẫu trong mã sản phẩm. Không đổi `database/init.sql` và `sample-agent.diff`.
- API trả JSON `{ "error": "..." }` với 400 cho đầu vào sai, 404 cho đối tượng không tồn tại và 409 cho xung đột nghiệp vụ.
- Thao tác ghi theo cùng thành viên phải dùng giao dịch và khoá theo thành viên để các kiểm tra hạn mức và cập nhật điểm không đua nhau.
- Chạy Gradle, `npm run build`, API trên MySQL và luồng React trước khi ghi bằng chứng. Ghi rõ bộ dữ liệu và các chỉnh sửa chỉ dùng để kiểm thử.
- Commit theo từng nhóm công việc. Không commit `.env`, thư mục build, dependency hoặc nhật ký môi trường. Remote và push do chủ repository thực hiện.
