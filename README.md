# Intelligent Course Material Q&A and Knowledge Retrieval System

Full-stack course knowledge base for uploading course documents, extracting and chunking their text, prioritizing curated FAQs, and answering student questions with cited passages and highlighted keywords.

- **Backend:** Spring Boot 3.3.5, Java 17, Spring Security (JWT), Spring Data JPA, MySQL 8
- **Frontend:** Vue 3, Vite, Vue Router, Pinia, Axios
- **Document parsing:** Apache PDFBox (PDF), Apache POI (DOCX), UTF-8 readers (TXT/MD)
- **Retrieval:** MySQL FULLTEXT over knowledge chunks with an escaped keyword fallback; exact/keyword FAQ matching is prioritized
- **Storage:** local upload directory (no cloud dependency)
- **Optional extension:** OpenAI-compatible LLM synthesis, disabled by default

---

## 1. Project Layout

```text
E:\Tanvir JR
├── Documents\                              # Provided course reference documents
├── Reports_and_PPT\                        # Design, test, report, AI log, slides
└── Source Code\
    ├── README.md                           # This setup guide
    ├── database\
    │   ├── init.sql                        # Canonical schema + seed data
    │   ├── generate_init.py                # Rebuilds init.sql from sample files
    │   └── migrations\
    │       └── V2__document_tags_and_download_count.sql
    ├── sample-data\                        # PDF, DOCX, TXT, MD sample files
    ├── backend\
    │   ├── pom.xml
    │   ├── uploads\seed\                   # Seeded files referenced by init.sql
    │   └── src\main\java\com\courseqa\...  # Backend source
    └── frontend\
        ├── package.json
        └── src\...                         # Vue views, components, API, stores, router
```

The backend upload root defaults to `uploads` relative to the backend working directory, so run backend commands from `Source Code/backend`. Seeded documents are stored under `backend/uploads/seed/`.

---

## 2. Prerequisites

| Tool | Required version |
|---|---|
| JDK | 17 or newer |
| Maven | 3.9 or newer |
| Node.js / npm | Node 18+ (tested on Node 24), npm 9+ |
| MySQL | 8.0 (tested on 8.0.46) |

No Docker, Redis, Elasticsearch, vector database, or cloud storage is required.

---

## 3. Database Setup

From `Source Code`:

```bash
mysql -u root -p --default-character-set=utf8mb4 < database/init.sql
```

PowerShell (when `mysql` is not on `PATH`, use the full executable path):

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p --default-character-set=utf8mb4 < database/init.sql
```

`init.sql` performs the following:

1. Creates database `course_qa` (`utf8mb4`).
2. Drops/recreates the seven tables in dependency order.
3. Creates FULLTEXT indexes on `document_chunks.chunk_text` and `faqs(question, answer)`.
4. Inserts 5 demo users, 3 categories, 4 sample documents, 5 chunks, 6 FAQs, and 4 sample query logs.
5. Leaves `AUTO_INCREMENT` above seed IDs so new rows start at 100+.

**Existing database upgraded from the Day 5 baseline:** run `database/migrations/V2__document_tags_and_download_count.sql` once to add `documents.tags` and `documents.download_count`. Fresh installs already include both columns in `init.sql`; do **not** run the migration after a fresh install.

### Demo accounts

| Role | Username | Password |
|---|---|---|
| Administrator | `admin01` | `Admin@123` |
| Instructor | `instructor01` | `Instructor@123` |
| Instructor | `instructor02` | `Instructor@123` |
| Student | `student01` | `Student@123` |
| Student | `student02` | `Student@123` |

Passwords are stored as BCrypt hashes. There is no public self-registration; an administrator manages roles and account status.

---

## 4. Run the Backend

### One-click Windows launcher

Double-click `run.bat` in `Source Code`. It starts the backend and frontend in separate terminal windows, waits until both are ready, and opens `http://localhost:5173` in the default browser.

The launcher uses the project-local MySQL data directory at `%USERPROFILE%\.courseqa-tools\mysql-data` on port `3307` (`root`, blank password). It starts that project MySQL instance automatically if it is stopped, so the system MySQL80 service on port `3306` is not required. If `course_qa` is missing from the project instance, the launcher loads `database/init.sql` automatically. Use `run.bat -NoBrowser` to skip opening the browser.

### Manual start

From `Source Code/backend`, set environment variables and start Spring Boot:

### Bash / Git Bash

