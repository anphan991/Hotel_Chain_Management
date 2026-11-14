# Use Case — Web Blog (FastAPI Backend)

Chuyển đổi các yêu cầu trong `requirements.md` thành Use Case theo quy trình chuẩn.

---

## Bước 1: Xác định Actor

### 1.1 Primary Actors (vai trò khởi động use case)

Liệt kê từ cột "As a [vai trò]" trong User Story và bổ sung từ Persona:

| # | Actor | Mô tả | Nguồn |
|---|---|---|---|
| A1 | Người đọc (Reader) | Đọc, tìm kiếm, bình luận, bookmark bài viết | Persona A, B |
| A2 | Tác giả (Author) | Viết, quản lý, xuất bản bài viết | Persona C |
| A3 | Quản trị viên (Admin) | Quản lý người dùng, kiểm duyệt, giám sát hệ thống | Persona D |
| A4 | Người đăng ký (Subscriber) | Đăng ký/hủy nhận newsletter | Persona E |

### 1.2 Secondary Actors (hệ thống bên ngoài tương tác)

| # | Actor | Mô tả | Tương tác với UC |
|---|---|---|---|
| S1 | Hệ thống Email | Gửi email xác nhận, newsletter, thông báo | UC21 «include» từ UC06, UC13 |
| S2 | Công cụ tìm kiếm (Search Engine) | Thu thập sitemap/RSS để index | UC18, UC19 |
| S3 | Dịch vụ lưu trữ file ngoài (S3/MinIO/Cloudinary) — *tùy chọn* | Lưu ảnh bìa, chỉ khi dùng dịch vụ bên thứ ba | UC20 «include» từ UC03, UC04 |

### 1.3 Phân loại

- **Primary:** Người đọc, Tác giả, Quản trị viên, Người đăng ký.
- **Secondary:** Hệ thống Email, Công cụ tìm kiếm, (tùy chọn) Dịch vụ lưu trữ file ngoài.

### 1.4 Quyết định: "Kho lưu trữ bài viết" có phải là Actor không?

**Không.** "Kho lưu trữ bài viết" (database/CSDL nội bộ lưu nội dung bài viết) **không nên** được xem là một Secondary Actor độc lập. Lý do:

- **Actor phải nằm NGOÀI ranh giới hệ thống.** CSDL là thành phần nội bộ (internal component), nằm trong ranh giới hệ thống → không phải actor.
- **Actor là thực thể ở mức nghiệp vụ (business-level).** CSDL là chi tiết cài đặt (implementation detail): nó không "khởi động" use case, cũng không nhận giá trị nghiệp vụ.
- **Tiêu chí để là Secondary Actor:** (1) là hệ thống bên ngoài độc lập, (2) có interface/ranh giới riêng, (3) tương tác mang ý nghĩa nghiệp vụ.

**Phân biệt hai trường hợp:**

| Thành phần | Có phải Actor? | Giải thích |
|---|---|---|
| CSDL nội bộ lưu bài viết/bình luận/người dùng | ❌ Không | Thành phần nội bộ — chi tiết cài đặt của hệ thống |
| Dịch vụ lưu trữ file bên thứ ba (S3/MinIO/Cloudinary) | ⚠️ Tùy chọn | Hệ thống ngoài độc lập → *có thể* là Secondary Actor; nhiều đội ngũ vẫn lược bỏ như chi tiết cài đặt |

➜ **Kết luận:** Giữ **Hệ thống Email** và **Công cụ tìm kiếm** là Secondary Actor (thực thể ngoài, interface riêng). Với lưu trữ: nếu là **CSDL nội bộ** → KHÔNG đưa vào sơ đồ; nếu là **dịch vụ lưu trữ file bên thứ ba** → có thể đưa vào như Secondary Actor (S3), nhưng cũng có thể lược bỏ.

---

## Bước 2: Trích xuất Use Case

