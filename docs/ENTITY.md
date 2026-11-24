# Entities / Class Model - Website Quản Lý Chuỗi Khách Sạn UTEHotel

Các thực thể (entity/class) nghiệp vụ được xác định bằng kỹ thuật **"gạch chân danh từ"** từ `USE_CASES.md` và `UC_SPECIFICATIONS.md`, sau đó loại bỏ các danh từ không phải thực thể (giao diện, nút bấm, "hệ thống", trang web, mã QR, token...) và nhóm các danh từ đồng nghĩa.

---

## 📌 Quy Trình Xác Định Thực Thể (Noun Filtering Technique)

### 1. Kỹ thuật gạch chân danh từ từ tài liệu nghiệp vụ:
- Các danh từ xuất hiện trong mô tả Use Case: *khách vãng lai, người dùng, tài khoản, khách hàng, chi nhánh khách sạn, phòng, hạng phòng, loại phòng, số phòng, tiện nghi, hình ảnh phòng, bảng giá, gói giá mùa vụ, dịch vụ khách sạn, nhóm dịch vụ, phiếu đặt phòng, đơn đặt, chi tiết đặt phòng, dịch vụ sử dụng, hóa đơn, thanh toán, tiền cọc, giao dịch, đánh giá, nhận xét, số sao, phòng yêu thích (wishlist), nhân viên, quản trị viên, quản lý chi nhánh, lễ tân, buồng phòng, hệ thống, giao diện, nút bấm, form, email, mã QR, cookie, token.*

### 2. Loại bỏ các danh từ không phải là thực thể/class nghiệp vụ:
- **Thành phần giao diện / Tương tác:** *giao diện, nút bấm, form đăng ký, thanh tìm kiếm, menu, thông báo toast, trang web, bản đồ vị trí.*
- **Chi tiết kỹ thuật / Hạ tầng cài đặt:** *hệ thống, cookie, token JWT, mã QR, phiên làm việc (session), WebSocket STOMP, server.*
- **Dữ liệu tạm / Trung gian không có vòng đời độc lập:** *kết quả tìm kiếm, email xác nhận (chuyển qua dịch vụ thông báo).*

### 3. Nhóm các danh từ đồng nghĩa vào một thực thể duy nhất:
- `Tài khoản` + `Người dùng` + `Nhân viên` + `Quản lý` + `Admin` → **`Account`** (thực thể định danh đăng nhập và phân quyền).
- `Khách` + `Khách hàng` + `Thành viên` + `Khách lưu trú` → **`Customer`** (hồ sơ thông tin cá nhân và định danh khách hàng).
- `Chi nhánh` + `Khách sạn chi nhánh` → **`HotelBranch`**.
- `Loại phòng` + `Hạng phòng` → **`RoomType`**.
- `Phòng` + `Số phòng` + `Phòng vật lý` → **`Room`**.
- `Tiện nghi` + `Tiện ích phòng` → **`Amenity`**.
- `Ảnh phòng` + `Bộ sưu tập ảnh` → **`RoomImage`**.
- `Bảng giá` + `Gói giá thời điểm` + `Giá mùa vụ` → **`PriceList`**.
- `Nhóm dịch vụ` + `Danh mục dịch vụ` → **`ServiceCategory`**.
- `Dịch vụ` + `Dịch vụ khách sạn` (minibar, giặt ủi, ăn uống) → **`HotelService`**.
- `Phiếu đặt phòng` + `Đơn đặt phòng` + `Booking` → **`Booking`**.
- `Chi tiết đặt phòng` → **`BookingDetail`**.
- `Sử dụng dịch vụ` + `Chi tiêu phát sinh` → **`ServiceUsage`**.
- `Hóa đơn` + `Biên lai` → **`Invoice`**.
- `Thanh toán` + `Giao dịch cọc` → **`Payment`**.
- `Đánh giá` + `Nhận xét` + `Phản hồi sau lưu trú` → **`Review`**.
- `Phòng yêu thích` + `Danh sách lưu (Wishlist)` → **`Wishlist`**.

---

## 1. Bảng Danh Từ → Class

