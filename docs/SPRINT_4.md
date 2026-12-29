# 🧩 Kế Hoạch Sprint 4: Hoàn Thiện Toàn Bộ UC Còn Lại Theo Chuẩn `mapper/`
### Dự án: Website Quản Lý Chuỗi Khách Sạn UTEHotel
- **Chiến lược triển khai:** Hoàn thành dứt điểm **100% các Use Case còn thiếu** (`UC21`, `UC23`, `UC27`, `UC29`) và áp dụng ngay kiến trúc **`com.hotel.chain.mapper`** cho toàn bộ code viết mới. **Giữ nguyên hoàn toàn các UC cũ đang chạy ổn định** (chưa refactor code cũ trong Sprint này — chuyển sang `SPRINT_5.md` sau khi tất cả tính năng đã merge xong vào `developing`).
- **Thời gian thực hiện dự kiến:** 1–2 tuần (7–10 ngày).
- **Mục tiêu Sprint (Sprint Goal):**
  - Hoàn thiện **100% danh mục 35 Use Case (`UC01`–`UC35`)**, không còn chức năng bỏ trống ở vai trò Manager và Admin.
  - Khởi tạo những lớp Mapper chuẩn đầu tiên trong `src/main/java/com/hotel/chain/mapper/` làm mẫu thống nhất cho cả nhóm trước khi bước vào Sprint 5:
    - `ChainDashboardMapper` (`UC23`)
    - `ChainFinancialReportMapper` (`UC29`)
    - `BranchStaffMapper` (`UC21`)
    - `SharedCatalogMapper` (`UC27`)
  - Cập nhật thanh điều hướng (`navbar.html`) và `LoginSuccessHandler` để kết nối mượt mà các màn hình mới (`/admin/dashboard`, `/admin/reports`, `/admin/catalogs`, `/manager/staff`).
- **Tiêu chuẩn hoàn thành (Definition of Done - DoD):**
  - Cả 4 UC (`UC21`, `UC23`, `UC27`, `UC29`) có đủ Controller → Service → Mapper → Repository → Thymeleaf View → Integration/Unit Test.
  - 100% lớp trong `com.hotel.chain.mapper` tuân thủ **Quy ước Mapper Chuẩn** bên dưới (thuần Java `@Component`, không inject `*Repository`).
  - Cổng CI `./mvnw -B clean verify` và `Docker Build Check` xanh 100% trên mọi PR vào `developing`.

---

## 1. Quy Ước Bắt Buộc Cho Tầng `mapper/` (Áp Dụng Từ Sprint 4 Trở Đi)

Trước khi bắt đầu code, cả 4 thành viên thống nhất 5 quy tắc sau cho mọi lớp trong `src/main/java/com/hotel/chain/mapper/`:

1. **Dùng Spring `@Component` Manual Mapper thuần Java** (không cài MapStruct vào `pom.xml` để tránh xung đột annotation processor với Lombok và linh hoạt với cả `@Builder` lẫn Java `record`).
2. **Repository-free (Tuyệt đối không gọi DB trong Mapper):** Không inject `*Repository` vào bất kỳ `*Mapper` nào. Service truy vấn dữ liệu phụ trước (vd: `HotelBranch`, `Map<Long, ...>`) rồi truyền vào hàm mapper.
3. **Không chứa business logic / security:** `PasswordEncoder`, sinh token, kiểm tra trùng lặp, kiểm tra quyền chi nhánh vẫn đặt ở tầng `Service`.
4. **Quy ước đặt tên phương thức thống nhất:**
   - `toDto(...)` / `toRowDto(...)` / `toDetailDto(...)`: Entity / Projection → Response DTO
   - `toEntity(...)`: Request DTO → Entity mới
   - `updateEntity(entity, form)`: Cập nhật các trường từ Form Request vào Entity sẵn có
   - `toFormRequest(rowDto)`: Response DTO → Form Request (phục vụ màn hình Edit Thymeleaf)