Với mỗi yêu cầu Functional (REQ-001 → REQ-022), xác định mục tiêu nghiệp vụ độc lập và gộp các chi tiết.

| REQ | Mục tiêu | Phân loại | Use Case | Ghi chú |
|---|---|---|---|---|
| REQ-001 | Đăng ký tài khoản | Độc lập | UC01: Đăng ký tài khoản | — |
| REQ-002 | Đăng nhập | Độc lập | UC02: Đăng nhập | — |
| REQ-003 | Tạo bài viết | Độc lập | UC03: Tạo bài viết | — |
| REQ-004 | Chỉnh sửa bài viết | Độc lập | UC04: Chỉnh sửa bài viết | — |
| REQ-005 | Xóa bài viết | Độc lập | UC05: Xóa bài viết | — |
| REQ-006 | Lưu nháp & xuất bản | Độc lập | UC06: Quản lý trạng thái bài viết | Bao gồm lưu nháp, xuất bản, gỡ xuất bản |
| REQ-007 | Xem danh sách bài viết | Độc lập | UC07: Xem danh sách bài viết | REQ-010 (lọc theo tag) gộp vào đây như một bước/biến thể |
| REQ-008 | Xem chi tiết bài viết | Độc lập | UC08: Xem chi tiết bài viết | — |
| REQ-009 | Tìm kiếm bài viết | Độc lập | UC09: Tìm kiếm bài viết | — |
| REQ-010 | Lọc theo tag | Chi tiết | → gộp vào UC07 | Biến thể của UC07 |
| REQ-011 | Bình luận bài viết | Độc lập | UC10: Bình luận bài viết | — |
| REQ-012 | Trả lời bình luận | Chi tiết | → gộp vào UC10 | Bình luận với parent_id |
| REQ-013 | Xóa bình luận | Độc lập | UC11: Xóa bình luận | — |
| REQ-014 | Bookmark bài viết | Độc lập | UC12: Lưu bài viết bookmark | — |
| REQ-015 | Đăng ký newsletter | Độc lập | UC13: Đăng ký nhận newsletter | — |
| REQ-016 | Hủy đăng ký newsletter | Độc lập | UC14: Hủy đăng ký newsletter | — |
| REQ-017 | Tải lên ảnh bìa | Chi tiết | → gộp vào UC03 / UC04 | Bước trong luồng tạo/chỉnh sửa bài |
| REQ-018 | Quản lý người dùng | Độc lập | UC15: Quản lý người dùng | — |
| REQ-019 | Xóa bài/bình luận (admin) | Độc lập | UC16: Kiểm duyệt nội dung | — |
| REQ-020 | Xem thống kê bài viết | Độc lập | UC17: Xem thống kê bài viết | — |
| REQ-021 | Cung cấp RSS feed | Độc lập | UC18: Cung cấp RSS feed | Secondary actor: Công cụ tìm kiếm/Feed reader |
| REQ-022 | Cung cấp Sitemap | Độc lập | UC19: Cung cấp Sitemap | Secondary actor: Công cụ tìm kiếm |

### Danh sách Use Case tổng hợp

