# Recruitment API

Mini API tuyển dụng viết bằng **Java 17 + Spring Boot 3**, dùng **PostgreSQL** và **Flyway** cho migration.
Ứng dụng cung cấp CRUD công ty, CRUD tin tuyển dụng, tìm kiếm/lọc/phân trang/sắp xếp tin tuyển dụng,
và nộp hồ sơ ứng tuyển kèm các ràng buộc nghiệp vụ.

## Tính năng

- CRUD `Company` (`/companies`).
- CRUD `Job` (`/jobs`), mỗi Job thuộc một Company.
- `GET /jobs`: tìm theo từ khoá, lọc theo địa điểm và trạng thái, phân trang, sắp xếp.
- `POST /jobs/{id}/applications`: nộp hồ sơ ứng tuyển.
  - Từ chối trùng email (không phân biệt hoa/thường) trong cùng một Job.
  - Từ chối khi Job đang `CLOSED`.
  - Có unique constraint ở database để chống trùng khi có request đồng thời.
- Validate dữ liệu đầu vào bằng Jakarta Bean Validation và kiểm tra nghiệp vụ ở tầng service.
- Mọi lỗi trả về cùng một cấu trúc JSON, gồm `status`, `code`, `message`, `path`, `fieldErrors`.
- Swagger UI / OpenAPI để thử API trực tiếp.
- Unit test tầng service (Mockito) và integration test API (MockMvc + H2).

## Công nghệ

| Thành phần | Lựa chọn |
|---|---|
| Ngôn ngữ | Java 17 |
| Framework | Spring Boot 3.5.16 (Spring Web, Spring Data JPA, Validation) |
| Database | PostgreSQL 17 (Docker Compose); đã kiểm thử thêm với PostgreSQL 18 |
| Migration | Flyway |
| Test | JUnit 5, Mockito, AssertJ, MockMvc, H2 (chế độ PostgreSQL) |
| Tài liệu API | springdoc-openapi (Swagger UI) |
| Build | Maven Wrapper |

## Cấu trúc thư mục

```text
.
├── docker-compose.yml
├── pom.xml
├── mvnw / mvnw.cmd
└── src
    ├── main
    │   ├── java/com/example/recruitment
    │   │   ├── config/          # cấu hình OpenAPI
    │   │   ├── controller/      # REST controllers
    │   │   ├── dto/             # request/response records
    │   │   ├── entity/          # Company, Job, JobApplication, JobStatus
    │   │   ├── exception/       # ApiError và GlobalExceptionHandler
    │   │   ├── repository/      # Spring Data JPA repositories
    │   │   └── service/         # nghiệp vụ, Specification tìm kiếm
    │   └── resources
    │       ├── application.yml
    │       └── db/migration/V1__init_schema.sql
    └── test
        ├── java/com/example/recruitment/...
        └── resources/application-test.yml
```

## Chạy nhanh

Yêu cầu:

- JDK 17 trở lên.
- Docker (hoặc một PostgreSQL đang chạy).
- Không cần cài Maven vì dự án có Maven Wrapper.

### 1. Khởi động PostgreSQL

```bash
docker compose up -d
```

Compose tạo database `recruitment`, user `recruitment`, password `recruitment` và map cổng `5432`.

### 2. Khởi động ứng dụng

Windows (PowerShell):

```powershell
.\mvnw.cmd spring-boot:run
```

Linux/macOS:

```bash
./mvnw spring-boot:run
```

Ứng dụng chạy tại <http://localhost:8080>. Khi khởi động, Flyway tự động chạy migration
[`V1__init_schema.sql`](src/main/resources/db/migration/V1__init_schema.sql) để tạo bảng và index.
Hibernate chạy ở `ddl-auto: validate`, tức là chỉ kiểm tra mapping khớp schema, không tự sửa bảng.

