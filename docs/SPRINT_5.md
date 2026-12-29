# 🧹 Kế Hoạch Sprint 5: Refactor Toàn Bộ Các UC Cũ Sang Tầng `mapper/` & Kiểm Chứng Toàn Diện
### Dự án: Website Quản Lý Chuỗi Khách Sạn UTEHotel
- **Điều kiện tiên quyết (Entry Criteria):**
  - Toàn bộ 4 tính năng của Sprint 4 (`UC21`, `UC23`, `UC27`, `UC29`) đã được **merge xong vào nhánh `developing`**.
  - Cổng CI `./mvnw -B clean verify` đang ở trạng thái xanh (pass 100%) trước khi mở nhánh refactor.
- **Thời gian thực hiện dự kiến:** 1 tuần (5–7 ngày).
- **Mục tiêu Sprint (Sprint Goal):**
  - Thực hiện **Behavior-Preserving Refactor** (chỉ tái cấu trúc nội bộ, **không làm thay đổi API contract, giao diện Thymeleaf hay hành vi nghiệp vụ**).
  - Tách toàn bộ logic chuyển đổi Entity ↔ DTO đang nằm rải rác ở các UC cũ (**41 vị trí trong 19 `service/impl/*` và 7 `controller`/`chatbot`**) vào `src/main/java/com/hotel/chain/mapper/`.
  - Loại bỏ **4 điểm nhân bản code mapping** đang tồn tại (đặc biệt là lỗi lệch logic `initials` tiếng Việt 3 từ trong `ReviewDTO` và query `roomImageRepository` trùng trong `BookedRoomItemDTO`).
  - Dọn dẹp 3 DTO không còn được sử dụng trong `dto/response/` và phủ unit test cho toàn bộ các lớp `*Mapper`.
- **Tiêu chuẩn hoàn thành (Definition of Done - DoD):**
  - Không còn class nào trong `com.hotel.chain.mapper` import hoặc gọi `*Repository`.
  - Toàn bộ các `controller` không còn tự dựng `@Entity` hoặc copy DTO → FormRequest thủ công.
  - Có unit test kiểm chứng cho các Mapper có logic xử lý đặc biệt (`ReviewMapperTest`, `BookingMapperTest`, `AccountMapperTest`, `BranchMapperTest`, `RoomTypeMapperTest`, `MembershipMapperTest`, `FrontOfficeMapperTest`, `PaymentMapperTest`).
  - Cổng CI `./mvnw -B clean verify` pass 100% sau khi merge toàn bộ.

---

## 1. Hiện Trạng Cần Refactor (Audit Trước Sprint 5)

| Hạng mục | Thực trạng trước Sprint 5 | Mục tiêu sau Sprint 5 |
|---|---|---|
| **Các vị trí mapping cũ** | 41 vị trí rải rác trong 19 `service/impl/*` + 7 `controller`/`chatbot` | Tách gọn vào **9 lớp Mapper** chuyên trách trong `com.hotel.chain.mapper` |
| **Code trùng lặp `ReviewDTO`** | Tồn tại 2 bản ở `ReviewServiceImpl` và `RoomSearchServiceImpl` (lệch logic `initials` tiếng Việt 3 từ) | Hợp nhất duy nhất tại `ReviewMapper` |
| **Code trùng lặp `BookedRoomItemDTO`** | Tồn tại 2 bản ở `OnlineBookingServiceImpl` và `PaymentServiceImpl` (gọi DB `roomImageRepository` bên trong) | Hợp nhất tại `BookingMapper`; Service pre-fetch `Map<Long, String>` truyền vào |
| **Code trùng lặp `OnlineBookingResponseDTO` & `AmenityDTO`** | Viết lặp 2 chỗ trong `OnlineBookingServiceImpl` và `RoomSearchServiceImpl` | Hợp nhất 1 nguồn duy nhất trong `BookingMapper` và `RoomTypeMapper` |
| **Entity build trong Controller** | `PublicCatalogApiController.subscribeNewsletter` build `NewsletterSubscriber` trực tiếp | Chuyển xuống Service + Mapper |
| **DTO thừa chưa từng tham chiếu** | `PriceListFormResponse`, `RoomFormResponse`, `RoomTypeFormResponse` | Xóa sạch khỏi `dto/response/` |