| ID | Tên Use Case | Primary Actor | Secondary Actor |
|---|---|---|---|
| UC01 | Đăng ký tài khoản | Người đọc, Người đăng ký | Hệ thống Email |
| UC02 | Đăng nhập | Người đọc, Tác giả, Quản trị viên | — |
| UC03 | Tạo bài viết | Tác giả | (tùy chọn) Dịch vụ lưu trữ file ngoài |
| UC04 | Chỉnh sửa bài viết | Tác giả | (tùy chọn) Dịch vụ lưu trữ file ngoài |
| UC05 | Xóa bài viết | Tác giả, Quản trị viên | — |
| UC06 | Quản lý trạng thái bài viết | Tác giả | Hệ thống Email (qua UC21) |
| UC07 | Xem danh sách bài viết | Người đọc | — |
| UC08 | Xem chi tiết bài viết | Người đọc | — |
| UC09 | Tìm kiếm bài viết | Người đọc | — |
| UC10 | Bình luận bài viết | Người đọc | — |
| UC11 | Xóa bình luận | Người đọc, Quản trị viên | — |
| UC12 | Lưu bài viết bookmark | Người đọc | — |
| UC13 | Đăng ký nhận newsletter | Người đăng ký | Hệ thống Email (qua UC21) |
| UC14 | Hủy đăng ký newsletter | Người đăng ký | — |
| UC15 | Quản lý người dùng | Quản trị viên | — |
| UC16 | Kiểm duyệt nội dung | Quản trị viên | — |
| UC17 | Xem thống kê bài viết | Tác giả | — |
| UC18 | Cung cấp RSS feed | Công cụ tìm kiếm | — |
| UC19 | Cung cấp Sitemap | Công cụ tìm kiếm | — |
| UC20 | Tải lên ảnh bìa *(sub-UC)* | Tác giả | Dịch vụ lưu trữ file ngoài |
| UC21 | Gửi email thông báo *(sub-UC)* | Hệ thống Email | — |
| UC22 | Trả lời bình luận *(sub-UC)* | Người đọc | — |

---

## Bước 3: Mapping Actor ↔ Use Case

### Mapping theo Actor

| Actor | Use Case khởi động |
|---|---|
| Người đọc | UC01, UC02, UC07, UC08, UC09, UC10, UC11, UC12 |
| Tác giả | UC02, UC03, UC04, UC05, UC06, UC17 |
| Quản trị viên | UC02, UC05, UC11, UC15, UC16 |
| Người đăng ký | UC01, UC13, UC14 |
| Công cụ tìm kiếm | UC18, UC19 |

### Mapping theo Use Case (Primary Actor)

| Use Case | Primary Actor(s) |
|---|---|
| UC01 Đăng ký tài khoản | Người đọc, Người đăng ký |
| UC02 Đăng nhập | Người đọc, Tác giả, Quản trị viên |
| UC03 Tạo bài viết | Tác giả |
| UC04 Chỉnh sửa bài viết | Tác giả |
| UC05 Xóa bài viết | Tác giả, Quản trị viên |
| UC06 Quản lý trạng thái bài viết | Tác giả |
| UC07 Xem danh sách bài viết | Người đọc |
| UC08 Xem chi tiết bài viết | Người đọc |
| UC09 Tìm kiếm bài viết | Người đọc |
| UC10 Bình luận bài viết | Người đọc |
| UC11 Xóa bình luận | Người đọc, Quản trị viên |
| UC12 Lưu bài viết bookmark | Người đọc |
| UC13 Đăng ký nhận newsletter | Người đăng ký |
| UC14 Hủy đăng ký newsletter | Người đăng ký |
| UC15 Quản lý người dùng | Quản trị viên |
| UC16 Kiểm duyệt nội dung | Quản trị viên |
| UC17 Xem thống kê bài viết | Tác giả |
| UC18 Cung cấp RSS feed | Công cụ tìm kiếm |
| UC19 Cung cấp Sitemap | Công cụ tìm kiếm |

### Quan hệ Include / Extend

- **UC03 «include» UC20** — Tạo bài viết bao gồm Tải lên ảnh bìa (chi tiết gộp từ REQ-017).
- **UC04 «include» UC20** — Chỉnh sửa bài viết bao gồm Tải lên ảnh bìa.
- **UC06 «include» UC21** — Khi xuất bản bài mới, «include» Gửi email thông báo cho subscriber.
- **UC13 «include» UC21** — Đăng ký newsletter «include» Gửi email xác nhận.
- **UC09 «extend» UC07** — Tìm kiếm là biến thể mở rộng của Xem danh sách bài viết.
- **UC22 «extend» UC10** — Trả lời bình luận là biến thể mở rộng của Bình luận bài viết.