| Danh từ nghiệp vụ | Class | Thuộc tính dự kiến | Nguồn truy vết |
|---|---|---|---|
| Chi nhánh khách sạn | **HotelBranch** | branchId (PK), branchCode, branchName, address, city, phone, email, imageUrl, starRating, description, isActive, createdAt, updatedAt | REQ-006, REQ-024, REQ-029 · UC06, UC24 |
| Tài khoản & Nhân sự | **Account** | accountId (PK), username, passwordHash, fullName, email, phone, role (Role enum), branchId (FK→HotelBranch, null), avatarUrl, isActive, confirmationToken, confirmationTokenExpiresAt, createdAt, updatedAt | REQ-001,002,026,030 · UC01, UC02, UC21, UC25 |
| Khách hàng & Thành viên | **Customer** | customerId (PK), accountId (FK→Account, null), fullName, identityCard (CCCD/Passport), phone, email, address, vipRank (VIPRank enum), notes, createdAt, updatedAt | REQ-010,012,014,017 · UC09, UC11, UC26 |
| Loại phòng / Hạng phòng | **RoomType** | roomTypeId (PK), branchId (FK→HotelBranch), typeCode, typeName, maxCapacity, numBeds, basePrice, areaM2, description, isActive, createdAt, updatedAt | REQ-005,007,021 · UC05, UC07, UC18 |
| Phòng vật lý | **Room** | roomId (PK), branchId (FK→HotelBranch), roomTypeId (FK→RoomType), roomNumber, floorNum, status (RoomStatus enum), cleaningStatus (CleaningStatus enum), description, createdAt, updatedAt | REQ-020,021 · UC17, UC18 |
| Tiện nghi phòng | **Amenity** | amenityId (PK), amenityCode, amenityName, iconClass, description, isActive | REQ-007,022,032 · UC07, UC18, UC27 |
| Tiện nghi loại phòng | **RoomTypeAmenity** | roomTypeId (FK→RoomType), amenityId (FK→Amenity) | REQ-022 · UC18 |
| Hình ảnh phòng | **RoomImage** | imageId (PK), roomTypeId (FK→RoomType), imageUrl, cloudinaryPublicId, isPrimary, caption, displayOrder | REQ-007,023 · UC07, UC18, UC30 |
| Bảng giá theo thời điểm | **PriceList** | priceListId (PK), branchId (FK→HotelBranch), roomTypeId (FK→RoomType), priceName, startDate, endDate, price, isActive, createdAt | REQ-020,024 · UC19 |
| Danh mục dịch vụ | **ServiceCategory** | categoryId (PK), categoryName, description | REQ-025,032 · UC20, UC27 |
| Dịch vụ khách sạn | **HotelService** | serviceId (PK), branchId (FK→HotelBranch), categoryId (FK→ServiceCategory), serviceCode, serviceName, unit, unitPrice, isActive | REQ-025 · UC20 |
| Phiếu đặt phòng | **Booking** | bookingId (PK), bookingCode, branchId (FK→HotelBranch), customerId (FK→Customer), createdByStaffId (FK→Account, null), bookingChannel, checkInDate, checkOutDate, totalAmount, depositAmount, status (BookingStatus enum), notes, createdAt, updatedAt | REQ-010,011,014,015 · UC09, UC10, UC13, UC14 |
| Chi tiết đặt phòng | **BookingDetail** | detailId (PK), bookingId (FK→Booking), roomId (FK→Room), actualCheckIn, actualCheckOut, pricePerNight, numGuests, status | REQ-010 · UC09 |
| Ghi nhận sử dụng dịch vụ | **ServiceUsage** | usageId (PK), bookingDetailId (FK→BookingDetail), serviceId (FK→HotelService), recordedByStaffId (FK→Account, null), quantity, unitPrice, totalPrice, usedAt | REQ-025 |
| Hóa đơn | **Invoice** | invoiceId (PK), invoiceNumber, bookingId (FK→Booking), roomCharge, serviceCharge, discountAmount, depositDeducted, totalAmount, remainingAmount, status (InvoiceStatus enum), issuedAt, closedAt, createdByStaffId (FK→Account, null) | REQ-014 · UC13 |
| Giao dịch thanh toán | **Payment** | paymentId (PK), invoiceId (FK→Invoice), amount, paymentMethod, transactionType, transactionCode, paymentStatus, paymentTime, receivedByStaffId (FK→Account, null) | REQ-011 · UC10 |
| Đánh giá sau lưu trú | **Review** | reviewId (PK), bookingId (FK→Booking), customerId (FK→Customer), roomTypeId (FK→RoomType), ratingStars, commentText, imageUrls, status, createdAt | REQ-008,016,033 · UC08, UC15, UC28 |
| Phòng yêu thích | **Wishlist** | wishlistId (PK), customerId (FK→Customer), roomTypeId (FK→RoomType), createdAt | REQ-018 · UC16 |

---

## 2. Bảng Quan Hệ (Relationships)