Swagger UI: <http://localhost:8080/swagger-ui.html>  
OpenAPI JSON: <http://localhost:8080/v3/api-docs>

### Cấu hình kết nối database

Các biến môi trường có thể ghi đè giá trị mặc định:

| Biến | Mặc định |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/recruitment` |
| `DB_USERNAME` | `recruitment` |
| `DB_PASSWORD` | `recruitment` |
| `SERVER_PORT` | `8080` |

Ví dụ dùng PostgreSQL có sẵn:

```sql
CREATE USER recruitment WITH PASSWORD 'recruitment';
CREATE DATABASE recruitment OWNER recruitment;
```

Sau đó chạy ứng dụng với `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` phù hợp nếu khác mặc định.

### Build và chạy file jar

Windows:

```powershell
.\mvnw.cmd clean package
java -jar target/recruitment-api-0.0.1-SNAPSHOT.jar
```

Linux/macOS:

```bash
./mvnw clean package
java -jar target/recruitment-api-0.0.1-SNAPSHOT.jar
```

## Chạy test

```powershell
.\mvnw.cmd test
```

hoặc:

```bash
./mvnw test
```

Test không cần PostgreSQL hay Docker: profile `test` dùng H2 in-memory ở chế độ PostgreSQL và chạy
chính migration Flyway của ứng dụng.

Bộ test gồm:

- `CompanyServiceTest`: 4 unit test.
- `JobServiceTest`: 10 unit test.
- `JobApplicationServiceTest`: 5 unit test.
- `RecruitmentApiIntegrationTest`: 5 integration test cho các luồng CRUD, tìm kiếm, ứng tuyển và lỗi.
- `RecruitmentApiApplicationTests`: 1 test khởi động context + Flyway + Hibernate validate.

Các unit test tầng service dùng Mockito, không khởi động Spring context và không cần database.

## API

Base URL: `http://localhost:8080`

| Method | Endpoint | Mô tả | Thành công |
|---|---|---|---|
| `GET` | `/companies` | Danh sách công ty | `200` |
| `GET` | `/companies/{id}` | Chi tiết công ty | `200` |
| `POST` | `/companies` | Tạo công ty | `201` |
| `PUT` | `/companies/{id}` | Cập nhật công ty | `200` |
| `DELETE` | `/companies/{id}` | Xoá công ty (bị từ chối `409` nếu còn Job) | `204` |
| `GET` | `/jobs` | Tìm kiếm, lọc, phân trang, sắp xếp Job | `200` |
| `GET` | `/jobs/{id}` | Chi tiết Job | `200` |
| `POST` | `/jobs` | Tạo Job | `201` |
| `PUT` | `/jobs/{id}` | Cập nhật Job | `200` |
| `DELETE` | `/jobs/{id}` | Xoá Job (bị từ chối `409` nếu còn hồ sơ) | `204` |
| `POST` | `/jobs/{jobId}/applications` | Nộp hồ sơ ứng tuyển | `201` |

### Dữ liệu đầu vào

`Company`:

```json
{
  "name": "Acme Tech",
  "address": "1 Main Street, Ha Noi",
  "website": "https://acme.example"
}
```

- `name`: bắt buộc, tối đa 150 ký tự.
- `address`: bắt buộc, tối đa 255 ký tự.
- `website`: bắt buộc, tối đa 255 ký tự, bắt đầu bằng `http://` hoặc `https://`.

`Job`:

```json
{
  "title": "Backend Engineer",
  "description": "Build and maintain REST APIs with Spring Boot.",
  "salaryFrom": 1000,
  "salaryTo": 2000,
  "location": "Ha Noi",
  "status": "OPEN",
  "companyId": 1
}
```

- `title`: bắt buộc, tối đa 200 ký tự.
- `description`: bắt buộc, tối đa 5000 ký tự.
- `salaryFrom`, `salaryTo`: bắt buộc, không âm, tối đa 2 chữ số thập phân; `salaryTo >= salaryFrom`.
- `location`: bắt buộc, tối đa 150 ký tự.
- `status`: `OPEN` hoặc `CLOSED`.
- `companyId`: bắt buộc, phải trỏ tới Company tồn tại.