> Quy ước UML: đường **liền, không mũi tên** = association (actor ↔ use case). Đường **đứt nét, có mũi tên** = «include»/«extend» (use case ↔ use case). Mũi tên «include» trỏ từ use case nền sang use case được bao gồm; mũi tên «extend» trỏ từ use case mở rộng sang use case nền.

---

## Use Case Diagram (UML)

### Lưu ý về Mermaid

Mermaid **không có loại sơ đồ Use Case gốc (native)** — không hỗ trợ hình người que hay ellipse theo chuẩn UML. Sơ đồ dưới đây dùng `flowchart` với quy ước mô phỏng bám sát ảnh:

| Ký hiệu UML | Mô phỏng trong Mermaid |
|---|---|
| Actor (hình người) | Node không viền + emoji (👤/✍️/🛠️/…) — Mermaid không có hình người que |
| Use case (ellipse) | Shape stadium `([...])` tô nền tan `#F5DEB3` |
| System boundary | `subgraph` (hình chữ nhật) |
| Association (đường liền, không mũi tên) | `---` |
| «include»/«extend» (đường đứt nét + mũi tên + nhãn đỏ) | `-.->|\"«include»\"|` + `linkStyle` tô đỏ |

```mermaid
flowchart LR
    classDef actor fill:none,stroke:none,color:#000,font-weight:bold;
    classDef uc fill:#F5DEB3,stroke:#000,color:#000;

    subgraph SYS["HỆ THỐNG WEB BLOG"]
        UC01([Đăng ký tài khoản]):::uc
        UC02([Đăng nhập]):::uc
        UC03([Tạo bài viết]):::uc
        UC04([Chỉnh sửa bài viết]):::uc
        UC05([Xóa bài viết]):::uc
        UC06([Quản lý trạng thái bài viết]):::uc
        UC07([Xem danh sách bài viết]):::uc
        UC08([Xem chi tiết bài viết]):::uc
        UC09([Tìm kiếm bài viết]):::uc
        UC10([Bình luận bài viết]):::uc
        UC11([Xóa bình luận]):::uc
        UC12([Lưu bài viết bookmark]):::uc
        UC13([Đăng ký nhận newsletter]):::uc
        UC14([Hủy đăng ký newsletter]):::uc
        UC15([Quản lý người dùng]):::uc
        UC16([Kiểm duyệt nội dung]):::uc
        UC17([Xem thống kê bài viết]):::uc
        UC18([Cung cấp RSS feed]):::uc
        UC19([Cung cấp Sitemap]):::uc
        UC20([Tải lên ảnh bìa]):::uc
        UC21([Gửi email thông báo]):::uc
        UC22([Trả lời bình luận]):::uc
    end

    Reader["👤 Người đọc"]:::actor
    Author["✍️ Tác giả"]:::actor
    Admin["🛠️ Quản trị viên"]:::actor
    Subscriber["📬 Người đăng ký"]:::actor
    EmailSys["📨 Hệ thống Email"]:::actor
    StorageSys["🗄️ Kho lưu trữ file (S3/MinIO)"]:::actor
    SearchEng["🔍 Công cụ tìm kiếm"]:::actor

    %% Association — đường liền, không mũi tên (Primary actor)
    Reader --- UC01
    Reader --- UC02
    Reader --- UC07
    Reader --- UC08
    Reader --- UC09
    Reader --- UC10
    Reader --- UC11
    Reader --- UC12

    Author --- UC02
    Author --- UC03
    Author --- UC04
    Author --- UC05
    Author --- UC06
    Author --- UC17

    Admin --- UC02
    Admin --- UC05
    Admin --- UC11
    Admin --- UC15
    Admin --- UC16

    Subscriber --- UC01
    Subscriber --- UC13
    Subscriber --- UC14

    %% Association — Secondary actor
    SearchEng --- UC18
    SearchEng --- UC19
    EmailSys --- UC21
    StorageSys --- UC20

    %% «include» / «extend» — đường đứt nét, có mũi tên, nhãn guillemets
    UC03 -.->|"«include»"| UC20
    UC04 -.->|"«include»"| UC20
    UC06 -.->|"«include»"| UC21
    UC13 -.->|"«include»"| UC21
    UC09 -.->|"«extend»"| UC07
    UC22 -.->|"«extend»"| UC10

    %% Tô đỏ 6 đường include/extend (index 0-based, thứ tự edge 26..31)
    linkStyle 26,27,28,29,30,31 stroke:#d00,stroke-width:1.5px;
```