| Thực thể xuất phát | - | Thực thể đích | Bội số (Cardinality) | Mô tả quan hệ nghiệp vụ |
|---|---|---|---|---|
| **HotelBranch** | → | **Account** | 1 – 0..* | Một chi nhánh có nhiều nhân viên trực thuộc (Lễ tân, Buồng phòng, Quản lý) |
| **HotelBranch** | → | **RoomType** | 1 – 1..* | Một chi nhánh sở hữu nhiều hạng phòng kinh doanh |
| **HotelBranch** | → | **Room** | 1 – 1..* | Một chi nhánh quản lý nhiều phòng vật lý cụ thể |
| **HotelBranch** | → | **PriceList** | 1 – 0..* | Một chi nhánh thiết lập nhiều bảng giá theo mùa vụ |
| **HotelBranch** | → | **HotelService** | 1 – 0..* | Một chi nhánh cung cấp nhiều dịch vụ khách sạn |
| **HotelBranch** | → | **Booking** | 1 – 0..* | Một chi nhánh tiếp nhận nhiều đơn đặt phòng |
| **Account** | → | **Customer** | 1 – 0..1 | Một tài khoản liên kết với tối đa một hồ sơ khách hàng |
| **RoomType** | → | **Room** | 1 – 1..* | Một loại phòng bao gồm một hoặc nhiều phòng vật lý |
| **RoomType** | → | **RoomImage** | 1 – 0..* | Một loại phòng có nhiều hình ảnh đại diện và chi tiết |
| **RoomType** | ↔ | **Amenity** | N – M | Một loại phòng có nhiều tiện nghi; một tiện nghi áp dụng cho nhiều loại phòng (qua `RoomTypeAmenity`) |
| **RoomType** | → | **PriceList** | 1 – 0..* | Một loại phòng áp dụng các mức giá linh hoạt theo thời điểm |
| **ServiceCategory** | → | **HotelService** | 1 – 0..* | Một danh mục chứa nhiều dịch vụ con |
| **Customer** | → | **Booking** | 1 – 0..* | Một khách hàng có thể thực hiện nhiều lượt đặt phòng |
| **Customer** | ↔ | **RoomType** | N – M | Khách hàng lưu nhiều loại phòng vào danh sách yêu thích (qua `Wishlist`) |
| **Booking** | → | **BookingDetail** | 1 – 1..* | Một đơn đặt phòng gồm một hoặc nhiều phòng đặt cụ thể |
| **Room** | → | **BookingDetail** | 1 – 0..* | Một phòng vật lý được phân bổ cho các lượt đặt phòng theo thời gian |
| **BookingDetail** | → | **ServiceUsage** | 1 – 0..* | Một phòng lưu trú có thể phát sinh nhiều lần sử dụng dịch vụ |
| **HotelService** | → | **ServiceUsage** | 1 – 0..* | Một dịch vụ được ghi nhận trong nhiều lần sử dụng |
| **Booking** | → | **Invoice** | 1 – 1 | Mỗi đơn đặt phòng gắn liền với đúng một hóa đơn tài chính tổng hợp |
| **Invoice** | → | **Payment** | 1 – 0..* | Một hóa đơn có thể có nhiều lần thanh toán (đặt cọc, quyết toán khi check-out) |
| **Booking** | → | **Review** | 1 – 0..1 | Một đơn đặt phòng đã hoàn tất có tối đa một bài đánh giá sau lưu trú |
| **Customer** | → | **Review** | 1 – 0..* | Một khách hàng có thể viết nhiều bài đánh giá sau các chuyến đi |

---

## 3. Class Diagram (Mermaid)