```bash
export DB_URL='jdbc:mysql://localhost:3306/course_qa?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=utf8'
export DB_USERNAME='root'
export DB_PASSWORD='your-mysql-password'
export JWT_SECRET='replace-with-a-random-secret-at-least-32-bytes'
export APP_UPLOAD_DIR='uploads'
mvn spring-boot:run
```

### PowerShell

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/course_qa?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=utf8"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your-mysql-password"
$env:JWT_SECRET = "replace-with-a-random-secret-at-least-32-bytes"
$env:APP_UPLOAD_DIR = "uploads"
mvn spring-boot:run
```

Build and run the executable jar instead:

```bash
mvn -DskipTests clean package
java -jar target/course-qa-backend-1.0.0.jar
```

Health check: `GET http://localhost:8080/api/health` → `{"status":"UP"}`.

### Configuration reference

| Variable | Default | Purpose |
|---|---|---|
| `SERVER_PORT` | `8080` | Backend HTTP port |
| `DB_URL` | local `course_qa` JDBC URL | MySQL connection |
| `DB_USERNAME` | `root` | MySQL user |
| `DB_PASSWORD` | empty | MySQL password |
| `JWT_SECRET` | dev placeholder | HMAC key, **must be at least 32 bytes**; replace in real deployments |
| `JWT_EXPIRATION_MINUTES` | `480` | Token lifetime |
| `APP_UPLOAD_DIR` | `uploads` | Local file storage root |
| `APP_MAX_UPLOAD_MB` | `20` | Upload size limit |
| `APP_MAX_CHUNKS` | `20000` | Maximum chunks per document |
| `APP_CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Comma-separated allowed frontend origins |
| `APP_LLM_ENABLED` | `false` | Optional LLM synthesis switch |
| `LLM_BASE_URL` | empty | OpenAI-compatible base URL, e.g. `https://api.openai.com/v1` |
| `LLM_API_KEY` | empty | API key (never returned or logged) |
| `LLM_MODEL` | empty | Model name |
| `LLM_TIMEOUT_SECONDS` | `10` | Connect/read timeout |

The LLM extension only receives retrieved passages, must cite `[n]`, and falls back to normal passage results on timeout, error, missing config, or uncited output. The core application works with `APP_LLM_ENABLED=false`.

---

## 5. Run the Frontend

From `Source Code/frontend`:

```bash
npm install
npm run dev
```

Open `http://localhost:5173`. Vite proxies `/api` to `http://localhost:8080`.

Production build:

```bash
npm run build
npm run preview
```

The backend allows the dev origin `http://localhost:5173` by default. If you change the frontend origin, update `APP_CORS_ALLOWED_ORIGINS`.

---

## 6. Features Implemented

### Student

- Log in and search all READY course materials by natural-language question or keywords, including documents uploaded by instructors, administrators, and other students.
- Filter by category and choose 5/8/12 passages.
- See **Standard FAQ answers first**, then cited document passages with highlighted keywords, source title, category, location (`chunk N - p. N`), and relevance score.
- Explicit empty-result state with a friendly message; the query is still logged.
- View personal query history with expandable source snapshots, including citations after a document is deleted.
- Browse active FAQs by category/keyword.
- Upload PDF, DOCX, TXT, and MD files and manage only their own documents from **My Documents**.
- View and download READY documents available through search; only the uploader or an administrator can delete a document.

### Instructor

- View a role-scoped dashboard and navigation.
- Upload PDF, DOCX, TXT, and MD files with title, category, description, and optional comma-separated tags.
- Text is extracted, normalized, and chunked (target 900 chars, ~120 overlap, max 1500) into MySQL.
- View parsing status (`PROCESSING`, `READY`, `FAILED`), chunk count, download count, tags, and failure reason in **My Documents**.
- Download READY course materials available through search and delete only their own documents.
- Create/edit/archive/restore their own FAQs, with priority and category.

### Administrator

- Manage course categories (create/edit/activate/deactivate/delete when unused).
- Use **My Documents** for their own uploads and **Site-wide Repository** to oversee and manage every document with owner visibility.
- Manage users: change roles, enable/disable accounts, with self/last-admin protections.
- View query analytics: total/unique queries, zero-result rate, average latency, top queries, top cited documents, recent queries.
- Manage all FAQs and categories.

### Core retrieval behavior