5. **Không chạm vào các UC cũ đã ổn định** trong Sprint 4 để tránh merge conflict chéo giữa 4 nhánh.

---

## 2. Phân Công Chi Tiết 4 Thành Viên (Zero File Conflict)

| Thành viên | Use Case phụ trách | Nhánh Git (`feature/...`) | Mapper mới tạo | Phạm vi file sở hữu độc lập |
|---|---|---|---|---|
| **Thành viên A** | **`UC23`** — Executive Dashboard toàn chuỗi (`ADM01`) | `feature/UC-23-admin-dashboard` | `ChainDashboardMapper` | `AdminDashboardController`, `ChainDashboardService*`, `templates/admin/dashboard.html` |
| **Thành viên B** | **`UC29`** — Báo cáo tài chính toàn chuỗi & Xuất Excel (`ADM05`) | `feature/UC-29-chain-financial-report` | `ChainFinancialReportMapper` | `AdminReportController`, `ChainFinancialReportService*`, `templates/admin/report/*` |
| **Thành viên C** | **`UC21`** — Quản lý nhân viên chi nhánh (`MGR05`) | `feature/UC-21-manager-branch-staff` | `BranchStaffMapper` | `ManagerStaffController`, `BranchStaffService*`, `templates/manager/staff/*` |
| **Thành viên D** | **`UC27`** — Quản lý danh mục dùng chung (`ADM04`) | `feature/UC-27-admin-shared-catalog` | `SharedCatalogMapper` | `AdminCatalogController`, `SharedCatalogAdminService*`, `templates/admin/amenity/*` |

---

### 👤 THÀNH VIÊN A — `UC23`: Executive Dashboard Tổng Quan Toàn Chuỗi (`ADM01`)

#### 🎯 Mục tiêu:
Cung cấp bảng điều khiển vĩ mô cho `ROLE_ADMIN` tại `/admin/dashboard` theo `REQ-028` và `UC23`, thể hiện rõ bản chất **Quản lý Chuỗi** (Chain-wide KPIs).

#### 📝 Danh sách công việc chi tiết:
1. **DTOs (`dto/response/`):**
   - Tạo `ChainDashboardResponseDTO` (`@Builder`): tổng doanh thu toàn chuỗi (hôm nay / tháng hiện tại / năm hiện tại), tổng số chi nhánh đang hoạt động, tổng số phòng vật lý, tỷ lệ lấp đầy toàn chuỗi, số đơn đặt phòng mới, danh sách `BranchKpiRowDTO` (doanh thu, số đơn, tỷ lệ lấp đầy từng chi nhánh) và top 5 đơn đặt phòng gần nhất.
2. **Mapper (`mapper/ChainDashboardMapper.java`):**
   - `@Component public class ChainDashboardMapper`:
     - `toBranchKpiRow(HotelBranch branch, BigDecimal revenue, long bookingCount, double occupancyRate)` → `BranchKpiRowDTO`
     - `toRecentBookingItem(Booking booking)` → `RecentBookingItemDTO`
     - `toDashboardDto(...)` → `ChainDashboardResponseDTO`
3. **Service (`service/ChainDashboardService.java` & `service/impl/ChainDashboardServiceImpl.java`):**
   - Tổng hợp số liệu từ `HotelBranchRepository`, `RoomRepository`, `BookingRepository`, `InvoiceRepository` (`@Transactional(readOnly = true)`), rồi gọi `ChainDashboardMapper` đóng gói kết quả.
4. **Controller & View:**
   - `controller/web/admin/AdminDashboardController.java`: `@RequestMapping("/admin/dashboard")`, `@PreAuthorize("hasRole('ADMIN')")`.
   - `templates/admin/dashboard.html`: 4 thẻ KPI tổng quan + biểu đồ Chart.js so sánh nhanh doanh thu giữa các chi nhánh + bảng trạng thái từng chi nhánh + lối tắt vào `/admin/branches`, `/admin/accounts`, `/admin/reviews`, `/admin/vip-policy`, `/admin/reports`.
   - Cập nhật `LoginSuccessHandler.java` điều hướng `ROLE_ADMIN` sau khi đăng nhập về `/admin/dashboard` (kiểm tra lại các test auth hiện có nếu test cũ kỳ vọng route khác).
