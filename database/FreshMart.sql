USE master;
GO
IF DB_ID(N'QLCuaHangThucPham_V2') IS NULL
    EXEC(N'CREATE DATABASE QLCuaHangThucPham_V2');
GO
USE QLCuaHangThucPham_V2;
GO
SET NOCOUNT ON;
SET XACT_ABORT ON;
SET ANSI_NULLS ON;
SET ANSI_PADDING ON;
SET ANSI_WARNINGS ON;
SET ARITHABORT ON;
SET CONCAT_NULL_YIELDS_NULL ON;
SET QUOTED_IDENTIFIER ON;
SET NUMERIC_ROUNDABORT OFF;
IF DB_NAME() <> N'QLCuaHangThucPham_V2' OR EXISTS
    (SELECT 1 FROM sys.objects WHERE is_ms_shipped=0 AND type IN ('U','V'))
BEGIN
    THROW 50001, N'Dừng cài đặt. Hãy kiểm tra tên CSDL và các bảng đã có. Không cần chạy lại nếu đã cài thành công.', 1;
END;
BEGIN TRY
BEGIN TRANSACTION;

-- 1. ChucVu
CREATE TABLE dbo.ChucVu (
    MaChucVu int IDENTITY(1,1) PRIMARY KEY,
    TenChucVu nvarchar(50) NOT NULL UNIQUE
);

-- 2. NhanVien
CREATE TABLE dbo.NhanVien (
    MaNhanVien int IDENTITY(1,1) PRIMARY KEY,
    HoTen nvarchar(100) NOT NULL,
    GioiTinh nvarchar(15) NULL,
    NgaySinh date NULL,
    NgayVaoLam date NOT NULL DEFAULT CONVERT(date,GETDATE()),
    SoDienThoai varchar(15) NULL,
    Email varchar(120) NULL,
    DiaChi nvarchar(255) NULL,
    MaChucVu int NOT NULL REFERENCES dbo.ChucVu(MaChucVu),
    TrangThai bit NOT NULL DEFAULT 1,
    CHECK (NgaySinh < NgayVaoLam)
);

-- 3. TaiKhoan
CREATE TABLE dbo.TaiKhoan (
    MaTaiKhoan int IDENTITY(1,1) PRIMARY KEY,
    TenDangNhap varchar(50) NOT NULL UNIQUE,
    MatKhau varchar(255) NOT NULL,
    MaNhanVien int NOT NULL REFERENCES dbo.NhanVien(MaNhanVien),
    NgayTao datetime2(0) NOT NULL DEFAULT SYSDATETIME(),
    TrangThai bit NOT NULL DEFAULT 1,
    UNIQUE (MaNhanVien)
);

-- 4. DanhMuc
CREATE TABLE dbo.DanhMuc (
    MaDanhMuc int IDENTITY(1,1) PRIMARY KEY,
    TenDanhMuc nvarchar(100) NOT NULL UNIQUE,
    MoTa nvarchar(255) NULL,
    TrangThai bit NOT NULL DEFAULT 1
);

-- 5. DonViTinh
CREATE TABLE dbo.DonViTinh (
    MaDonViTinh int IDENTITY(1,1) PRIMARY KEY,
    TenDonViTinh nvarchar(30) NOT NULL UNIQUE,
    TrangThai bit NOT NULL DEFAULT 1
);

-- 6. SanPham
CREATE TABLE dbo.SanPham (
    MaSanPham int IDENTITY(1,1) PRIMARY KEY,
    TenSanPham nvarchar(150) NOT NULL,
    MaDanhMuc int NOT NULL REFERENCES dbo.DanhMuc(MaDanhMuc),
    MaDonViTinh int NOT NULL REFERENCES dbo.DonViTinh(MaDonViTinh),
    MaVach varchar(50) NULL,
    GiaBan decimal(18,2) NOT NULL CHECK (GiaBan>0),
    HinhAnh nvarchar(255) NULL,
    MoTa nvarchar(500) NULL,
    MucTonToiThieu decimal(12,3) NOT NULL DEFAULT 5 CHECK (MucTonToiThieu>=0),
    TrangThai bit NOT NULL DEFAULT 1
);

