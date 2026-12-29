# QlCuaHangThucPhamFreshMart
Phần mềm quản lý cửa hàng thực phẩm FreshMart
# FreshMart — Quản lý cửa hàng thực phẩm

**FreshMart** là phần mềm quản lý cửa hàng thực phẩm được xây dựng bằng Java Swing và Microsoft SQL Server. Hệ thống hỗ trợ quản lý tập trung các nghiệp vụ bán hàng, nhập hàng, tồn kho theo lô, hạn sử dụng, khách hàng, nhân viên và thống kê kinh doanh.

Điểm nổi bật của đề tài là tích hợp **trợ lý AI hỗ trợ phân tích dữ liệu kinh doanh**, dự báo nhu cầu nhập hàng, cảnh báo rủi ro hết hạn và hỏi đáp bằng ngôn ngữ tự nhiên.

> Dự án được phát triển phục vụ Đồ án 2 — chuyên ngành Công nghệ thông tin, hướng đến các cửa hàng thực phẩm có quy mô vừa và nhỏ.

## Mục lục

- [Chức năng chính](#chức-năng-chính)
- [Trợ lý AI](#trợ-lý-ai)
- [Phân quyền người dùng](#phân-quyền-người-dùng)
- [Công nghệ sử dụng](#công-nghệ-sử-dụng)
- [Kiến trúc hệ thống](#kiến-trúc-hệ-thống)
- [Cài đặt và chạy phần mềm](#cài-đặt-và-chạy-phần-mềm)
- [Cấu hình Gemini API](#cấu-hình-gemini-api)
- [Kiểm thử](#kiểm-thử)
- [Khắc phục lỗi thường gặp](#khắc-phục-lỗi-thường-gặp)
- [Bảo mật và lưu ý](#bảo-mật-và-lưu-ý)
- [Hướng phát triển](#hướng-phát-triển)
- [Thông tin tác giả](#thông-tin-tác-giả)

## Chức năng chính

| Chức năng | Mô tả |
|---|---|
| Tổng quan | Theo dõi doanh thu, hóa đơn, tình hình hàng hóa, tồn kho và cảnh báo. |
| Bán hàng | Tìm kiếm sản phẩm, lập giỏ hàng, áp dụng giảm giá, tích/đổi điểm, thanh toán tiền mặt hoặc chuyển khoản. |
| Quản lý thực phẩm | Quản lý mã sản phẩm, tên, danh mục, đơn vị tính, mã vạch, hình ảnh, giá bán, tồn tối thiểu và trạng thái kinh doanh. |
| Danh mục | Phân loại và quản lý nhóm thực phẩm. |
| Đơn vị tính | Quản lý các đơn vị như kg, hộp, lon, chai và gói. |
| Nhập hàng | Lập phiếu nhập, ghi nhận nhà cung cấp, giá nhập, số lượng, ngày sản xuất và hạn sử dụng theo lô. |
| Kho hàng | Tra cứu số lượng tồn theo sản phẩm và lô hàng, theo dõi ngưỡng tồn kho. |
| Hạn sử dụng | Theo dõi thời hạn, cảnh báo lô sắp hết hạn hoặc hết hạn, hỗ trợ quản lý giảm giá theo lô. |
| Hủy thực phẩm | Lập phiếu hủy, ghi nhận lý do, số lượng và giá trị thiệt hại của hàng bị hủy. |
| Hóa đơn | Tìm kiếm, lọc, xem chi tiết giao dịch, xem bản in/PDF và xuất Excel. |
| Khách hàng | Quản lý hồ sơ, điểm thành viên và lịch sử biến động điểm. |
| Nhà cung cấp | Quản lý thông tin và nguồn cung thực phẩm. |
| Khuyến mãi | Thiết lập thời gian, mức giảm giá và danh sách sản phẩm áp dụng. |
| Nhân viên | Quản lý hồ sơ, chức vụ và trạng thái làm việc. |
| Tài khoản | Đăng nhập, đổi mật khẩu, quản lý tài khoản và phân quyền theo chức vụ. |
| Thống kê | Tổng hợp doanh thu, giá vốn, lợi nhuận gộp, hóa đơn, sản phẩm bán chạy và giá trị hàng hủy; xuất Excel. |
| Trợ lý AI | Dự báo nhập hàng, phân tích hạn sử dụng và hỏi đáp dữ liệu kinh doanh. |
| Cài đặt | Quản lý thiết lập cửa hàng, hóa đơn, điểm thành viên và cấu hình AI. |

## Trợ lý AI

FreshMart kết hợp **phương pháp dự báo thống kê**, **hỏi đáp nội bộ dựa trên quy tắc** và **mô hình ngôn ngữ Gemini**. Các chức năng phân tích và hỏi đáp được tách riêng với nghiệp vụ ghi dữ liệu.

### 1. Dự báo nhập hàng

- Phân tích dữ liệu bán hàng tối đa 90 ngày đã hoàn tất.
- Hỗ trợ kỳ dự báo 7, 14 hoặc 30 ngày.
- So sánh ba mô hình: trung bình, hồi quy tuyến tính và trung bình theo thứ trong tuần.
- Dùng sai số tuyệt đối trung bình (MAE) trên 7 ngày kiểm định để lựa chọn mô hình phù hợp.
- Gợi ý lượng nhập dựa trên nhu cầu dự báo, tồn có thể bán và mức tồn kho tối thiểu.
- Hiển thị trạng thái thiếu dữ liệu nếu chưa đủ điều kiện dự báo (tối thiểu 21 ngày lịch sử, ít nhất 3 ngày có bán và đủ dữ liệu huấn luyện).

### 2. Phân tích hạn sử dụng

- Theo dõi lô hàng còn hạn, sắp hết hạn và đã hết hạn.
- Mô phỏng mức tiêu thụ theo nguyên tắc FEFO (First Expired, First Out — ưu tiên xuất lô hết hạn trước).
- Ước tính lượng hàng có nguy cơ còn tồn khi hết hạn.
- Đề xuất ưu tiên xử lý, kiểm tra hoặc lập phiếu hủy theo tình trạng thực tế.

### 3. Hỏi đáp dữ liệu kinh doanh

| Chế độ | Cách hoạt động |
|---|---|
| Nội bộ | Nhận diện câu hỏi được hỗ trợ, truy xuất dữ liệu từ SQL Server và tạo câu trả lời theo quy tắc. Không yêu cầu API key. |
| Gemini API | Gửi câu hỏi phù hợp cùng dữ liệu kinh doanh tổng hợp sau khi quản lý xác nhận, giúp diễn giải kết quả tự nhiên hơn. Cần Internet và cấu hình API hợp lệ. |
| Dữ liệu mẫu | Sử dụng bộ số liệu mô phỏng để minh họa chức năng phân tích và dự báo, không ghi vào cơ sở dữ liệu thật. |

Một số câu hỏi có thể thử:

- Doanh thu hôm nay bao nhiêu?
- Sản phẩm nào bán chạy nhất tháng này?
- Tôi nên nhập thêm thực phẩm nào?
- Lô hàng nào cần xử lý trước?
- Tồn kho SP001 bao nhiêu?
- Hóa đơn HD001 gồm những sản phẩm nào?
- Nhà cung cấp nào có giá trị nhập hàng cao nhất tháng này?
- Tháng này cửa hàng thiệt hại bao nhiêu tiền do hủy hàng?
- Khách hàng mới tháng này có bao nhiêu người?

Thay các mã SP001, HD001 bằng mã có thật trong CSDL đang sử dụng.

Trợ lý hỗ trợ ngữ cảnh hội thoại trong phiên đối với những chủ đề đã được xây dựng. Khi API gặp lỗi, hệ thống có thể trả lời bằng dữ liệu và quy tắc nội bộ nếu câu hỏi thuộc phạm vi hỗ trợ.

**Giới hạn:** AI không tự tạo phiếu nhập, sửa giá, hủy hàng hay thực hiện thanh toán. Kết quả dự báo mang tính tham khảo, phụ thuộc vào chất lượng dữ liệu lịch sử; quản lý cần kiểm tra trước khi quyết định. Hệ thống không bảo đảm trả lời được mọi câu hỏi ngoài phạm vi nghiệp vụ đã triển khai.

## Phân quyền người dùng

| Chức năng | Quản lý | Nhân viên |
|---|---|---|
| Bán hàng | Có | Có — lập hóa đơn cho chính mình |
| Khách hàng, điểm thành viên | Có | Xem, thêm, sửa, tích và đổi điểm |
| Hóa đơn | Quản lý và tra cứu | Xem, in |
| Thực phẩm, kho hàng, hạn sử dụng, khuyến mãi | Quản lý | Chỉ xem |
| Tổng quan, danh mục, đơn vị tính, nhập hàng, hủy thực phẩm, nhà cung cấp | Có | Không |
| Nhân viên, tài khoản, thống kê, cài đặt | Có | Không |
| Trợ lý AI, cấu hình Gemini API | Có | Không |

Bảng trên phản ánh phân quyền trong lớp `util.PhanQuyen` của bản mã nguồn được đối chiếu. Khách hàng là đối tượng được quản lý và phục vụ trong giao dịch tại quầy, không phải vai trò đăng nhập riêng của ứng dụng desktop.

## Công nghệ sử dụng

| Công nghệ | Mục đích |
|---|---|
| Java — JDK 26 | Ngôn ngữ và môi trường chạy ứng dụng |
| Java Swing | Thiết kế giao diện desktop |
| Eclipse IDE | Phát triển, biên dịch và chạy chương trình |
| Microsoft SQL Server | Lưu trữ và xử lý dữ liệu |
| JDBC (Microsoft JDBC Driver) | Kết nối Java với SQL Server |
| FlatLaf 3.8 | Giao diện hiện đại, đồng nhất |
| Apache POI 5.4.1 | Xuất dữ liệu sang Excel |
| jBCrypt 0.4 | Băm và kiểm tra mật khẩu tài khoản ứng dụng |
| Java HTTP Client | Gửi yêu cầu HTTP đến API AI |
| Google Gemini API | Hỗ trợ hỏi đáp và diễn giải dữ liệu |
| Git / GitHub | Quản lý phiên bản mã nguồn |

## Kiến trúc hệ thống

Ứng dụng được tổ chức theo mô hình phân lớp, giúp tách biệt giao diện, xử lý nghiệp vụ và truy cập cơ sở dữ liệu.

```mermaid
flowchart LR
    U[Người dùng] --> V[View - Java Swing]
    V --> S[Service - Xử lý nghiệp vụ]
    S --> D[DAO - Truy cập dữ liệu]
    D --> C[JDBC / DBConnection]
    C --> DB[(SQL Server)]
    S --> A[Gemini API - tùy chọn]
```

### Cấu trúc thư mục

```text
QLCuaHangThucPham/
├── src/
│   ├── config/       # Cấu hình kết nối SQL Server và AI
│   ├── dao/          # Truy vấn và cập nhật dữ liệu
│   ├── main/         # Main.java - điểm khởi động
│   ├── model/        # Các đối tượng dữ liệu
│   ├── service/      # Xử lý nghiệp vụ, dự báo và hỏi đáp AI
│   ├── util/         # Phiên đăng nhập, phân quyền, băm mật khẩu
│   └── view/         # Giao diện Swing và tài nguyên hình ảnh
├── lib/              # Thư viện JAR đã được cung cấp
├── database/         # Thư mục đề xuất để lưu script khởi tạo SQL
├── .classpath        # Cấu hình thư viện Eclipse
├── .project          # Cấu hình dự án Eclipse
├── .settings/        # Thiết lập biên dịch
├── .gitignore        # Loại trừ file tạm và thông tin nhạy cảm
└── README.md
```

Thư mục `lib/` chứa các thư viện JAR đã được đưa lên repository. Thư mục `database/` cần có script khởi tạo SQL đầy đủ. Thư mục `bin/` được Eclipse tạo khi biên dịch và không cần đưa lên GitHub.

### Cơ sở dữ liệu

SQL Server quản lý dữ liệu nghiệp vụ liên quan đến thực phẩm, danh mục, đơn vị tính, nhà cung cấp, lô hàng, phiếu nhập, hóa đơn, phiếu hủy, khách hàng, điểm thành viên, khuyến mãi, nhân viên và tài khoản. Các bảng chi tiết, view và thủ tục lưu trữ theo script của dự án cần được tạo đầy đủ.

## Cài đặt và chạy phần mềm

### Bước 1 — Chuẩn bị môi trường

- JDK 26 (bản phát triển đang dùng JDK 26.0.2.1).
- Eclipse IDE hỗ trợ JDK đã cài đặt.
- Microsoft SQL Server và SQL Server Management Studio (SSMS).
- Các thư viện JAR đã được cung cấp trong thư mục `lib/` của repository.
- Kết nối Internet nếu sử dụng Gemini API.

Cơ sở dữ liệu SQL Server phải hoạt động để đăng nhập và thực hiện các nghiệp vụ lưu trữ. API AI là phần tùy chọn.

### Bước 2 — Lấy mã nguồn

Clone repository bằng URL thực tế trên GitHub:

```bash
git clone <URL_REPOSITORY>
cd <THU_MUC_REPOSITORY>
```

Hoặc chọn **Code → Download ZIP** trên trang repository rồi giải nén.

### Bước 3 — Khởi tạo SQL Server

1. Mở SSMS và kết nối với SQL Server.
2. Mở script SQL khởi tạo do tác giả cung cấp. Tên CSDL trong cấu hình hiện tại là `QLCuaHangThucPham_V2`.
3. Chạy script để tạo CSDL, bảng, ràng buộc, view, procedure và dữ liệu khởi tạo cần thiết.
4. Kiểm tra SQL Server đã chạy và tài khoản kết nối có quyền phù hợp đối với cơ sở dữ liệu.
5. Kiểm tra cổng TCP/IP; cấu hình mặc định của dự án sử dụng `localhost:1433`.

> Khi chuẩn bị repository, tác giả cần bổ sung script SQL đầy đủ, đã loại bỏ dữ liệu cá nhân và bí mật. Có thể đặt tại `database/QLCuaHangThucPham_V2.sql`. Nếu script chưa được cung cấp, chỉ clone mã Java là chưa đủ để chạy các nghiệp vụ.

### Bước 4 — Kiểm tra thư viện

Các thư viện JAR đã được đưa lên GitHub trong thư mục `lib/`, nằm cùng cấp với `src/`. Sau khi clone hoặc tải ZIP, người dùng không cần tải lại thư viện. Kiểm tra thư mục `lib/` có đầy đủ các file sau:

<details>
<summary>Danh sách đầy đủ thư viện theo cấu hình Eclipse hiện tại</summary>

```text
flatlaf-3.8.jar
mssql-jdbc-13.6.2.jre11.jar
jbcrypt-0.4.jar
poi-5.4.1.jar
poi-ooxml-5.4.1.jar
poi-ooxml-lite-5.4.1.jar
commons-codec-1.18.0.jar
commons-collections4-4.4.jar
commons-compress-1.27.1.jar
commons-io-2.18.0.jar
commons-lang3-3.17.0.jar
commons-math3-3.6.1.jar
curvesapi-1.08.jar
log4j-api-2.24.3.jar
log4j-to-slf4j-2.24.3.jar
slf4j-api-2.0.17.jar
slf4j-nop-2.0.17.jar
SparseBitSet-1.3.jar
xmlbeans-5.3.0.jar
```

Nếu có file JAR bị thiếu, kiểm tra lại nội dung repository hoặc yêu cầu tác giả cung cấp đúng phiên bản thư viện.

</details>

### Bước 5 — Import dự án vào Eclipse

1. Chọn **File → Import → General → Existing Projects into Workspace**.
2. Chọn thư mục dự án và nhấn **Finish**.
3. Nhấn chuột phải vào project → **Properties → Java Build Path → Libraries**.
4. Chọn **Classpath**; xóa các tham chiếu JAR cũ bị `missing` (chỉ xóa tham chiếu trong Build Path, không xóa file).
5. Chọn **Add JARs...**, mở thư mục `lib/` của project và thêm đầy đủ các JAR.
6. Kiểm tra **JRE System Library** trỏ đến JDK 26 đã cài đặt.
7. Nhấn **Apply and Close**, sau đó **Project → Clean**.

Nên dùng đường dẫn tương đối của project, ví dụ `lib/flatlaf-3.8.jar`, thay vì đường dẫn tuyệt đối theo máy cá nhân trong `.classpath`.

### Bước 6 — Cấu hình kết nối cơ sở dữ liệu

Hệ thống sử dụng JDBC để kết nối Java với Microsoft SQL Server.
Thông tin kết nối được thiết lập trong file `src/config/DBConnection.java`.

#### Thông tin kết nối mặc định

| Thông số | Giá trị |
|---|---|
| Máy chủ | localhost |
| Cổng kết nối | 1433 |
| Cơ sở dữ liệu | QLCuaHangThucPham_V2 |
| Tài khoản SQL Server | sa |
| Mật khẩu | Biến môi trường DB_PASSWORD |

#### Thiết lập mật khẩu SQL Server trên Windows

1. Nhấn tổ hợp phím `Windows + R`.
2. Nhập `sysdm.cpl` và nhấn Enter.
3. Chọn **Advanced → Environment Variables**.
4. Tại mục **User variables**, chọn **New**.
5. Nhập thông tin:
   - Variable name: `DB_PASSWORD`
   - Variable value: Mật khẩu SQL Server trên máy đang sử dụng.
6. Nhấn **OK** để lưu.
7. Đóng và mở lại Eclipse.

#### Kiểm tra kết nối

- Đảm bảo dịch vụ SQL Server đang hoạt động.
- Đảm bảo TCP/IP được bật và cổng kết nối phù hợp.
- Đảm bảo cơ sở dữ liệu `QLCuaHangThucPham_V2` đã được tạo.
- Kiểm tra tài khoản và mật khẩu SQL Server.

Nếu sử dụng máy chủ, cổng hoặc tài khoản khác với cấu hình mặc định,
cần cập nhật thông tin tương ứng trong `DBConnection.java`.

**Lưu ý:** Mật khẩu SQL Server được đọc từ biến môi trường
`DB_PASSWORD` nhằm tránh công khai thông tin đăng nhập trên GitHub.
Không cần ghi trực tiếp mật khẩu vào mã nguồn.

### Bước 7 — Khởi động

1. Mở `src/main/Main.java`.
2. Nhấn chuột phải → **Run As → Java Application**.
3. Đăng nhập bằng tài khoản đã được thiết lập trong CSDL.
4. Nếu CSDL mới hoàn toàn chưa có tài khoản, chọn **Khởi tạo quản lý lần đầu**. Chức năng yêu cầu bản ghi nhân viên có chức vụ quản lý đang hoạt động và mã khởi tạo hợp lệ được cấp từ SQL Server theo script thiết lập.
5. Sau khi đăng nhập quản lý, có thể tạo tài khoản cho nhân viên tại trang **Tài khoản**.

Không có mật khẩu mặc định công khai dùng chung cho mọi bản cài đặt.

## Cấu hình Gemini API

Có thể sử dụng các chức năng nghiệp vụ, dự báo và hỏi đáp nội bộ mà không cần Gemini API. Để bật mô hình AI trực tuyến, quản lý cần chuẩn bị API Key của riêng mình.

### Cách 1 — Cấu hình trên phần mềm (khuyến nghị)

1. Truy cập [Google AI Studio](https://aistudio.google.com/api-keys).
2. Đăng nhập bằng tài khoản Google.
3. Chọn **Create API Key** để tạo và sao chép API Key.
4. Đăng nhập FreshMart bằng tài khoản quản lý.
5. Mở **Cài đặt → Trợ lý AI**.
6. Chọn **Nhập API key Gemini cho phiên này** tại mục Nguồn cấu hình.
7. Nhập tên mô hình được tài khoản hỗ trợ và API Key.
8. Nhấn **Kiểm tra kết nối**, sau đó **Lưu cấu hình**.
9. Mở **Trợ lý AI → Hỏi đáp AI**, làm mới dữ liệu và tích chọn **Sử dụng mô hình AI qua API**.
10. Nhập câu hỏi phù hợp và xác nhận trước khi gửi dữ liệu.

**Lưu ý:**

- API Key chỉ có hiệu lực trong phiên đăng nhập hiện tại, không lưu vào SQL Server hay mã nguồn.
- API Key không bắt buộc để sử dụng phần mềm.
- Khi không có API Key, hệ thống vẫn hỗ trợ dự báo nhập hàng, phân tích hạn sử dụng và hỏi đáp nội bộ.
- Việc sử dụng Gemini API phụ thuộc vào hạn mức và quyền truy cập của tài khoản Google.

### Cách 2 — Cấu hình qua biến môi trường

| Biến môi trường | Giá trị |
|---|---|
| `FRESHMART_AI_URL` | `https://generativelanguage.googleapis.com/v1beta/openai/chat/completions` |
| `FRESHMART_AI_MODEL` | Mã mô hình Gemini được hỗ trợ |
| `FRESHMART_AI_KEY` | API key cá nhân |

Ví dụ trên Windows PowerShell, thiết lập ở phạm vi người dùng:

```powershell
[Environment]::SetEnvironmentVariable("FRESHMART_AI_URL", "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions", "User")
[Environment]::SetEnvironmentVariable("FRESHMART_AI_MODEL", "gemini-3.5-flash-lite", "User")
[Environment]::SetEnvironmentVariable("FRESHMART_AI_KEY", "YOUR_GEMINI_API_KEY", "User")
```

Giá trị model trên là mặc định trong mã nguồn được đối chiếu; thay bằng model thực tế được Google cấp quyền truy cập nếu cần. Thay `YOUR_GEMINI_API_KEY` bằng khóa riêng trên máy, không đăng khóa lên GitHub. Đóng và mở lại Eclipse sau khi thiết lập biến môi trường. Trong Cài đặt AI, chọn **Dùng biến môi trường**.

Hạn mức hoặc chi phí API phụ thuộc vào model và dự án Google AI Studio. Không cần bật dịch vụ trả phí chỉ để sử dụng các chức năng nội bộ của FreshMart.

## Kiểm thử

Các kịch bản kiểm thử đề xuất trước khi trình diễn hoặc bàn giao:

| Nhóm kiểm thử | Kết quả mong đợi |
|---|---|
| Đăng nhập và phân quyền | Tài khoản hợp lệ đăng nhập được; nhân viên không truy cập các chức năng dành riêng cho quản lý. |
| Nhập hàng | Lưu phiếu nhập và lô hàng, cập nhật tồn kho đúng số lượng. |
| Bán hàng | Lập hóa đơn, tính tiền và điểm thành viên; không bán vượt lượng tồn được phép bán. |
| Hủy thực phẩm | Ghi nhận phiếu hủy, giảm tồn, xác định giá trị thiệt hại. |
| Hóa đơn và thống kê | Số liệu khớp với giao dịch và bộ lọc; xuất Excel mở được. |
| Trợ lý AI | Nội bộ trả lời câu hỏi được hỗ trợ; API phản hồi với cấu hình hợp lệ; có xử lý khi API lỗi. |
| Lưu trữ | Sau khi đóng và mở lại, dữ liệu đã lưu vẫn tồn tại trong SQL Server. |

Nên kiểm thử trên CSDL riêng với dữ liệu giả lập, không sử dụng dữ liệu khách hàng thật.

## Khắc phục lỗi thường gặp

| Lỗi / hiện tượng | Cách khắc phục |
|---|---|
| `NoClassDefFoundError` đối với `FlatLightLaf` hoặc `BCrypt` | Kiểm tra JAR tương ứng trong Java Build Path và Dependencies của Run Configurations. |
| `The archive ... does not exist` | Xóa tham chiếu library cũ bị missing, thêm lại JAR từ `lib/` bằng Add JARs. |
| Eclipse xuất hiện nhiều lựa chọn chạy Main | Chọn cấu hình Java Application đúng project, main class `main.Main`; xóa riêng cấu hình chạy trùng nếu không dùng. |
| FlatLaf cảnh báo restricted native access | Với thư viện tin cậy, có thể thêm `--enable-native-access=ALL-UNNAMED` trong **Run Configurations → Arguments → VM arguments**. Đây là cảnh báo, không nhất thiết làm chương trình dừng. |
| Không kết nối được CSDL | Kiểm tra SQL Server, cổng, tên CSDL, quyền truy cập, thông tin đăng nhập và JDBC driver. |
| Không tích được tùy chọn AI qua API | Kiểm tra quyền quản lý, cấu hình API và nguồn cấu hình hiện tại. |
| API trả HTTP 400 / 401 / 403 | Kiểm tra API key, model, endpoint và quyền của dự án. |
| API trả HTTP 404 / 429 | Kiểm tra model/endpoint đối với 404; kiểm tra hạn mức và tốc độ gọi API đối với 429. |
| AI báo chưa đủ dữ liệu dự báo | Bổ sung lịch sử giao dịch thật đủ dài hoặc sử dụng chế độ dữ liệu mẫu để minh họa. |

## Bảo mật và lưu ý

- Mật khẩu tài khoản ứng dụng được băm bằng jBCrypt; không lưu mật khẩu đăng nhập dưới dạng văn bản thuần.
- Không đưa API key, mật khẩu SQL Server hoặc dữ liệu khách hàng thật vào repository.
- Nếu thông tin đăng nhập hoặc API key đã bị công khai, thu hồi/thay mới và xử lý thông tin nhạy cảm đã xuất hiện trong lịch sử Git.
- Dùng tài khoản SQL có quyền phù hợp; không dùng tài khoản quản trị SQL trong môi trường triển khai thực tế nếu không cần thiết.
- `trustServerCertificate=true` chỉ nên sử dụng cho môi trường phát triển cục bộ; triển khai thực tế cần chứng chỉ tin cậy.
- Dữ liệu khách hàng, điểm thành viên và các truy vấn nhạy cảm được xử lý nội bộ theo phạm vi trợ lý đã xây dựng. Không nhập thông tin cá nhân hoặc mật khẩu vào câu hỏi gửi API.
- Không gửi thư mục `bin/`, file `.class`, metadata workspace, file log, cấu hình bí mật hay bản sao CSDL chứa dữ liệu thật lên GitHub.
- Giữ `.project`, `.classpath` sử dụng đường dẫn tương đối, các thư viện trong `lib/` và cấu hình biên dịch cần thiết để người khác có thể import dự án.
- Phần mềm phục vụ học tập và minh họa nghiệp vụ; cần kiểm thử bổ sung trước khi triển khai trong môi trường kinh doanh thực tế.

## Hướng phát triển

- Nâng cấp cấu hình CSDL từ biến môi trường và chuẩn hóa quy trình cài đặt.
- Tự động hóa quản lý thư viện bằng Maven hoặc Gradle.
- Bổ sung kiểm thử tự động cho nghiệp vụ và phân quyền.
- Mở rộng quản lý công nợ, báo cáo tài chính và hỗ trợ nhiều chi nhánh.
- Nâng cao độ chính xác của dự báo và khả năng hiểu câu hỏi tiếng Việt.
- Bổ sung cơ chế sao lưu, phục hồi và giám sát dữ liệu.
- Xây dựng bộ cài đặt desktop để triển khai thuận tiện hơn.

## Thông tin tác giả

- **Tác giả:** Nguyễn Chí Khiêm
- **Đề tài:** Xây dựng phần mềm quản lý cửa hàng thực phẩm FreshMart
- **Học phần:** Đồ án 2 — Chuyên ngành Công nghệ thông tin
- **Đơn vị đào tạo:** Khoa Công nghệ thông tin, Trường Đại học Nam Cần Thơ
- **Giảng viên hướng dẫn:** ThS. Trần Văn Thiện
- **Năm thực hiện:** 2026

---

FreshMart — Tươi mỗi ngày, khỏe mỗi nhà.