---

## 2. Phân Công Chi Tiết 4 Thành Viên

| Thành viên | Nhánh Git (`refactor/...`) | Các lớp Mapper tạo mới | Nguồn file được refactor |
|---|---|---|---|
| **Thành viên A** | `refactor/mapper-account-branch-review` | `ReviewMapper`, `AccountMapper`, `BranchMapper` | `ReviewServiceImpl`, `ReviewModerationServiceImpl`, `AccountAdminServiceImpl`, `AccountProfileServiceImpl`, `BranchAdminServiceImpl`, `AdminAccountController`, `AdminBranchController`, `AccountProfileController`, `CustomerProfileController`, phần `Review` & `Branch` trong `RoomSearchServiceImpl` |
| **Thành viên B** | `refactor/mapper-booking-payment` | `BookingMapper`, `PaymentMapper` | `OnlineBookingServiceImpl` (phần mapping booking/item/hold), `PaymentServiceImpl`, `BookingLookupController`, `PublicCatalogApiController` (`NewsletterSubscriber`) |
| **Thành viên C** | `refactor/mapper-front-office` | `FrontOfficeMapper` | `FrontOfficeServiceImpl`, `RoomGridServiceImpl`, `FrontOfficeWorkflowServiceImpl`, `RoomRealtimeServiceImpl` |
| **Thành viên D** | `refactor/mapper-catalog-membership` | `RoomTypeMapper`, `HotelServiceMapper`, `MembershipMapper` | `RoomSearchServiceImpl` (phần `RoomType`/`Amenity`/`RoomImage`/`PriceAdjustment`), `RoomTypeServiceImpl`, `PriceListServiceImpl`, `WishlistServiceImpl`, `HotelChatbotService`, `HotelServiceCatalogServiceImpl`, `OnlineBookingServiceImpl` (phần `OnlineServiceOptionDTO`), `MembershipServiceImpl` + xóa 3 DTO thừa |

---

### 👤 THÀNH VIÊN A — `ReviewMapper`, `AccountMapper` & `BranchMapper`

1. **`ReviewMapper`:**
   - Hợp nhất `ReviewServiceImpl.mapReviewToDto` (L204), `RoomSearchServiceImpl.mapReviewToDTO` (L629) và `ReviewModerationServiceImpl.toRow` (L103).
   - Chuẩn hóa dùng chung 1 hàm tính `extractInitials(String fullName)`, 1 hàm tách CSV `imageUrls` và 1 hàm `resolveStatusLabel(String status)`.
2. **`AccountMapper`:**
   - Tách `toRowDto(Account)` từ `AccountAdminServiceImpl`, `toProfileDto(Account, Customer)` từ `AccountProfileServiceImpl` (giữ nguyên gọi `I18nTextService.isCurrentLocaleEn()` / `localizeBranchName(...)` cho tên chi nhánh).
   - Tách `toProfileUpdateRequest(UserProfileDTO)` và `toProfileUpdateRequest(LoyaltySummaryDTO)` khỏi `AccountProfileController` và `CustomerProfileController`.
   - Tách `toFormRequest(AccountAdminRowDTO)` khỏi `AdminAccountController` và `toNewEntity` / `updateEntity` cho `AccountFormRequest`.
3. **`BranchMapper`:**
   - Tách `toRowDto(HotelBranch)`, `toNewEntity(BranchFormRequest)`, `updateEntity(HotelBranch, BranchFormRequest)` khỏi `BranchAdminServiceImpl`.
   - Tách `toFormRequest(BranchAdminRowDTO)` khỏi `AdminBranchController`.
   - Tách `toSummaryDto(...)` và `toDetailDto(...)` (cùng các helper tọa độ/ảnh mặc định) khỏi `RoomSearchServiceImpl`.
