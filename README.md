# Chat2Excel

Chat2Excel is a microservice-based application for uploading Excel files, previewing parsed data, and using an AI assistant to generate analysis or chart-ready responses from spreadsheet content.

## Features

- User authentication, profile lookup, password change, and logout
- Excel upload, file listing, download, preview, restore, and delete APIs
- AI chat over uploaded file metadata and table mappings
- LLM provider management for DashScope and DeepSeek
- Gateway routing with Spring Cloud Gateway and Nacos service discovery
- Vue 3 frontend built with Vite and Element Plus
- MCP service exposing tool-style calls for user auth, file listing, and AI chat

## Architecture

| Module | Port | Description |
| --- | ---: | --- |
| `frontend-service` | 5173 | Vue 3 + Vite web application |
| `gateway-service` | 8080 | API gateway, CORS, and service routing |
| `user-service` | 9001 | Authentication and user management |
| `ai-service` | 9002 | AI chat, SQL generation, provider switching, and history |
| `file-service` | 9003 | Excel upload, parsing, preview, and file metadata |
| `mcp-service` | 9004 | MCP-style tool API wrapper |
| `common-service` | - | Shared utilities, Redis, OSS, mail, JWT, and common response types |

## Tech Stack

- Java 17, Spring Boot 3.2, Spring Cloud 2023
- Spring Cloud Alibaba Nacos
- MyBatis-Plus, MySQL, Redis
- Apache POI, EasyExcel
- DashScope, DeepSeek
- Vue 3, Vite, Element Plus, Axios, Chart.js

## Prerequisites

- JDK 17+
- Maven 3.8+
- Node.js 18+
- MySQL 8+
- Redis
- Nacos
- Optional: Aliyun OSS, SMTP mailbox, DashScope API key, DeepSeek API key

## Configuration

Runtime secrets are read from environment variables. Copy `.env.example` and fill in local values before starting the services.

Important variables:

| Variable | Purpose |
| --- | --- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | MySQL connection |
| `REDIS_PASSWORD` | Redis password, leave empty if Redis has no password |
| `NACOS_USERNAME`, `NACOS_PASSWORD` | Nacos credentials |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | SMTP account and authorization code |
| `DASHSCOPE_API_KEY` | DashScope API key |
| `DEEPSEEK_API_KEY`, `DEEPSEEK_BASE_URL` | DeepSeek API configuration |
| `ALIYUN_OSS_ACCESS_KEY_ID`, `ALIYUN_OSS_ACCESS_KEY_SECRET`, `ALIYUN_OSS_BUCKET_NAME` | Aliyun OSS storage |
| `GATEWAY_TOKEN` | Internal gateway verification token |

Do not commit real secrets. If a real key has been committed or shared before, revoke it in the provider console and create a new one.

## Backend Setup

Create the database used by the default configuration:

```sql
CREATE DATABASE bite_excel DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

Build all backend modules:

```bash
mvn clean package
```

Start services in this order:

```bash
mvn -pl gateway-service spring-boot:run
mvn -pl user-service spring-boot:run
mvn -pl file-service spring-boot:run
mvn -pl ai-service spring-boot:run
mvn -pl mcp-service spring-boot:run
```

The gateway exposes backend APIs under `/api/v1`.

## Frontend Setup

```bash
cd frontend-service
npm install
npm run dev
```

For local development, copy `frontend-service/.env.example` to `frontend-service/.env` if you need to change the gateway base URL.

## API Overview

Gateway paths:

- `/api/v1/users/**` -> `user-service`
- `/api/v1/files/**` -> `file-service`
- `/api/v1/ai/**` -> `ai-service`
- `/api/v1/llm/**` -> `ai-service`

Main endpoints:

- `POST /api/v1/users/verification-code`
- `POST /api/v1/users/auth`
- `GET /api/v1/users/info`
- `POST /api/v1/users/change-password`
- `POST /api/v1/users/logout`
- `POST /api/v1/files/upload/single`
- `GET /api/v1/files/list`
- `GET /api/v1/files/download`
- `GET /api/v1/files/excel/preview/{fileId}`
- `GET /api/v1/files/excel/info/{fileId}`
- `POST /api/v1/files/restore/{fileId}`
- `DELETE /api/v1/files/delete`
- `POST /api/v1/ai/chat/stream`
- `GET /api/v1/ai/requests`
- `POST /api/v1/ai/send-email`
- `GET /api/v1/llm/providers/list`
- `POST /api/v1/llm/providers/switch`
- `GET /api/v1/llm/providers/current`

## Repository Notes

- Generated files such as `target/`, `frontend-service/node_modules/`, and `frontend-service/dist/` are ignored.
- Local `.env` files are ignored. Commit only `.env.example`.
- The current repository does not include database migration scripts. Add schema migration files before deploying to a shared environment.