```mermaid
classDiagram
    direction LR

    class HotelBranch {
        +Long id
        +String branchCode
        +String branchName
        +String address
        +String city
        +String phone
        +String email
        +String imageUrl
        +Integer starRating
        +String description
        +Boolean isActive
        +LocalDateTime createdAt
        +LocalDateTime updatedAt
        +activate() void
        +deactivate() void
    }

    class Account {
        +Long id
        +String username
        +String passwordHash
        +String fullName
        +String email
        +String phone
        +Role role
        +Long branchId
        +String avatarUrl
        +Boolean isActive
        +String confirmationToken
        +LocalDateTime confirmationTokenExpiresAt
        +LocalDateTime createdAt
        +LocalDateTime updatedAt
        +authenticate(password) Boolean
        +changePassword(newPassword) void
    }

    class Customer {
        +Long id
        +Long accountId
        +String fullName
        +String identityCard
        +String phone
        +String email
        +String address
        +String vipRank
        +String notes
        +LocalDateTime createdAt
        +LocalDateTime updatedAt
        +upgradeRank() void
        +getDiscountPercent() Double
    }

    class RoomType {
        +Long id
        +Long branchId
        +String typeCode
        +String typeName
        +Integer maxCapacity
        +Integer numBeds
        +BigDecimal basePrice
        +Integer areaM2
        +String description
        +Boolean isActive
        +LocalDateTime createdAt
        +LocalDateTime updatedAt
        +calculatePrice(checkIn, checkOut) BigDecimal
    }

    class Room {
        +Long id
        +Long branchId
        +Long roomTypeId
        +String roomNumber
        +Integer floorNum
        +String status
        +String cleaningStatus
        +String description
        +LocalDateTime createdAt
        +LocalDateTime updatedAt
        +markOccupied() void
        +markAvailable() void
        +updateCleaning(status) void
    }

    class Amenity {
        +Long id
        +String amenityCode
        +String amenityName
        +String iconClass
        +String description
        +Boolean isActive
    }

    class RoomImage {
        +Long id
        +Long roomTypeId
        +String imageUrl
        +String cloudinaryPublicId
        +Boolean isPrimary
        +String caption
        +Integer displayOrder
    }

    class PriceList {
        +Long id
        +Long branchId
        +Long roomTypeId
        +String priceName
        +LocalDate startDate
        +LocalDate endDate
        +BigDecimal price
        +Boolean isActive
        +isEffective(date) Boolean
    }

    class ServiceCategory {
        +Long id
        +String categoryName
        +String description
    }

    class HotelService {
        +Long id
        +Long branchId
        +Long categoryId
        +String serviceCode
        +String serviceName
        +String unit
        +BigDecimal unitPrice
        +Boolean isActive
    }

    class Booking {
        +Long id
        +String bookingCode
        +Long branchId
        +Long customerId
        +Long createdByStaffId
        +String bookingChannel
        +LocalDate checkInDate
        +LocalDate checkOutDate
        +BigDecimal totalAmount
        +BigDecimal depositAmount
        +String status
        +String notes
        +LocalDateTime createdAt
        +LocalDateTime updatedAt
        +confirm() void
        +checkIn() void
        +checkOut() void
        +cancel() void
    }

    class BookingDetail {
        +Long id
        +Long bookingId
        +Long roomId
        +LocalDateTime actualCheckIn
        +LocalDateTime actualCheckOut
        +BigDecimal pricePerNight
        +Integer numGuests
        +String status
    }

    class ServiceUsage {
        +Long id
        +Long bookingDetailId
        +Long serviceId
        +Long recordedByStaffId
        +Integer quantity
        +BigDecimal unitPrice
        +BigDecimal totalPrice
        +LocalDateTime usedAt
    }

    class Invoice {
        +Long id
        +String invoiceNumber
        +Long bookingId
        +BigDecimal roomCharge
        +BigDecimal serviceCharge
        +BigDecimal discountAmount
        +BigDecimal depositDeducted
        +BigDecimal totalAmount
        +BigDecimal remainingAmount
        +String status
        +LocalDateTime issuedAt
        +LocalDateTime closedAt
        +calculateRemaining() BigDecimal
        +markAsPaid() void
    }

    class Payment {
        +Long id
        +Long invoiceId
        +BigDecimal amount
        +String paymentMethod
        +String transactionType
        +String transactionCode
        +String paymentStatus
        +LocalDateTime paymentTime
    }

    class Review {
        +Long id
        +Long bookingId
        +Long customerId
        +Long roomTypeId
        +Integer ratingStars
        +String commentText
        +String imageUrls
        +String status
        +LocalDateTime createdAt
        +approve() void
        +hide() void
    }

    class Wishlist {
        +Long id
        +Long customerId
        +Long roomTypeId
        +LocalDateTime createdAt
    }

    %% Relationships
    HotelBranch "1" --> "0..*" Account : quản lý nhân sự
    HotelBranch "1" --> "1..*" RoomType : sở hữu
    HotelBranch "1" --> "1..*" Room : quản lý phòng
    HotelBranch "1" --> "0..*" PriceList : áp dụng giá
    HotelBranch "1" --> "0..*" HotelService : cung cấp
    HotelBranch "1" --> "0..*" Booking : tiếp nhận

    Account "1" --> "0..1" Customer : liên kết hồ sơ

    RoomType "1" --> "1..*" Room : phân loại
    RoomType "1" --> "0..*" RoomImage : có ảnh
    RoomType "1" --> "0..*" PriceList : định giá
    RoomType "0..*" --> "0..*" Amenity : gán tiện nghi

    ServiceCategory "1" --> "0..*" HotelService : phân nhóm

    Customer "1" --> "0..*" Booking : đặt phòng
    Customer "1" --> "0..*" Wishlist : lưu phòng
    Customer "1" --> "0..*" Review : viết nhận xét

    Booking "1" --> "1..*" BookingDetail : bao gồm
    Room "1" --> "0..*" BookingDetail : phục vụ
    Booking "1" --> "1" Invoice : xuất hóa đơn
    Booking "1" --> "0..1" Review : được đánh giá

    BookingDetail "1" --> "0..*" ServiceUsage : sử dụng dịch vụ
    HotelService "1" --> "0..*" ServiceUsage : được dùng

    Invoice "1" --> "0..*" Payment : thanh toán
    Wishlist "0..*" --> "1" RoomType : tham chiếu
    Review "0..*" --> "1" RoomType : đánh giá về
```