-- 7. NhaCungCap
CREATE TABLE dbo.NhaCungCap (
    MaNhaCungCap int IDENTITY(1,1) PRIMARY KEY,
    TenNhaCungCap nvarchar(150) NOT NULL,
    MaSoThue varchar(20) NULL,
    SoDienThoai varchar(15) NULL,
    Email varchar(120) NULL,
    DiaChi nvarchar(255) NULL,
    TrangThai bit NOT NULL DEFAULT 1
);
-- 8. KhachHang
CREATE TABLE dbo.KhachHang (
    MaKhachHang int IDENTITY(1,1) PRIMARY KEY,
    HoTen nvarchar(100) NOT NULL,
    SoDienThoai varchar(15) NULL,
    Email varchar(120) NULL,
    DiaChi nvarchar(255) NULL,
    NgayDangKy datetime2(0) NOT NULL DEFAULT SYSDATETIME()
);
-- 9. PhieuNhap
CREATE TABLE dbo.PhieuNhap (
    MaPhieuNhap int IDENTITY(1,1) PRIMARY KEY,
    MaNhanVien int NOT NULL REFERENCES dbo.NhanVien(MaNhanVien),
    MaNhaCungCap int NOT NULL REFERENCES dbo.NhaCungCap(MaNhaCungCap),
    NgayNhap datetime2(0) NOT NULL DEFAULT SYSDATETIME(),
    GhiChu nvarchar(255) NULL
);
-- 10. ChiTietPhieuNhap
CREATE TABLE dbo.ChiTietPhieuNhap (
    MaChiTietNhap int IDENTITY(1,1) PRIMARY KEY,
    MaPhieuNhap int NOT NULL REFERENCES dbo.PhieuNhap(MaPhieuNhap),
    MaSanPham int NOT NULL REFERENCES dbo.SanPham(MaSanPham),
    SoLuong decimal(12,3) NOT NULL CHECK (SoLuong > 0),
    GiaNhap decimal(18,2) NOT NULL CHECK (GiaNhap>=0)
);
-- 11. LoHang
CREATE TABLE dbo.LoHang (
	MaLoHang int IDENTITY(1,1) PRIMARY KEY,
    MaChiTietNhap int NOT NULL UNIQUE REFERENCES dbo.ChiTietPhieuNhap(MaChiTietNhap),
    MaLoNhaSanXuat nvarchar(60) NULL,
    NgaySanXuat date NULL,
    HanSuDung date NOT NULL,
    PhanTramGiamGia decimal(5,2) NOT NULL DEFAULT 0 CHECK (PhanTramGiamGia BETWEEN 0 AND 100),
    CHECK (HanSuDung>=NgaySanXuat)
);

-- 12. HoaDon
CREATE TABLE dbo.HoaDon (
    MaHoaDon int IDENTITY(1,1) PRIMARY KEY,
    MaNhanVien int NOT NULL REFERENCES dbo.NhanVien(MaNhanVien),
    MaKhachHang int NULL REFERENCES dbo.KhachHang(MaKhachHang),
    NgayLap datetime2(0) NOT NULL DEFAULT SYSDATETIME(),
    GiamGia decimal(18,2) NOT NULL DEFAULT 0 CHECK (GiamGia>=0),
    PhuongThucThanhToan nvarchar(50) NOT NULL DEFAULT N'Tiền mặt',
    TrangThai nvarchar(30) NOT NULL DEFAULT N'Đã thanh toán' CHECK (TrangThai IN (N'Đã thanh toán',N'Đã hủy'))
);

-- 13. ChiTietHoaDon
CREATE TABLE dbo.ChiTietHoaDon (
    MaChiTietHoaDon int IDENTITY(1,1) PRIMARY KEY,
    MaHoaDon int NOT NULL REFERENCES dbo.HoaDon(MaHoaDon),
    MaLoHang int NOT NULL REFERENCES dbo.LoHang(MaLoHang),
    SoLuong decimal(12,3) NOT NULL CHECK (SoLuong > 0),
    DonGia decimal(18,2) NOT NULL CHECK (DonGia>=0),
    PhanTramGiamGia decimal(5,2) NOT NULL DEFAULT 0 CHECK (PhanTramGiamGia BETWEEN 0 AND 100),
    UNIQUE (MaHoaDon,MaLoHang)
);