5. **Kiểm thử:**
   - Viết `ChainDashboardMapperTest` (unit test) và `AdminDashboardControllerTest` (verify `ROLE_ADMIN` truy cập 200 OK, `ROLE_MANAGER`/`ROLE_CUSTOMER` bị `403 Forbidden`, số liệu KPI khớp dữ liệu seed).

---

### 👤 THÀNH VIÊN B — `UC29`: Báo Cáo Tài Chính Toàn Chuỗi & Xuất Excel (`ADM05`)

#### 🎯 Mục tiêu:
Xây dựng báo cáo so sánh tài chính đa chiều giữa các chi nhánh theo ngày/tháng/quý/năm và tính năng **xuất file Excel (`.xlsx`)** theo `REQ-034` và `UC29`.

#### 📝 Danh sách công việc chi tiết:
1. **Dependency (`pom.xml`):**
   - Thêm `org.apache.poi:poi-ooxml` tương thích JDK 17 để tạo workbook báo cáo tài chính chuyên nghiệp.
2. **DTOs (`dto/response/`):**
   - Tạo `ChainFinancialReportDTO`, `BranchFinancialComparisonRowDTO` (tên chi nhánh, mã chi nhánh, doanh thu tiền phòng, doanh thu dịch vụ, giảm trừ VIP/credit, tổng thực thu, số đơn hoàn tất, công suất phòng %, tỷ trọng đóng góp % vào chuỗi).
3. **Mapper (`mapper/ChainFinancialReportMapper.java`):**
   - `@Component public class ChainFinancialReportMapper`:
     - `toComparisonRow(HotelBranch branch, BigDecimal roomRevenue, BigDecimal serviceRevenue, BigDecimal discountTotal, long completedBookings, double occupancyRate, BigDecimal chainTotal)` → `BranchFinancialComparisonRowDTO`
     - `toReportDto(LocalDate from, LocalDate to, String periodType, List<BranchFinancialComparisonRowDTO> rows)` → `ChainFinancialReportDTO`
4. **Service (`service/ChainFinancialReportService.java` & `service/impl/ChainFinancialReportServiceImpl.java`):**
   - Truy vấn tổng hợp theo khoảng thời gian (`from`, `to`, preset `MONTH` / `QUARTER` / `YEAR`), tính toán so sánh đa chi nhánh qua `ChainFinancialReportMapper`.
   - Cung cấp hàm `exportComparisonExcel(LocalDate from, LocalDate to)` trả về `byte[]` (`.xlsx` có header định dạng số tiền VNĐ, dòng tổng cộng cuối bảng).
5. **Controller & View:**
   - `controller/web/admin/AdminReportController.java`:
     - `GET /admin/reports` & `GET /admin/reports/comparison`: hiển thị bảng so sánh & biểu đồ cột xếp hạng doanh thu các chi nhánh (Chart.js).
     - `GET /admin/reports/export`: trả file `.xlsx` (`Content-Disposition: attachment; filename="utehotel-chain-report-....xlsx"`).
   - `templates/admin/report/comparison.html`: Bộ lọc ngày/tháng/quý/năm, biểu đồ so sánh, bảng xếp hạng chi nhánh và nút **Xuất Excel (.xlsx)**.
6. **Kiểm thử:**
   - Viết `ChainFinancialReportMapperTest`, `ChainFinancialReportServiceTest` (kiểm tra tổng tiền + định dạng file `.xlsx` đọc lại được bằng `XSSFWorkbook`) và `AdminReportControllerTest` (kiểm tra phân quyền `ROLE_ADMIN`).

---

### 👤 THÀNH VIÊN C — `UC21`: Quản Lý Nhân Viên Chi Nhánh (`MGR05`)