1. Query is trimmed and validated (2–500 chars; `topK` 1–20, default 8).
2. Active FAQs are matched with normalized exact-first and term-coverage scoring; results rank by score, priority, and recency (top 3).
3. READY document chunks from every uploader are searched with `MATCH(chunk_text) AGAINST (? IN NATURAL LANGUAGE MODE)`; category and document status are filtered in SQL.
4. If FULLTEXT returns no rows, an escaped `LIKE` fallback runs; multi-term fallback hits require at least 50% term coverage.
5. Snippets are extracted around the first match and returned as structured `{text, highlighted}` segments, so the frontend never uses raw HTML.
6. Query and source snapshots are stored in `query_logs` / `query_log_sources` in a separate transaction; a logging failure does not hide the search result.

---

## 7. Verification and Tests

### Backend unit + H2 integration tests

```bash
cd "Source Code/backend"
mvn test
```

Covers chunking/page offsets, HTML-safe highlighting, file signatures (including disguised PDF/DOCX), authentication, role permissions, student upload and ownership, READY document access, duplicate upload, FAQ archive rules, category in-use protection, tag filtering, download-count increment, and more. The MySQL end-to-end test is skipped by default via `@EnabledIfEnvironmentVariable`.

### MySQL end-to-end test

Against a running MySQL with `init.sql` loaded:

```bash
cd "Source Code/backend"
export RUN_MYSQL_IT=true
export DB_URL='jdbc:mysql://localhost:3306/course_qa?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=utf8'
export DB_USERNAME='root'
export DB_PASSWORD='your-mysql-password'
export JWT_SECRET='replace-with-a-random-secret-at-least-32-bytes'
export APP_UPLOAD_DIR='uploads'
mvn -Dtest=MysqlEndToEndTest test
```

It verifies FAQ-prioritized hybrid search, FULLTEXT citations, highlighting, empty results, history, student/admin RBAC, student upload and ownership, READY document access, TXT upload, duplicate upload, invalid PDF, blank PDF failure, tags, download count, and cleanup.

### Frontend build

```bash
cd "Source Code/frontend"
npm run build
```

### Manual edge cases

Use the checklist in `Reports_and_PPT/03_Test_Cases/Test_Cases.md`: unauthorized access, disabled account, invalid/renamed files, duplicate upload, scanned/blank PDF, empty query, special characters, archived FAQ, deleted document history snapshot, category deletion constraint, and last-admin protection.

---

## 8. API Quick Reference

Base URL: `/api`. All endpoints except login/health require `Authorization: Bearer <token>`.

| Area | Endpoints |
|---|---|
| Auth | `POST /auth/login`, `GET /auth/me` |
| Categories | `GET /categories`, `POST /categories`, `PUT /categories/{id}`, `PATCH /categories/{id}/status`, `DELETE /categories/{id}` |
| Documents | `GET /documents` (`categoryId`, `status`, `fileType`, `keyword`, `tag`, `mine`, `page`, `size`), `GET /documents/{id}`, `POST /documents` (multipart: `file`, `title`, `categoryId`, `description?`, `tags?`), `GET /documents/{id}/file`, `DELETE /documents/{id}` |
| FAQs | `GET /faqs`, `GET /faqs/manage`, `POST /faqs`, `PUT /faqs/{id}`, `PATCH /faqs/{id}/status` |
| Q&A + history | `POST /qa/search`, `GET /qa/history`, `GET /qa/history/{id}` |
| Admin | `GET /admin/users`, `PATCH /admin/users/{id}/role`, `PATCH /admin/users/{id}/status`, `GET /admin/analytics/queries?from=&to=` |

Errors use a consistent JSON shape: `timestamp`, `status`, `code`, `message`, `path`, `fieldErrors`, `details`.

Roles: `STUDENT`, `INSTRUCTOR`, `ADMIN`. All authenticated roles may upload documents and list their own uploads (`GET /documents` is ownership-scoped for non-admins; `mine=true` scopes an administrator to their own uploads). READY documents are readable/downloadable for search; deleting a document is restricted to its uploader or an administrator. FAQ management remains `INSTRUCTOR`/`ADMIN`, and category/user/analytics administration remains `ADMIN`. Backend checks role access with `@PreAuthorize` and ownership/business rules in services; frontend route guards are only usability aids.

---

## 9. Document Format and Edge-Case Rules