-- 14. PhieuHuy
CREATE TABLE dbo.PhieuHuy (
    MaPhieuHuy int IDENTITY(1,1) PRIMARY KEY,
    MaNhanVien int NOT NULL REFERENCES dbo.NhanVien(MaNhanVien),
    NgayHuy datetime2(0) NOT NULL DEFAULT SYSDATETIME(),
    LyDo nvarchar(255) NOT NULL
);

-- 15. ChiTietPhieuHuy
CREATE TABLE dbo.ChiTietPhieuHuy (
    MaChiTietHuy int IDENTITY(1,1) PRIMARY KEY,
    MaPhieuHuy int NOT NULL REFERENCES dbo.PhieuHuy(MaPhieuHuy),
    MaLoHang int NOT NULL REFERENCES dbo.LoHang(MaLoHang),
    SoLuong decimal(12,3) NOT NULL CHECK (SoLuong > 0),
    UNIQUE (MaPhieuHuy,MaLoHang)
);

-- 16. LichSuDiem
CREATE TABLE dbo.LichSuDiem (
    MaLichSu int IDENTITY(1,1) PRIMARY KEY,
    MaHoaDon int NOT NULL REFERENCES dbo.HoaDon(MaHoaDon),
    SoDiem int NOT NULL CHECK (SoDiem<>0),
    NgayGiaoDich datetime2(0) NOT NULL DEFAULT SYSDATETIME(),
    GhiChu nvarchar(255) NULL
);

-- 17. KhuyenMai
CREATE TABLE dbo.KhuyenMai (
    MaKhuyenMai int IDENTITY(1,1) PRIMARY KEY,
    TenKhuyenMai nvarchar(150) NOT NULL,
    PhanTramGiam decimal(5,2) NOT NULL CHECK (PhanTramGiam BETWEEN 0 AND 100),
    NgayBatDau date NOT NULL,
    NgayKetThuc date NOT NULL,
    TrangThai bit NOT NULL DEFAULT 1,
    CHECK (NgayKetThuc>=NgayBatDau)
);

-- 18. ChiTietKhuyenMai
CREATE TABLE dbo.ChiTietKhuyenMai (
    MaKhuyenMai int NOT NULL REFERENCES dbo.KhuyenMai(MaKhuyenMai),
    MaSanPham int NOT NULL REFERENCES dbo.SanPham(MaSanPham),
    PRIMARY KEY (MaKhuyenMai,MaSanPham)
);

-- 19. NhatKyHoatDong
CREATE TABLE dbo.NhatKyHoatDong (
    MaNhatKy int IDENTITY(1,1) PRIMARY KEY,
    MaTaiKhoan int NOT NULL REFERENCES dbo.TaiKhoan(MaTaiKhoan),
    HanhDong nvarchar(100) NOT NULL,
    NoiDung nvarchar(500) NULL,
    ThoiGian datetime2(0) NOT NULL DEFAULT SYSDATETIME()
);
CREATE UNIQUE INDEX UX_NhanVien_SoDienThoai ON dbo.NhanVien(SoDienThoai) WHERE SoDienThoai IS NOT NULL;
CREATE UNIQUE INDEX UX_KhachHang_SoDienThoai ON dbo.KhachHang(SoDienThoai) WHERE SoDienThoai IS NOT NULL;
CREATE UNIQUE INDEX UX_SanPham_MaVach ON dbo.SanPham(MaVach) WHERE MaVach IS NOT NULL;
CREATE UNIQUE INDEX UX_NhaCungCap_MaSoThue ON dbo.NhaCungCap(MaSoThue) WHERE MaSoThue IS NOT NULL;
CREATE INDEX IX_Ban_Lo ON dbo.ChiTietHoaDon(MaLoHang);
CREATE INDEX IX_Huy_Lo ON dbo.ChiTietPhieuHuy(MaLoHang);
CREATE INDEX IX_Nhap_SP ON dbo.ChiTietPhieuNhap(MaSanPham);
-- Mỗi dòng nhập tương ứng một lô. Tồn = nhập - bán thành công - hủy.
-- Khi bán/hủy, Java phải khóa lô (UPDLOCK,HOLDLOCK) trong transaction
-- rồi đọc lại tồn, kiểm tra số lượng, hạn bán và giảm giá trước khi ghi.
-- Điểm chỉ ghi cho hóa đơn có khách hàng. Số dương là tích, âm là đổi.
-- Tài khoản sẽ được tạo bằng Java với mật khẩu đã băm BCrypt.

