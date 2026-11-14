# ERD Mapping — Web Blog (FastAPI Backend)

Chuyển đổi **Class Diagram** (`entity.md`) sang **ERD (Entity–Relationship Diagram)** theo các bước chuẩn CNPM.

---

## Bước 1: Xác định các thực thể cần lưu trữ (Entity)

Loại bỏ các class không chứa dữ liệu cần lưu (chỉ có behavior/operation), giữ lại các persistent class:

| Class (entity.md) | Có lưu trữ? | Entity trong ERD | Ghi chú |
|---|---|---|---|
| User | ✔ | `users` | — |
| Role | ✔ | `roles` | — |
| Post | ✔ | `posts` | — |
| Comment | ✔ | `comments` | Quan hệ self-reference |
| Media | ✔ | `media` | — |
| Bookmark | ✔ | `bookmarks` | Bảng nối N–M |
| Tag | ✔ | `tags` | — |
| PostTag | ✔ | `post_tags` | Bảng nối N–M |
| Subscriber | ✔ | `subscribers` | Không quan hệ với bảng nào |

➜ 9 entity (bảng) cần tạo.

---

## Bước 2: Mapping Attribute → Column (kiểu dữ liệu SQL)

Quy ước: `PK` = khóa chính, `FK` = khóa ngoại, `UK` = unique, `NN` = not null.

### roles
| Column | Kiểu | Ràng buộc | Từ |
|---|---|---|---|
| role_id | SERIAL | PK | roleId |
| name | VARCHAR(50) | UK, NN | name |
| permissions | TEXT | | permissions |

### users
| Column | Kiểu | Ràng buộc | Từ |
|---|---|---|---|
| user_id | SERIAL | PK | userId |
| email | VARCHAR(255) | UK, NN | email |
| password_hash | VARCHAR(255) | NN | passwordHash |
| role_id | INT | FK→roles.role_id, NN | role |
| status | VARCHAR(20) | NN, default 'active' | status |
| first_name | VARCHAR(100) | | firstName |
| last_name | VARCHAR(100) | | lastName |
| gender | VARCHAR(10) | | gender |
| display_name | VARCHAR(100) | | displayName |
| avatar_url | VARCHAR(512) | | avatarUrl |
| bio | TEXT | | bio |
| created_at | TIMESTAMP | NN, default NOW() | createdAt |
| updated_at | TIMESTAMP | NN | updatedAt |
| last_login_at | TIMESTAMP | | lastLoginAt |

### posts
| Column | Kiểu | Ràng buộc | Từ |
|---|---|---|---|
| post_id | SERIAL | PK | postId |
| author_id | INT | FK→users.user_id, NN | authorId |
| thumbnail_id | INT | FK→media.media_id, NULL | thumbnailId |
| title | VARCHAR(255) | NN | title |
| slug | VARCHAR(255) | UK, NN | slug |
| content | TEXT | NN | content |
| excerpt | VARCHAR(500) | | excerpt |
| status | VARCHAR(20) | NN, default 'draft' | status |
| published_at | TIMESTAMP | | publishedAt |
| view_count | INT | NN, default 0 | viewCount |
| created_at | TIMESTAMP | NN, default NOW() | createdAt |
| updated_at | TIMESTAMP | NN | updatedAt |

### comments
| Column | Kiểu | Ràng buộc | Từ |
|---|---|---|---|
| comment_id | SERIAL | PK | commentId |
| post_id | INT | FK→posts.post_id, NN | postId |
| user_id | INT | FK→users.user_id, NN | userId |
| parent_id | INT | FK→comments.comment_id, NULL | parentId |
| content | TEXT | NN | content |
| status | VARCHAR(20) | NN, default 'visible' | status |
| created_at | TIMESTAMP | NN, default NOW() | createdAt |

### media
| Column | Kiểu | Ràng buộc | Từ |
|---|---|---|---|
| media_id | SERIAL | PK | mediaId |
| url | VARCHAR(512) | NN | url |
| alt_text | VARCHAR(255) | | altText |
| mime_type | VARCHAR(100) | NN | mimeType |
| size_bytes | BIGINT | NN | sizeBytes |
| uploaded_by | INT | FK→users.user_id, NN | uploadedBy |
| created_at | TIMESTAMP | NN, default NOW() | createdAt |

### bookmarks
| Column | Kiểu | Ràng buộc | Từ |
|---|---|---|---|
| bookmark_id | SERIAL | PK | bookmarkId |
| user_id | INT | FK→users.user_id, NN | userId |
| post_id | INT | FK→posts.post_id, NN | postId |
| created_at | TIMESTAMP | NN, default NOW() | createdAt |
| — | — | UK(user_id, post_id) | chống trùng bookmark |

### tags
| Column | Kiểu | Ràng buộc | Từ |
|---|---|---|---|
| tag_id | SERIAL | PK | tagId |
| name | VARCHAR(100) | UK, NN | name |
| slug | VARCHAR(120) | UK, NN | slug |

### post_tags
| Column | Kiểu | Ràng buộc | Từ |
|---|---|---|---|
| post_id | INT | FK→posts.post_id, NN | postId |
| tag_id | INT | FK→tags.tag_id, NN | tagId |
| — | — | PK(post_id, tag_id) | khóa chính phức hợp |

### subscribers
| Column | Kiểu | Ràng buộc | Từ |
|---|---|---|---|
| subscriber_id | SERIAL | PK | subscriberId |
| email | VARCHAR(255) | UK, NN | email |
| status | VARCHAR(20) | NN, default 'active' | status |
| unsubscribe_token | VARCHAR(255) | UK, NN | unsubscribeToken |
| subscribed_at | TIMESTAMP | NN, default NOW() | subscribedAt |