4. **Unit Test:** Viết `ReviewMapperTest` (test tên tiếng Việt 3 từ, CSV ảnh rỗng/nhiều phần tử), `AccountMapperTest`, `BranchMapperTest`.

---

### 👤 THÀNH VIÊN B — `BookingMapper` & `PaymentMapper`

1. **`BookingMapper`:**
   - Hợp nhất `mapDetailsToItems` (`OnlineBookingServiceImpl`) và `mapBookingsToItems` (`PaymentServiceImpl`) thành 1 hàm duy nhất nhận `Map<Long, String> primaryImageByRoomType` do Service truy vấn trước (**xóa bỏ gọi `roomImageRepository` bên trong hàm mapping**).
   - Hợp nhất 2 chỗ build `OnlineBookingResponseDTO` trong `OnlineBookingServiceImpl`.
   - Tách các hàm mapping `BookingServiceItemDTO` (gom cộng dồn dịch vụ trùng), `CustomerPrefillDTO`, `BookingHoldResponseDTO`, `SessionBookingsSummaryDTO`.
2. **`PaymentMapper`:**
   - Tách `buildPayosResponseFromLockedBookings`, `buildAlreadyPaidResponse`, `buildExpiredOrUnavailableResponse`, `buildStatusResponse` và `CancelBookingResponseDTO` (giữ `I18nTextService.isCurrentLocaleEn()`) khỏi `PaymentServiceImpl`.
   - Tách `buildInvoiceView` và `toPaymentRow` (dùng `I18nTextService` đã inject) khỏi `BookingLookupController`.
3. **Dọn Controller:**
   - Chuyển logic build + save `NewsletterSubscriber` từ `PublicCatalogApiController.subscribeNewsletter` sang Service + `BookingMapper` (hoặc `NewsletterService`).
4. **Unit Test:** Viết `BookingMapperTest` (test gom cộng dồn dịch vụ trùng, tính `lineTotal`/`lineDeposit`, tra cứu ảnh từ map) và `PaymentMapperTest`.

---

### 👤 THÀNH VIÊN C — `FrontOfficeMapper`

1. **`FrontOfficeMapper`:**
   - Tách toàn bộ việc dựng Java `record` views và entity walk-in từ:
     - `FrontOfficeServiceImpl`: `toReceptionBookingDTO(Booking)`, `toAvailableRoomDTO(Room)`, `toDashboardDTO(...)`, `toWalkInCustomer(...)`, `toWalkInBooking(...)`.
     - `RoomGridServiceImpl`: `toRoomCard(Room, BookingDetail)`, `toCleaningRoom(Room)`.
     - `FrontOfficeWorkflowServiceImpl`: `toUsageLine(ServiceUsage)`, `toCheckInView(...)`, `toServiceRecordView(...)`, `toSettlementView(...)`, `toPrintView(...)`.
     - `RoomRealtimeServiceImpl`: `toRoomStatusMessage(Room, String, String)`.
2. **Unit Test:** Viết `FrontOfficeMapperTest` (kiểm tra mapping các trạng thái phòng, làm sạch `RoomCard`, tính dòng `ChargeLine` & `UsageLine`).

---

### 👤 THÀNH VIÊN D — `RoomTypeMapper`, `HotelServiceMapper` & `MembershipMapper`

1. **`RoomTypeMapper`:**
   - Hợp nhất 2 chỗ map `AmenityDTO` trong `RoomSearchServiceImpl`.
   - Tách `toRoomImageDtos(RoomType, List<RoomImage>)` (bao gồm fallback gallery), `toPriceAdjustmentDto(PriceList)`, `toSearchResultDto(...)`, `toDetailDto(...)` khỏi `RoomSearchServiceImpl`.
   - Tách `toWishlistItemDto(...)` khỏi `WishlistServiceImpl` và `toChatbotSuggestionDto(RoomTypeSearchResultDTO)` khỏi `HotelChatbotService`.
   - Tách `toNewRoomType` / `updateRoomType` (`RoomTypeServiceImpl`), `toNewRoom` (`RoomTypeServiceImpl`), `toNewPriceList` / `updatePriceList` (`PriceListServiceImpl`).