EXEC(N'CREATE VIEW dbo.V_ChiTietPhieuNhap AS
SELECT c.*, p.TenSanPham, l.MaLoHang, l.HanSuDung,
 CAST(c.SoLuong*c.GiaNhap AS decimal(18,2)) ThanhTien
FROM dbo.ChiTietPhieuNhap c JOIN dbo.SanPham p ON p.MaSanPham=c.MaSanPham
LEFT JOIN dbo.LoHang l ON l.MaChiTietNhap=c.MaChiTietNhap');

EXEC(N'CREATE VIEW dbo.V_ChiTietHoaDon AS
SELECT d.*, c.MaSanPham, p.TenSanPham,
 CAST(d.SoLuong*d.DonGia*(1-d.PhanTramGiamGia/100.0) AS decimal(18,2)) ThanhTien,
 CAST(d.SoLuong*c.GiaNhap AS decimal(18,2)) GiaVon
FROM dbo.ChiTietHoaDon d JOIN dbo.LoHang l ON l.MaLoHang=d.MaLoHang
JOIN dbo.ChiTietPhieuNhap c ON c.MaChiTietNhap=l.MaChiTietNhap
JOIN dbo.SanPham p ON p.MaSanPham=c.MaSanPham');

EXEC(N'CREATE VIEW dbo.V_CanhBaoHanSuDung AS
WITH ton AS (
 SELECT l.MaLoHang,c.MaSanPham,p.TenSanPham,l.HanSuDung,l.PhanTramGiamGia,
 DATEDIFF(day,GETDATE(),l.HanSuDung) SoNgayConLai,
 CAST(c.SoLuong-ISNULL(b.SL,0)-ISNULL(x.SL,0) AS decimal(16,3)) SoLuongTon
 FROM dbo.LoHang l JOIN dbo.ChiTietPhieuNhap c ON c.MaChiTietNhap=l.MaChiTietNhap
 JOIN dbo.SanPham p ON p.MaSanPham=c.MaSanPham
 LEFT JOIN (SELECT d.MaLoHang,CAST(SUM(d.SoLuong) AS decimal(16,3)) SL
   FROM dbo.ChiTietHoaDon d JOIN dbo.HoaDon h ON h.MaHoaDon=d.MaHoaDon
   WHERE h.TrangThai=N''Đã thanh toán'' GROUP BY d.MaLoHang) b ON b.MaLoHang=l.MaLoHang
 LEFT JOIN (SELECT MaLoHang,CAST(SUM(SoLuong) AS decimal(16,3)) SL
   FROM dbo.ChiTietPhieuHuy GROUP BY MaLoHang) x ON x.MaLoHang=l.MaLoHang
)
SELECT ton.*, CASE WHEN SoNgayConLai<0 THEN N''Đã hết hạn''
 WHEN SoNgayConLai<=3 THEN N''Cần xử lý'' WHEN SoNgayConLai<=7 THEN N''Sắp hết hạn''
 ELSE N''Còn hạn'' END TrangThai FROM ton');

EXEC(N'CREATE VIEW dbo.V_TonKho AS
SELECT p.MaSanPham,p.TenSanPham,m.TenDanhMuc,u.TenDonViTinh AS DonViTinh,
 p.GiaBan,p.MucTonToiThieu,ISNULL(SUM(t.SoLuongTon),0) TongTonKho,
 SUM(CASE WHEN t.SoNgayConLai>=0 AND p.TrangThai=1 THEN t.SoLuongTon ELSE 0 END) TonCoTheBan
FROM dbo.SanPham p JOIN dbo.DanhMuc m ON m.MaDanhMuc=p.MaDanhMuc
JOIN dbo.DonViTinh u ON u.MaDonViTinh=p.MaDonViTinh
LEFT JOIN dbo.V_CanhBaoHanSuDung t ON t.MaSanPham=p.MaSanPham
GROUP BY p.MaSanPham,p.TenSanPham,m.TenDanhMuc,u.TenDonViTinh,p.GiaBan,p.MucTonToiThieu');

EXEC(N'CREATE VIEW dbo.V_LoiNhuan AS
WITH g AS (
 SELECT MaHoaDon,CAST(SUM(ThanhTien) AS decimal(22,2)) TongTien,
 CAST(SUM(GiaVon) AS decimal(22,2)) GiaVon FROM dbo.V_ChiTietHoaDon GROUP BY MaHoaDon
)
SELECT h.MaHoaDon,h.NgayLap,g.TongTien,h.GiamGia,g.TongTien-h.GiamGia ThanhToan,
 g.GiaVon,g.TongTien-h.GiamGia-g.GiaVon LoiNhuanGop
FROM dbo.HoaDon h JOIN g ON g.MaHoaDon=h.MaHoaDon WHERE h.TrangThai=N''Đã thanh toán''');

EXEC(N'CREATE VIEW dbo.V_DoanhThuNgay AS
SELECT CAST(NgayLap AS date) Ngay, COUNT(*) SoHoaDon,
 SUM(ThanhToan) DoanhThu,SUM(LoiNhuanGop) LoiNhuanGop
FROM dbo.V_LoiNhuan GROUP BY CAST(NgayLap AS date)');

EXEC(N'CREATE VIEW dbo.V_SanPhamBanChay AS
SELECT d.MaSanPham,d.TenSanPham,SUM(d.SoLuong) SoLuongBan,
 DENSE_RANK() OVER (ORDER BY SUM(d.SoLuong) DESC) XepHang
FROM dbo.V_ChiTietHoaDon d JOIN dbo.HoaDon h ON h.MaHoaDon=d.MaHoaDon
WHERE h.TrangThai=N''Đã thanh toán'' GROUP BY d.MaSanPham,d.TenSanPham');

EXEC(N'CREATE VIEW dbo.V_ThongKeHuyHang AS
SELECT h.MaPhieuHuy,h.NgayHuy,h.LyDo,d.MaLoHang,c.MaSanPham,c.TenSanPham,d.SoLuong,
 CAST(d.SoLuong*c.GiaNhap AS decimal(18,2)) ThietHai
FROM dbo.PhieuHuy h JOIN dbo.ChiTietPhieuHuy d ON d.MaPhieuHuy=h.MaPhieuHuy
JOIN dbo.V_ChiTietPhieuNhap c ON c.MaLoHang=d.MaLoHang');

EXEC(N'CREATE VIEW dbo.V_DiemKhachHang AS
SELECT k.MaKhachHang,k.HoTen,ISNULL(SUM(CONVERT(bigint,d.SoDiem)),0) DiemTichLuy
FROM dbo.KhachHang k LEFT JOIN dbo.HoaDon h ON h.MaKhachHang=k.MaKhachHang AND h.TrangThai=N''Đã thanh toán''
LEFT JOIN dbo.LichSuDiem d ON d.MaHoaDon=h.MaHoaDon GROUP BY k.MaKhachHang,k.HoTen');

-- Dữ liệu minh họa. Ngày hết hạn tính theo ngày chạy script.
DECLARE @d date=CAST(GETDATE() AS date);
INSERT dbo.ChucVu(TenChucVu) VALUES (N'Quản lý'),(N'Nhân viên');
INSERT dbo.NhanVien(HoTen,MaChucVu) VALUES (N'Nguyễn Văn An',1),(N'Trần Thị Bình',2);
INSERT dbo.DanhMuc(TenDanhMuc) VALUES (N'Rau củ'),(N'Thịt cá'),(N'Sữa và chế phẩm'),(N'Đồ uống'),(N'Đông lạnh'),(N'Gia vị'),(N'Bánh kẹo'),(N'Trái cây');
INSERT dbo.DonViTinh(TenDonViTinh) VALUES (N'kg'),(N'Hộp'),(N'Lon'),(N'Chai'),(N'Gói');
INSERT dbo.SanPham(TenSanPham,MaDanhMuc,MaDonViTinh,MaVach,GiaBan) VALUES
(N'Cà rốt',1,1,'SP001',25000),(N'Cà chua',1,1,'SP002',30000),
(N'Thịt heo',2,1,'SP003',120000),(N'Sữa Vinamilk',3,2,'SP004',8000),(N'Coca Cola',4,3,'SP005',12000);
INSERT dbo.NhaCungCap(TenNhaCungCap) VALUES (N'Thực phẩm xanh'),(N'Sữa Việt');
INSERT dbo.KhachHang(HoTen) VALUES (N'Lê Văn Nam'),(N'Phạm Thị Hoa');
INSERT dbo.PhieuNhap(MaNhanVien,MaNhaCungCap,NgayNhap) VALUES (1,1,DATEADD(day,-2,@d)),(1,2,@d);
INSERT dbo.ChiTietPhieuNhap(MaPhieuNhap,MaSanPham,SoLuong,GiaNhap) VALUES
(1,1,10,15000),(1,2,4,18000),(1,3,8,95000),(1,5,24,8500),(2,4,50,6000),(2,4,100,6000);
INSERT dbo.LoHang(MaChiTietNhap,MaLoNhaSanXuat,HanSuDung) VALUES
(1,'CR01',DATEADD(day,5,@d)),(2,'CC01',DATEADD(day,-1,@d)),
(3,'TH01',DATEADD(day,1,@d)),(4,'CO01',DATEADD(day,180,@d)),
(5,'SU01',DATEADD(day,2,@d)),(6,'SU02',DATEADD(day,30,@d));
INSERT dbo.HoaDon(MaNhanVien,MaKhachHang) VALUES (2,1);
INSERT dbo.ChiTietHoaDon(MaHoaDon,MaLoHang,SoLuong,DonGia) VALUES (1,5,5,8000);
INSERT dbo.LichSuDiem(MaHoaDon,SoDiem) VALUES (1,4);
INSERT dbo.PhieuHuy(MaNhanVien,LyDo) VALUES (1,N'Cà rốt bị dập');
INSERT dbo.ChiTietPhieuHuy(MaPhieuHuy,MaLoHang,SoLuong) VALUES (1,1,0.5);
INSERT dbo.KhuyenMai(TenKhuyenMai,PhanTramGiam,NgayBatDau,NgayKetThuc)
VALUES (N'Ưu đãi đồ uống',10,@d,DATEADD(day,7,@d));
INSERT dbo.ChiTietKhuyenMai(MaKhuyenMai,MaSanPham) VALUES (1,5);

-- Đối chiếu trước khi lưu. Nếu sai, hoàn tác toàn bộ bảng, view và dữ liệu.
EXEC(N'
IF (SELECT COUNT(*) FROM sys.tables WHERE is_ms_shipped=0)<>19
 OR (SELECT COUNT(*) FROM sys.views WHERE is_ms_shipped=0)<>9
 OR NOT EXISTS (SELECT 1 FROM dbo.V_TonKho WHERE MaSanPham=4 AND TonCoTheBan=145)
 OR NOT EXISTS (SELECT 1 FROM dbo.V_TonKho WHERE MaSanPham=1 AND TongTonKho=9.5)
 OR NOT EXISTS (SELECT 1 FROM dbo.V_TonKho WHERE MaSanPham=2 AND TonCoTheBan=0)
 OR NOT EXISTS (SELECT 1 FROM dbo.V_DoanhThuNgay WHERE DoanhThu=40000 AND LoiNhuanGop=10000)
 OR NOT EXISTS (SELECT 1 FROM dbo.V_DiemKhachHang WHERE MaKhachHang=1 AND DiemTichLuy=4)
BEGIN
 THROW 50002, N''Dữ liệu mẫu chưa khớp.'', 1;
END;
SELECT DB_NAME() TenCSDL, (SELECT COUNT(*) FROM sys.tables WHERE is_ms_shipped=0) SoBang,
 (SELECT COUNT(*) FROM sys.views WHERE is_ms_shipped=0) SoView;
SELECT * FROM dbo.V_TonKho ORDER BY MaSanPham;
SELECT * FROM dbo.V_CanhBaoHanSuDung WHERE SoLuongTon>0 ORDER BY HanSuDung,MaLoHang;
SELECT * FROM dbo.V_DoanhThuNgay;
');
COMMIT TRANSACTION;
PRINT N'Khởi tạo thành công QLCuaHangThucPham_V2';
END TRY
BEGIN CATCH
    IF XACT_STATE()<>0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
GO