> ⚠️ `linkStyle` dùng index 0-based theo đúng thứ tự các edge khai báo. Nếu thêm/bớt edge phía trên, cần cập nhật lại index.

### Phương án PlantUML (khớp 100% ảnh)

Ảnh bạn gửi đúng là phong cách mặc định của **PlantUML** (hình người que, ellipse nền tan, nhãn «include»/«extend» màu đỏ). Mermaid **không thể** tái tạo chính xác hình người que/ellipse, nên nếu cần bản đúng chuẩn UML, dùng PlantUML:

```plantuml
@startuml
left to right direction
skinparam usecase {
  BackgroundColor #F5DEB3
  BorderColor black
}
skinparam actorStyle awesome

actor "Người đọc" as Reader
actor "Tác giả" as Author
actor "Quản trị viên" as Admin
actor "Người đăng ký" as Subscriber
actor "Hệ thống Email" as Email
actor "Kho lưu trữ file (S3/MinIO)" as Storage
actor "Công cụ tìm kiếm" as Search

rectangle "HỆ THỐNG WEB BLOG" {
  usecase "Đăng ký tài khoản" as UC01
  usecase "Đăng nhập" as UC02
  usecase "Tạo bài viết" as UC03
  usecase "Chỉnh sửa bài viết" as UC04
  usecase "Xóa bài viết" as UC05
  usecase "Quản lý trạng thái bài viết" as UC06
  usecase "Xem danh sách bài viết" as UC07
  usecase "Xem chi tiết bài viết" as UC08
  usecase "Tìm kiếm bài viết" as UC09
  usecase "Bình luận bài viết" as UC10
  usecase "Xóa bình luận" as UC11
  usecase "Lưu bài viết bookmark" as UC12
  usecase "Đăng ký nhận newsletter" as UC13
  usecase "Hủy đăng ký newsletter" as UC14
  usecase "Quản lý người dùng" as UC15
  usecase "Kiểm duyệt nội dung" as UC16
  usecase "Xem thống kê bài viết" as UC17
  usecase "Cung cấp RSS feed" as UC18
  usecase "Cung cấp Sitemap" as UC19
  usecase "Tải lên ảnh bìa" as UC20
  usecase "Gửi email thông báo" as UC21
  usecase "Trả lời bình luận" as UC22
}

Reader --> UC01
Reader --> UC02
Reader --> UC07
Reader --> UC08
Reader --> UC09
Reader --> UC10
Reader --> UC11
Reader --> UC12

Author --> UC02
Author --> UC03
Author --> UC04
Author --> UC05
Author --> UC06
Author --> UC17

Admin --> UC02
Admin --> UC05
Admin --> UC11
Admin --> UC15
Admin --> UC16

Subscriber --> UC01
Subscriber --> UC13
Subscriber --> UC14

Search --> UC18
Search --> UC19
Email --> UC21
Storage --> UC20

UC03 ..> UC20 : <<include>>
UC04 ..> UC20 : <<include>>
UC06 ..> UC21 : <<include>>
UC13 ..> UC21 : <<include>>
UC09 ..> UC07 : <<extend>>
UC22 ..> UC10 : <<extend>>
@enduml
```