#### 🎯 Mục tiêu:
Cho phép Quản lý chi nhánh (`ROLE_MANAGER`) tạo, chỉnh sửa, khóa/mở khóa cho **Lễ tân (`ROLE_RECEPTIONIST`)** và **Buồng phòng (`ROLE_HOUSEKEEPER`)** thuộc **đúng chi nhánh mình phụ trách** (`REQ-026`, `UC21`).

#### 📝 Danh sách công việc chi tiết:
1. **DTOs (`dto/request/`, `dto/response/`):**
   - Tạo `BranchStaffFormRequest` (`@Valid`: `username`, `fullName`, `email`, `phone`, `role` chỉ cho phép `ROLE_RECEPTIONIST` hoặc `ROLE_HOUSEKEEPER`, `initialPassword`, `isActive`).
   - Tạo `BranchStaffRowDTO` (`@Builder`: `id`, `username`, `fullName`, `email`, `phone`, `role`, `roleDisplayName`, `branchName`, `isActive`, `createdAt`).
2. **Mapper (`mapper/BranchStaffMapper.java`):**
   - `@Component public class BranchStaffMapper`:
     - `toRowDto(Account account)` → `BranchStaffRowDTO`
     - `toFormRequest(BranchStaffRowDTO row)` → `BranchStaffFormRequest`
     - `toNewEntity(BranchStaffFormRequest form, HotelBranch branch, String encodedPassword)` → `Account`
     - `updateEntity(Account account, BranchStaffFormRequest form)` → cập nhật `fullName`, `email`, `phone`, `role`, `isActive` (giữ nguyên `branch` của chi nhánh).
3. **Service (`service/BranchStaffService.java` & `service/impl/BranchStaffServiceImpl.java`):**
   - Luôn đọc `branchId` từ `CustomUserDetails` của Manager đang đăng nhập (tuyệt đối không tin `branchId` từ form client gửi lên).
   - Chặn tuyệt đối các trường hợp:
     - Gán vai trò ngoài `{ROLE_RECEPTIONIST, ROLE_HOUSEKEEPER}` (vd: cố tạo `ROLE_ADMIN` hoặc `ROLE_MANAGER`) → từ chối `400/403`.
     - Sửa/khóa tài khoản thuộc chi nhánh khác → ném `AccessDeniedException` (`403 Forbidden`, đáp ứng `AC-026.3`).
     - Trùng `username` / `email` → ném `DuplicateResourceException`.
4. **Controller & View:**
   - `controller/web/manager/ManagerStaffController.java`: `@RequestMapping("/manager/staff")`, `@PreAuthorize("hasAnyRole('MANAGER', 'ADMIN')")` (Admin có thể chọn `branchId`, Manager cố định chi nhánh của mình).
     - `GET /manager/staff`, `GET /manager/staff/new`, `POST /manager/staff`, `GET /manager/staff/{id}/edit`, `POST /manager/staff/{id}`, `POST /manager/staff/{id}/toggle-active`.
   - `templates/manager/staff/list.html` & `templates/manager/staff/form.html`.
5. **Kiểm thử:**
   - Viết `BranchStaffMapperTest` và `ManagerStaffControllerTest` (verify tạo nhân viên gán đúng `branch_id`, khóa tài khoản thành công, chặn truy cập nhân sự chi nhánh khác trả `403`, chặn nâng quyền lên `ROLE_ADMIN`/`ROLE_MANAGER`).

---

### 👤 THÀNH VIÊN D — `UC27`: Quản Lý Danh Mục Dùng Chung Toàn Chuỗi (`ADM04`)

#### 🎯 Mục tiêu:
Cung cấp trang quản trị danh mục dùng chung cho `ROLE_ADMIN` gồm: **Tiện nghi chuẩn (`Amenity`)** và **Nhóm dịch vụ mẫu (`ServiceCategory`)** theo `REQ-032` và `UC27`.