2. **`HotelServiceMapper`:**
   - Tách `HotelServiceResponse`, `HotelService`, `ServiceCategory` khỏi `HotelServiceCatalogServiceImpl` và `OnlineBookingServiceImpl.getAvailableOnlineServices` (`OnlineServiceOptionDTO`).
3. **`MembershipMapper`:**
   - Tách `toDto(MembershipTierPolicy, boolean, MembershipTierPolicy)`, `buildDefaultFallbackPolicy(VipRank)`, `applyFormToEntity(...)`, `toLoyaltySummaryDto(...)` khỏi `MembershipServiceImpl`. *(Lưu ý giữ nguyên cấu trúc DTO hiện tại của `LoyaltySummaryDTO` để không làm vỡ template `customer/profile.html` / `loyalty`.)*
4. **Dọn dẹp DTO thừa:**
   - Xóa 3 file không có bất kỳ tham chiếu nào trong `src/main/java/com/hotel/chain/dto/response/`:
     - `PriceListFormResponse.java`
     - `RoomFormResponse.java`
     - `RoomTypeFormResponse.java`
5. **Unit Test:** Viết `RoomTypeMapperTest`, `HotelServiceMapperTest`, `MembershipMapperTest`.

---

## 3. Thứ Tự Merge & Kiểm Soát File Dùng Chung (Tránh Conflict)

Trong Sprint 5 có **2 file** được 2 thành viên cùng chạm vào (ở 2 phần method khác nhau). Để tránh merge conflict, bắt buộc tuân thủ thứ tự merge sau:

1. **`RoomSearchServiceImpl.java`** *(Bạn A sửa phần `Branch` + `Review`; Bạn D sửa phần `RoomType` + `Amenity` + `RoomImage`)*:
   - **Thứ tự:** **Bạn A merge PR trước** → **Bạn D rebase `developing`** rồi mới mở/merge PR.
2. **`OnlineBookingServiceImpl.java`** *(Bạn B sửa phần `Booking` + `BookedRoomItemDTO`; Bạn D sửa phần `OnlineServiceOptionDTO`)*:
   - **Thứ tự:** **Bạn B merge PR trước** → **Bạn D rebase `developing`** rồi mới mở/merge PR.
3. **`Bạn C` (`FrontOfficeMapper`)** độc lập hoàn toàn, có thể merge bất kỳ lúc nào.

---

## 4. Checklist Nghiệm Thu Cuối Sprint 5 (Release Gate)

- [ ] **Kiểm tra kiến trúc `mapper/`:** Quét toàn bộ `src/main/java/com/hotel/chain/mapper/` xác nhận **0 import `*Repository`** và **0 import `PasswordEncoder`**.
- [ ] **Kiểm tra không còn DTO rác:** 3 file `PriceListFormResponse`, `RoomFormResponse`, `RoomTypeFormResponse` đã được xóa sạch.
- [ ] **Kiểm tra Test & CI:**
  - Chạy đầy đủ tại máy cá nhân:
    ```bash
    ./mvnw -B clean verify
    ```
  - Tất cả 20 bộ test cũ + toàn bộ `*MapperTest` mới đều **PASS 100%**, không bỏ qua/relax bất kỳ assertion nào.
  - CI `Test and Verify (JDK 17)` và `Docker Build Check` xanh trên PR cuối cùng vào `developing`.
- [ ] **Cập nhật trạng thái Issue `#65` trên GitHub** sau khi hoàn tất cả Sprint 4 và Sprint 5.