`Application`:

```json
{
  "fullName": "Nguyen Van A",
  "email": "candidate@example.com",
  "cvUrl": "https://cv.example/candidate-a.pdf"
}
```

- `fullName`: bắt buộc, tối đa 150 ký tự.
- `email`: bắt buộc, đúng định dạng email, tối đa 255 ký tự; được chuẩn hoá thành chữ thường.
- `cvUrl`: bắt buộc, tối đa 500 ký tự, bắt đầu bằng `http://` hoặc `https://`.
- `appliedAt` do server tự sinh, không nhận từ client.
- Không có endpoint lấy danh sách application trong phạm vi bài mini API này.

### Tìm kiếm Job: `GET /jobs`

| Query param | Ý nghĩa | Mặc định |
|---|---|---|
| `keyword` | Tìm không phân biệt hoa/thường trong `title`, `description` và tên company | không lọc |
| `location` | Lọc địa điểm theo chuỗi con, không phân biệt hoa/thường | không lọc |
| `status` | `OPEN` hoặc `CLOSED` | không lọc |
| `page` | Trang, bắt đầu từ `0` | `0` |
| `size` | Số phần tử mỗi trang, từ `1` đến `100` | `20` |
| `sort` | `field,asc` hoặc `field,desc` | `createdAt,desc` |

Các field được phép sắp xếp: `id`, `title`, `salaryFrom`, `salaryTo`, `location`, `status`, `createdAt`, `updatedAt`.
Field không hợp lệ trả về `400` với code `INVALID_SORT`.

Ví dụ:

```http
GET /jobs?keyword=java&location=ha%20noi&status=OPEN&page=0&size=10&sort=salaryFrom,desc
```

Kết quả:

```json
{
  "content": [
    {
      "id": 2,
      "title": "Senior Java Developer",
      "description": "Distributed systems and Kafka",
      "salaryFrom": 2000.00,
      "salaryTo": 3000.00,
      "location": "Ha Noi, Vietnam",
      "status": "OPEN",
      "companyId": 1,
      "companyName": "Acme Tech",
      "createdAt": "2026-12-15T03:00:00Z",
      "updatedAt": "2026-12-15T03:00:00Z"
    }
  ],
  "page": 0,
  "size": 10,
  "totalElements": 2,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

`content` chỉ gồm các phần tử của trang hiện tại; các trường phân trang nằm ngang hàng với `content`.

### Ví dụ request với curl

Giả sử database mới và ứng dụng đang chạy ở `http://localhost:8080`. Có thể dùng `jq` để lấy id;
nếu không có `jq`, thay các biến bằng id thực tế trong response.

```bash
BASE_URL=http://localhost:8080
```

Tạo công ty:

```bash
COMPANY_ID=$(
  curl -s -X POST "$BASE_URL/companies" \
    -H "Content-Type: application/json" \
    -d '{"name":"Acme Tech","address":"1 Main Street, Ha Noi","website":"https://acme.example"}' \
  | jq -r '.id'
)
```

Response `201`:

```json
{
  "id": 1,
  "name": "Acme Tech",
  "address": "1 Main Street, Ha Noi",
  "website": "https://acme.example",
  "createdAt": "2026-12-15T03:00:00Z",
  "updatedAt": "2026-12-15T03:00:00Z"
}
```

Tạo Job:

```bash
JOB_ID=$(
  curl -s -X POST "$BASE_URL/jobs" \
    -H "Content-Type: application/json" \
    -d "{
      \"title\":\"Backend Engineer\",
      \"description\":\"Build and maintain REST APIs with Spring Boot.\",
      \"salaryFrom\":1000,
      \"salaryTo\":2000,
      \"location\":\"Ha Noi\",
      \"status\":\"OPEN\",
      \"companyId\":${COMPANY_ID}
    }" \
  | jq -r '.id'
)
```