---

## Bước 3: Mapping Relationships (theo bội số)

| Class Diagram | Bội số | ERD | Cách ánh xạ |
|---|---|---|---|
| Role → User (`gán cho`) | 1 – N | `roles` 1:N `users` | FK `users.role_id` trỏ `roles.role_id` |
| User → Post (`viết`) | 1 – N | `users` 1:N `posts` | FK `posts.author_id` trỏ `users.user_id` |
| User → Comment (`viết`) | 1 – N | `users` 1:N `comments` | FK `comments.user_id` trỏ `users.user_id` |
| User → Media (`tải lên`) | 1 – N | `users` 1:N `media` | FK `media.uploaded_by` trỏ `users.user_id` |
| Post → Comment (`có`) | 1 – N | `posts` 1:N `comments` | FK `comments.post_id` trỏ `posts.post_id` |
| Post → Media (`ảnh bìa`) | 1 – 0..1 | `posts` 1:1 `media` (optional) | FK `posts.thumbnail_id` trỏ `media.media_id` (null) |
| User ↔ Post (`bookmark`) | N – M | `users` N:M `posts` | Bảng nối `bookmarks` (FK 2 bên + surrogate PK + UK) |
| Post ↔ Tag (`gắn thẻ`) | N – M | `posts` N:M `tags` | Bảng nối `post_tags` (composite PK post_id+tag_id) |
| Subscriber | — | độc lập | Không có quan hệ |

**Quy tắc áp dụng:**
- **1 – N** → đặt FK ở bảng phía **N**.
- **1 – 1 (0..1)** → đặt FK ở bảng phía optional (`posts.thumbnail_id` nullable).
- **N – M** → tạo **bảng nối** gồm 2 FK; `post_tags` dùng khóa chính phức hợp `(post_id, tag_id)`, `bookmarks` giữ surrogate PK + unique `(user_id, post_id)`.

---

## Bước 4: Xử lý các trường hợp đặc biệt

| Trường hợp | Cách xử lý |
|---|---|
| **Self-reference** (Comment → Comment: reply) | FK `comments.parent_id` trỏ về `comments.comment_id` (nullable) — tham chiếu chính |
| **Khóa chính phức hợp** | `post_tags(post_id, tag_id)` |
| **Ràng buộc duy nhất phụ** | `bookmarks(user_id, post_id)`, `users.email`, `tags.slug`, `posts.slug`, `subscribers.email`, `subscribers.unsubscribe_token` |
| **Xóa tầng (ON DELETE)** | `comments → posts/users`: CASCADE; `post_tags → posts/tags`: CASCADE; `bookmarks → posts/users`: CASCADE; `posts.thumbnail_id → media`: SET NULL |
| **Chỉ số (index)** | UNIQUE index trên `slug`, `email`, `unsubscribe_token`; index thường trên `posts.author_id`, `comments.post_id`, `comments.user_id`, `post_tags.tag_id` |
| **Subscriber độc lập** | Không gắn FK vào `users` (subscriber có thể chưa đăng ký tài khoản) |

---

## Bước 5: ERD Diagram (Mermaid)

```mermaid
erDiagram
    ROLES ||--o{ USERS : "gán cho"
    USERS ||--o{ POSTS : "viết"
    USERS ||--o{ COMMENTS : "viết"
    USERS ||--o{ MEDIA : "tải lên"
    USERS ||--o{ BOOKMARKS : "lưu"
    POSTS ||--o{ COMMENTS : "có"
    POSTS ||--o| MEDIA : "ảnh bìa"
    POSTS ||--o{ BOOKMARKS : "được lưu"
    POSTS ||--o{ POST_TAGS : "gắn"
    TAGS ||--o{ POST_TAGS : "thuộc"
    COMMENTS ||--o{ COMMENTS : "trả lời"

    ROLES {
        int role_id PK
        varchar name UK
        text permissions
    }

    USERS {
        int user_id PK
        varchar email UK
        varchar password_hash
        int role_id FK
        varchar status
        varchar first_name
        varchar last_name
        varchar gender
        varchar display_name
        varchar avatar_url
        text bio
        timestamp created_at
        timestamp updated_at
        timestamp last_login_at
    }

    POSTS {
        int post_id PK
        int author_id FK
        int thumbnail_id FK
        varchar title
        varchar slug UK
        text content
        varchar excerpt
        varchar status
        timestamp published_at
        int view_count
        timestamp created_at
        timestamp updated_at
    }

    COMMENTS {
        int comment_id PK
        int post_id FK
        int user_id FK
        int parent_id FK
        text content
        varchar status
        timestamp created_at
    }

    MEDIA {
        int media_id PK
        varchar url
        varchar alt_text
        varchar mime_type
        bigint size_bytes
        int uploaded_by FK
        timestamp created_at
    }

    BOOKMARKS {
        int bookmark_id PK
        int user_id FK
        int post_id FK
        timestamp created_at
    }

    TAGS {
        int tag_id PK
        varchar name UK
        varchar slug UK
    }

    POST_TAGS {
        int post_id PK
        int tag_id PK
    }

    SUBSCRIBERS {
        int subscriber_id PK
        varchar email UK
        varchar status
        varchar unsubscribe_token UK
        timestamp subscribed_at
    }
```

> Quy ước ký hiệu trong Mermaid: `||--o{` = một-có-nhiều, `||--o|` = một-có-một (optional), `o{` = nhiều, `UK`/`PK`/`FK` = ràng buộc khóa.
