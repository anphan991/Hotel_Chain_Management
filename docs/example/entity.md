# Entities / Class Model — Web Blog (FastAPI Backend)

Các thực thể (entity/class) nghiệp vụ được xác định bằng kỹ thuật **"gạch chân danh từ"** từ `use_case.md` và `uc_specifications.md`, sau đó loại bỏ danh từ không phải thực thể (giao diện, nút bấm, "hệ thống",...) và nhóm các danh từ đồng nghĩa.

> **Thay đổi so với bản trước:** đã **gộp `Account` + `User`** thành một thực thể `User` duy nhất (credentials + profile), bổ sung các thực thể còn thiếu (`Bookmark`, `Subscriber`, `Tag`, `PostTag`, `Role`), và bổ sung thuộc tính/khóa/quan hệ.

---

## 1. Bảng danh từ → Class

| Danh từ | Class | Thuộc tính dự kiến | Nguồn |
|---|---|---|---|
| Tài khoản + Người dùng | User | userId (PK), email, passwordHash, role, status, firstName, lastName, gender, displayName, avatarUrl, bio, createdAt, updatedAt, lastLoginAt | REQ-001,002,025 · Persona |
| Bài viết | Post | postId (PK), authorId (FK→User), title, slug, content, excerpt, status, publishedAt, thumbnailId (FK→Media), viewCount, createdAt, updatedAt | REQ-003→008,020 |
| Bình luận | Comment | commentId (PK), postId (FK→Post), userId (FK→User), parentId (FK→Comment, null), content, status, createdAt | REQ-011→013,022 |
| Ảnh/Media | Media | mediaId (PK), url, altText, mimeType, sizeBytes, uploadedBy (FK→User), createdAt | REQ-017 |
| Đánh dấu | Bookmark | bookmarkId (PK), userId (FK→User), postId (FK→Post), createdAt | REQ-014 |
| Người đăng ký | Subscriber | subscriberId (PK), email, status, unsubscribeToken, subscribedAt | REQ-015,016 |
| Thẻ | Tag | tagId (PK), name, slug | REQ-010 |
| Thẻ–Bài viết | PostTag | postId (FK→Post), tagId (FK→Tag) | REQ-010 |
| Vai trò | Role | roleId (PK), name, permissions | REQ-018,025 |

---

## 2. Bảng quan hệ (Relationships)

| Từ | — | Đến | Bội số | Mô tả |
|---|---|---|---|---|
| Role | → | User | 1 – N | Một vai trò gán cho nhiều người dùng |
| User | → | Post | 1 – N | Một tác giả viết nhiều bài viết |
| User | → | Comment | 1 – N | Một người viết nhiều bình luận |
| User | → | Media | 1 – N | Một người tải lên nhiều ảnh |
| Post | → | Comment | 1 – N | Một bài viết có nhiều bình luận |
| Comment | → | Comment | 1 – N (self) | Một bình luận có nhiều reply (parentId) |
| Post | → | Media | 1 – 0..1 | Một bài viết có tối đa một ảnh bìa |
| User | ↔ | Post | N – M | Quan hệ bookmark (qua `Bookmark`) |
| Post | ↔ | Tag | N – M | Gắn thẻ (qua `PostTag`) |

---

## 3. Class Diagram (Mermaid)

```mermaid
classDiagram
    direction LR

    class User {
        +int userId
        +string email
        +string passwordHash
        +string role
        +string status
        +string firstName
        +string lastName
        +string gender
        +string displayName
        +string avatarUrl
        +string bio
        +datetime createdAt
        +datetime updatedAt
        +datetime lastLoginAt
        +authenticate() bool
        +hasPermission(name) bool
    }

    class Role {
        +int roleId
        +string name
        +string permissions
    }

    class Post {
        +int postId
        +int authorId
        +int thumbnailId
        +string title
        +string slug
        +string content
        +string excerpt
        +string status
        +datetime publishedAt
        +int viewCount
        +datetime createdAt
        +datetime updatedAt
        +publish() void
        +unpublish() void
    }

    class Comment {
        +int commentId
        +int postId
        +int userId
        +int parentId
        +string content
        +string status
        +datetime createdAt
        +reply(content) Comment
    }

    class Media {
        +int mediaId
        +string url
        +string altText
        +string mimeType
        +int sizeBytes
        +int uploadedBy
        +datetime createdAt
    }

    class Bookmark {
        +int bookmarkId
        +int userId
        +int postId
        +datetime createdAt
    }

    class Tag {
        +int tagId
        +string name
        +string slug
    }

    class PostTag {
        +int postId
        +int tagId
    }

    class Subscriber {
        +int subscriberId
        +string email
        +string status
        +string unsubscribeToken
        +datetime subscribedAt
        +unsubscribe() void
    }

    Role "1" --> "0..*" User : gán cho
    User "1" --> "0..*" Post : viết
    User "1" --> "0..*" Comment : viết
    User "1" --> "0..*" Media : tải lên
    User "1" --> "0..*" Bookmark : tạo
    Post "1" --> "0..*" Bookmark : được lưu
    Post "1" --> "0..*" Comment : có
    Comment "0..1" --> "0..*" Comment : trả lời
    Post "1" --> "0..1" Media : ảnh bìa
    Post "1" --> "0..*" PostTag : gắn
    Tag "1" --> "0..*" PostTag : thuộc
```