Tìm kiếm:

```bash
curl -s "$BASE_URL/jobs?keyword=backend&location=ha%20noi&status=OPEN&page=0&size=10&sort=salaryFrom,desc"
```

Nộp hồ sơ:

```bash
curl -i -X POST "$BASE_URL/jobs/${JOB_ID}/applications" \
  -H "Content-Type: application/json" \
  -d '{
    "fullName":"Nguyen Van A",
    "email":"candidate@example.com",
    "cvUrl":"https://cv.example/candidate-a.pdf"
  }'
```

Response `201`:

```json
{
  "id": 1,
  "jobId": 1,
  "fullName": "Nguyen Van A",
  "email": "candidate@example.com",
  "cvUrl": "https://cv.example/candidate-a.pdf",
  "appliedAt": "2026-12-15T03:05:00Z"
}
```

Nộp trùng email trong cùng Job (kể cả khác hoa/thường) trả `409`:

```bash
curl -i -X POST "$BASE_URL/jobs/${JOB_ID}/applications" \
  -H "Content-Type: application/json" \
  -d '{
    "fullName":"Nguyen Van A",
    "email":"CANDIDATE@example.com",
    "cvUrl":"https://cv.example/candidate-a-v2.pdf"
  }'
```

Đóng Job rồi nộp hồ sơ mới:

```bash
curl -i -X PUT "$BASE_URL/jobs/${JOB_ID}" \
  -H "Content-Type: application/json" \
  -d "{
    \"title\":\"Backend Engineer\",
    \"description\":\"Build and maintain REST APIs with Spring Boot.\",
    \"salaryFrom\":1000,
    \"salaryTo\":2000,
    \"location\":\"Ha Noi\",
    \"status\":\"CLOSED\",
    \"companyId\":${COMPANY_ID}
  }"

curl -i -X POST "$BASE_URL/jobs/${JOB_ID}/applications" \
  -H "Content-Type: application/json" \
  -d '{
    "fullName":"Tran Van B",
    "email":"other@example.com",
    "cvUrl":"https://cv.example/candidate-b.pdf"
  }'
```

Request thứ hai trả `409` với code `JOB_CLOSED`.

Cập nhật công ty (`PUT /companies/{id}`) dùng cùng body với tạo công ty. Xoá dùng `DELETE`.

## Lỗi và mã lỗi

Mọi lỗi đều trả JSON cùng cấu trúc. `fieldErrors` luôn là một array (rỗng nếu lỗi không gắn với field).

```json
{
  "timestamp": "2026-12-15T03:10:00Z",
  "status": 400,
  "error": "Bad Request",
  "code": "VALIDATION_ERROR",
  "message": "Request validation failed",
  "path": "/companies",
  "fieldErrors": [
    {
      "field": "name",
      "message": "name is required"
    },
    {
      "field": "website",
      "message": "website must be a valid http(s) URL"
    }
  ]
}
```

Các `code` chính:

