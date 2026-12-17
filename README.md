# Vert.x 5 Template (Java 21 + OpenAPI 3.1)

Template backend REST API chuẩn production xây dựng trên **Eclipse Vert.x 5.2.5** và **Java 21 LTS**, áp dụng kiến trúc **Package-by-Feature**, hợp đồng **OpenAPI 3.1** (contract-first validation qua `vertx-openapi` & `vertx-web-openapi-router`), **Swagger UI**, **JSON structured logging**, và đầy đủ công cụ kiểm soát chất lượng cho cả làm việc cá nhân lẫn làm việc nhóm.

## Công nghệ & Phiên bản chính

- **Java**: `21` (LTS — `record`, `VerticleBase`, `Future<?>`)
- **Vert.x**: `5.2.5` (`vertx-web`, `vertx-openapi`, `vertx-web-openapi-router`, `vertx-junit5`, `vertx-web-client`)
- **Swagger UI**: `org.webjars.npm:swagger-ui-dist` `5.36.0` (OpenAPI `3.1.0` tại `/docs` & `/docs-json`, hỗ trợ `BearerAuth` JWT)
- **Config**: `io.github.cdimascio:dotenv-java` `3.3.0` (validate fail-fast khi khởi động)
- **Logging**: SLF4J `2.0.19` + Logback `1.6.9` + `logstash-logback-encoder` `9.0` (JSON log kèm `X-Request-ID`)
- **Code Quality & Git Hooks**:
  - `spotless-maven-plugin` `3.12.0` (Google Java Format)
  - `maven-checkstyle-plugin` `3.6.0` + `checkstyle` `14.5.0`
  - `husky` `9.1.7`, `lint-staged` `17.7.0`, `@commitlint/cli` `21.3.0`, `@commitlint/config-conventional` `21.3.0`

---

## Quick Start

### Yêu cầu môi trường
- **JDK 21 LTS** (ví dụ Microsoft OpenJDK / Eclipse Temurin 21)
- **Node.js 20+** & **npm** (quản lý scripts và Git hooks)
- **Maven Wrapper** đã tích hợp sẵn (`./mvnw` / `mvnw.cmd`, Maven `3.10.2`)

### Cài đặt và chạy

```bash
# 1. Cài đặt devDependencies (husky, lint-staged, commitlint)
npm install

# 2. Tạo file .env từ mẫu (nếu chưa có)
cp .env.example .env

# 3. Chạy server chế độ development (mặc định http://localhost:3000)
npm run dev
```

Sau khi server khởi động:
- **Health Check**: `GET http://localhost:3000/api/health`
- **Swagger UI**: `http://localhost:3000/docs`
- **OpenAPI 3.1 JSON**: `http://localhost:3000/docs-json`
- **Examples CRUD**: `http://localhost:3000/api/examples`

---

## Cấu hình biến môi trường (`.env`)

| Biến | Mặc định | Mô tả |
| --- | --- | --- |
| `APP_ENV` | `development` | Môi trường chạy (`development`, `test`, `staging`, `production`) |
| `PORT` | `3000` | Cổng lắng nghe HTTP server (bind `0.0.0.0`) |
| `APP_URL` | `http://localhost:3000` | URL gốc của ứng dụng |
| `API_PREFIX` | `/api` | Tiền tố đường dẫn API (đồng bộ tự động với OpenAPI & router) |
| `SWAGGER_PATH` | `/docs` | Đường dẫn Swagger UI (spec JSON tại `<SWAGGER_PATH>-json`) |
| `CORS_ORIGIN` | `*` | Danh sách origin cho phép CORS (phân tách bằng dấu `,` hoặc `*`) |

> Ngoài ra có thể tuỳ chỉnh `RATE_LIMIT_MAX` (mặc định `120`) và `RATE_LIMIT_WINDOW_SECONDS` (mặc định `60`).

---

## Cấu trúc thư mục & Phân tầng

```text
vertx_template/
├── .github/pull_request_template.md   # Mẫu Pull Request chuẩn team
├── .husky/                            # Git hooks (pre-commit, commit-msg)
├── .vscode/                           # Cấu hình formatOnSave & extensions gợi ý
├── scripts/run.mjs                    # Helper chạy Maven cross-platform & tự tìm JDK 21
├── src/main/
│   ├── java/com/template/vertx/
│   │   ├── Application.java           # Entrypoint khởi tạo Vert.x & shutdown hook
│   │   ├── MainVerticle.java          # Verticle gắn middleware, OpenAPI router & HTTP server
│   │   ├── config/                    # EnvConfig (fail-fast), JsonConfig (JavaTimeModule)
│   │   ├── common/
│   │   │   ├── dto/                   # ApiResponse<T> chuẩn { success, data, message, timestamp }
│   │   │   ├── exception/             # ApiException, NotFoundException
│   │   │   ├── handler/               # RequestId, SecurityHeaders, Cors, RateLimit, GlobalError
│   │   │   └── openapi/               # OpenApiSetup (OpenAPIContract, RouterBuilder, Swagger UI)
│   │   └── modules/
│   │       ├── health/                # Module kiểm tra sức khoẻ hệ thống (/api/health)
│   │       └── example/               # Module CRUD mẫu (/api/examples)
│   │           ├── controllers/       # Tiếp nhận request đã được OpenAPI validate
│   │           ├── dto/               # Java record DTOs
│   │           ├── models/            # Java record Domain models
│   │           └── services/          # Business logic & lưu trữ thread-safe
│   └── resources/
│       ├── openapi.yaml               # Đặc tả OpenAPI 3.1.0 (nguồn chân lý duy nhất cho API)
│       └── logback.xml                # Cấu hình JSON logging
└── src/test/                          # Integration tests với Vert.x JUnit 5 & WebClient
```

---

## Danh sách npm scripts

| Lệnh | Chức năng |
| --- | --- |
| `npm run dev` | Biên dịch và chạy ứng dụng trực tiếp qua Maven `exec:java` |
| `npm run build` | Chạy test và đóng gói executable fat JAR (`target/vertx-template-fat.jar`) |
| `npm run start` | Khởi chạy fat JAR đã build |
| `npm run test` | Chạy unit & integration tests (JUnit 5 + Vert.x WebClient) |
| `npm run type-check` | Biên dịch cả `main` và `test` sources (`mvn test-compile`) |
| `npm run lint` | Kiểm tra quy chuẩn code với Checkstyle |
| `npm run format` | Tự động format code Java theo Google Java Style (Spotless) |

---

## Quy ước Git Commit (Conventional Commits)

Mọi commit được kiểm tra tự động qua **Husky + Commitlint** theo chuẩn:

```text
<type>(<scope>): <subject>
```

Các `<type>` hợp lệ: `feat`, `fix`, `docs`, `style`, `refactor`, `perf`, `test`, `build`, `ci`, `chore`, `revert`.

Ví dụ:
- `feat(example): add pagination to list examples endpoint`
- `fix(openapi): validate empty patch payload`
- `docs(readme): update environment variables table`