- **Supported:** text-based PDF, DOCX, TXT, MD (UTF-8). Scanned/image-only PDFs fail with a clear message; OCR is not supported.
- **Max upload:** 20 MB by default (multipart and application checks).
- **File checks:** extension allow-list, PDF/DOCX signature checks, non-empty, text NUL check, safe UUID stored filename, path normalization.
- **Duplicate rule:** same SHA-256 within the same category → `409 DUPLICATE_DOCUMENT`; same content in another category is allowed.
- **Processing failure:** status `FAILED`, zero chunks, file removed, failure reason stored. Failed rows remain visible to their owner/admin and can be deleted.
- **Deletion:** document row + chunks + stored file removed; history source snapshots persist.
- **FAQ lifecycle:** `ACTIVE` / `ARCHIVED`; archived FAQs disappear from student search/list but stay in management views.
- **Categories:** referenced categories cannot be hard-deleted (`409 CATEGORY_IN_USE`); deactivate instead.
- **Admin safety:** cannot demote/disable self; at least one active administrator must remain.
- **Search safety:** SQL values are bound parameters; LIKE wildcards are escaped; text is rendered as plain text or structured highlight segments, never raw HTML.

---

## 10. Mid-Term Change Request Implemented

Two realistic changes were implemented end-to-end (DB + backend + frontend + tests):

1. **Document tags:** `documents.tags` (comma-separated normalized lowercase), upload field, management list filter `tag=`, tag pills in the document table.
2. **Download count:** `documents.download_count` incremented atomically when an authorized user downloads the file, displayed in the repository table.

See `Reports_and_PPT/01_Design_Review/07_Change_Request_Log.md` and `database/migrations/V2__document_tags_and_download_count.sql`.

---

## 11. Troubleshooting

| Symptom | Check |
|---|---|
| `Schema-validation: wrong column type ... content_hash` | Database was created from an older script. Re-run the current `database/init.sql` (or apply required migration). |
| `Access denied for user` | Set correct `DB_USERNAME` / `DB_PASSWORD`; confirm MySQL is listening on the host/port in `DB_URL`. |
| Backend starts but requests return 401 | Send `Authorization: Bearer <token>` from login; token may have expired or user was disabled. |
| CORS error in browser | Add the frontend origin to `APP_CORS_ALLOWED_ORIGINS`, restart backend. |
| Upload returns `FILE_TOO_LARGE` | File exceeds `APP_MAX_UPLOAD_MB` or Spring multipart limit; keep defaults or adjust both consistently. |
| Seeded document download says file not found | Run backend from `Source Code/backend` and keep `uploads/seed/` files; `APP_UPLOAD_DIR` must point to that upload root. |
| Blank PDF upload shows FAILED | Expected: no extractable text and OCR is not supported. |
| Frontend build/dev cannot reach API | Confirm backend runs on `localhost:8080`; Vite dev proxies `/api` there. |
| MySQL test skipped | Set `RUN_MYSQL_IT=true` and all `DB_*` env vars before running `MysqlEndToEndTest`. |

---

## 12. Known Limitations and Future Work

- Ingestion runs synchronously in the request; a queue/worker would improve large-file throughput.
- No OCR for scanned PDFs (explicit non-goal).
- Tag storage is a comma-separated column for the rapid Day 6 change; a normalized tag table would scale better.
- FULLTEXT uses MySQL's default parser; CJK corpora may benefit from the ngram parser plus a tuned fallback.
- Optional LLM synthesis is implemented and guarded but disabled by default; verify with your chosen provider before enabling.
- No public registration, password reset, or user creation UI; seeded/admin-managed accounts only.
- Peer bug-bash Git Issues and remote hosting must be completed with your GitHub/Gitee account and assigned peer. See `Reports_and_PPT/03_Test_Cases/Test_Cases.md`.

---

## 13. Reproducible Setup Checklist

- [ ] JDK 17+ and Maven available
- [ ] MySQL 8 running; `database/init.sql` loaded successfully
- [ ] Backend env vars set; `mvn spring-boot:run` starts with `Started CourseQaApplication`
- [ ] `GET /api/health` returns UP
- [ ] `npm install` and `npm run dev` in frontend; open `http://localhost:5173`
- [ ] Log in as `admin01`, `instructor01`, and `student01`
- [ ] Search "difference between process and thread" and inspect FAQ + cited passages
- [ ] Upload a sample file from `Source Code/sample-data`, inspect READY status and chunk count
- [ ] Run `mvn test`, MySQL `MysqlEndToEndTest`, and `npm run build`