| HTTP | `code` | Khi nào |
|---|---|---|
| `400` | `VALIDATION_ERROR` | Body không hợp lệ theo Bean Validation |
| `400` | `MALFORMED_REQUEST` | JSON sai cú pháp, thiếu body, có field lạ hoặc field sai kiểu dữ liệu |
| `400` | `INVALID_PARAMETER` | Query/path param sai kiểu (ví dụ `status=PAUSED`) |
| `400` | `INVALID_SORT` | Field hoặc chiều sắp xếp không hợp lệ |
| `400` | `INVALID_PAGE`, `INVALID_SIZE` | Phân trang ngoài phạm vi |
| `400` | `INVALID_SALARY_RANGE` | `salaryTo < salaryFrom` (kiểm tra ở tầng service; lương âm bị chặn sớm hơn bởi validation) |
| `404` | `RESOURCE_NOT_FOUND` | Không tìm thấy Company/Job hoặc endpoint |
| `405` | `METHOD_NOT_ALLOWED` | Sai HTTP method |
| `409` | `DUPLICATE_APPLICATION` | Email đã ứng tuyển vào chính Job đó |
| `409` | `JOB_CLOSED` | Job đã đóng |
| `409` | `COMPANY_HAS_JOBS` | Xoá Company khi còn Job |
| `409` | `JOB_HAS_APPLICATIONS` | Xoá Job khi còn hồ sơ |
| `409` | `DATA_INTEGRITY_VIOLATION` | Xung đột dữ liệu khác từ database |
| `415` | `UNSUPPORTED_MEDIA_TYPE` | Content-Type không phải JSON |
| `500` | `INTERNAL_ERROR` | Lỗi ngoài dự kiến |

Ví dụ lỗi trùng hồ sơ (`409`):

```json
{
  "timestamp": "2026-12-15T03:06:00Z",
  "status": 409,
  "error": "Conflict",
  "code": "DUPLICATE_APPLICATION",
  "message": "An application with email 'candidate@example.com' already exists for this job",
  "path": "/jobs/1/applications",
  "fieldErrors": []
}
```

## Migration và ràng buộc dữ liệu

Migration nằm tại [`src/main/resources/db/migration/V1__init_schema.sql`](src/main/resources/db/migration/V1__init_schema.sql):

- `companies`: `id`, `name`, `address`, `website`, `created_at`, `updated_at`.
- `jobs`: `id`, `title`, `description`, `salary_from`, `salary_to`, `location`, `status`, `company_id`,
  `created_at`, `updated_at`; FK tới `companies`; check constraint cho `status` và khoảng lương.
- `applications`: `id`, `job_id`, `full_name`, `email`, `cv_url`, `applied_at`;
  FK tới `jobs`; unique constraint `uk_applications_job_email (job_id, email)`.
- Các FK dùng `ON DELETE RESTRICT`; service kiểm tra trước khi xoá và trả `409` thay vì xoá dây chuyền.

Khi cần thay đổi schema, thêm file mới như `V2__add_column.sql`; không sửa migration đã chạy.

## Quyết định thiết kế

- **Email trong application** được `trim` và chuyển thành chữ thường trước khi lưu, nên
  `Candidate@Example.com` và `candidate@example.com` được xem là trùng trong cùng một Job.
  Unique constraint ở database bảo vệ trường hợp hai request đồng thời cùng vượt qua bước kiểm tra.
- **Trạng thái Job** là chuỗi `OPEN`/`CLOSED`; khi cập nhật Job có thể đóng/mở lại. Ứng dụng chỉ nhận
  hồ sơ khi trạng thái là `OPEN`.
- **Xoá** Company khi còn Job hoặc Job khi còn Application trả `409` để tránh mất dữ liệu ngoài ý muốn.
- **Tìm kiếm** dùng `LIKE` không phân biệt hoa/thường, escape `%` và `_` trong input người dùng.
  `keyword` tìm trên tiêu đề, mô tả và tên công ty.
- **Sắp xếp** chỉ cho phép các field trong whitelist để tránh lỗi/lộ chi tiết truy vấn.
- **Phân trang** bắt đầu từ `0`; kích thước trang tối đa `100`.
- **Lỗi** dùng `ApiException` cho lỗi nghiệp vụ và `GlobalExceptionHandler` cho cả lỗi validation,
  lỗi framework và lỗi không xác định.

## Ghi chú kiểm thử

Các test dùng H2 ở chế độ PostgreSQL với cùng file migration; ngoài ra dự án đã được chạy thử thực tế
với PostgreSQL 18 bằng các request curl cho toàn bộ luồng Company → Job → Application.