#### 📝 Danh sách công việc chi tiết:
1. **DTOs (`dto/request/`, `dto/response/`):**
   - Tạo `AmenityFormRequest` (`amenityCode`, `amenityName`, `iconClass`, `description`, `isActive`) và `AmenityAdminRowDTO` (`id`, `amenityCode`, `amenityName`, `iconClass`, `description`, `isActive`, `roomTypeUsageCount`).
   - Tận dụng/chuẩn hóa `ServiceCategoryFormRequest` và tạo `ServiceCategoryAdminRowDTO` (`id`, `categoryName`, `description`, `serviceCount`).
2. **Mapper (`mapper/SharedCatalogMapper.java`):**
   - `@Component public class SharedCatalogMapper`:
     - `toAmenityRowDto(Amenity amenity, long usageCount)` → `AmenityAdminRowDTO`
     - `toAmenityForm(AmenityAdminRowDTO row)` → `AmenityFormRequest`
     - `toNewAmenity(AmenityFormRequest form)` → `Amenity`
     - `updateAmenity(Amenity entity, AmenityFormRequest form)`
     - `toCategoryRowDto(ServiceCategory category, long serviceCount)` → `ServiceCategoryAdminRowDTO`
     - `toNewCategory(ServiceCategoryFormRequest form)` → `ServiceCategory`
     - `updateCategory(ServiceCategory entity, ServiceCategoryFormRequest form)`
3. **Service (`service/SharedCatalogAdminService.java` & `service/impl/SharedCatalogAdminServiceImpl.java`):**
   - CRUD `Amenity` (chuẩn hóa `amenityCode` in hoa không khoảng trắng, kiểm tra trùng `amenityCode`, bật/tắt `isActive` thay vì xóa cứng khi đang được `room_types` tham chiếu).
   - CRUD `ServiceCategory` (kiểm tra trùng tên danh mục, chặn xóa khi đang có `hotel_services` tham chiếu).
4. **Controller & View:**
   - `controller/web/admin/AdminCatalogController.java`: `@RequestMapping("/admin/catalogs")` (hỗ trợ tab `/admin/catalogs` gồm Tiện nghi & Nhóm dịch vụ, kèm alias `/admin/amenities`).
   - `templates/admin/amenity/list.html` & `form.html`: Hiển thị preview icon Bootstrap Icons trực tiếp (vd: `bi-wifi`, `bi-water`, `bi-tv`) khi nhập `iconClass`.
5. **Kiểm thử:**
   - Viết `SharedCatalogMapperTest` và `AdminCatalogControllerTest` (kiểm tra CRUD `Amenity` + `ServiceCategory`, chặn trùng `amenityCode`, kiểm tra tiện nghi mới xuất hiện ngay ở trang cấu hình hạng phòng của Manager `/manager/rooms`).

---

## 3. Tích Hợp Điều Hướng & Nghiệm Thu Cuối Sprint 4

Sau khi 4 PR của A, B, C, D được review và squash-merge vào `developing`:
- [ ] **Cập nhật `templates/fragments/navbar.html`:** Bổ sung đầy đủ đường dẫn mới trên menu cho Admin (`Dashboard`, `Chi nhánh`, `Tài khoản`, `Danh mục chung`, `Chính sách VIP`, `Đánh giá`, `Báo cáo chuỗi`) và Manager (`Nhân viên chi nhánh`).
- [ ] **Nghiệm thu Demo cuối Sprint 4:**
  1. Admin đăng nhập (`admin` / `123456`) → vào `/admin/dashboard` (`UC23`) thấy KPI toàn chuỗi → vào `/admin/catalogs` (`UC27`) thêm tiện nghi mới → vào `/admin/reports` (`UC29`) so sánh doanh thu chi nhánh và tải file `.xlsx`.
  2. Manager (`manager_hn` / `123456`) đăng nhập → vào `/manager/staff` (`UC21`) tạo tài khoản Lễ tân mới cho Hà Nội, thử truy cập nhân viên Đà Nẵng bị chặn `403`; vào `/manager/rooms` thấy tiện nghi mới do Admin vừa tạo.
- [ ] **Cổng CI bắt buộc:** Chạy `./mvnw -B clean verify` xanh 100% trước khi mở **Sprint 5**.
