# NCSCM File Transfer

Secure file-transfer portal for the National Centre for Sustainable Coastal Management (NCSCM). Spring Boot provides authentication, file storage, database operations, secure sharing, email notifications, and audit activity. The browser interface is a Kortix-style React UI built from `src/main/resources/templates/ui`.

## Features

- Single- and multiple-file uploads
- Recipient, CC, BCC, subject, message, expiry, and password protection
- Database-backed transfer history and storage usage
- Random URL-safe share tokens instead of sequential public IDs
- Legacy numeric share links redirect to token-based links
- Recipient authorization and password-protected downloads
- Link-only email notifications; files are not email attachments
- Share-link view history with date and time
- User/admin roles with role-specific navigation
- Admin user management, transfer deletion, audit logs, and login logs
- Kortix-style React pages served by Spring Boot on port `8080`
- Scheduled cleanup of expired files

## Technology

- Java 17 and Spring Boot 4.1.2
- Spring MVC, Security, Thymeleaf, Mail, JMS, and Data JPA
- MySQL
- React 19, TypeScript, Vite, Tailwind CSS, and Phosphor Icons
- Embedded Apache ActiveMQ Artemis

## Requirements

- JDK 17
- MySQL 8 or compatible server
- Node.js and npm
- PowerShell or another compatible shell

## Configuration

### Company handoff and customization

For a new organization, copy `.env.example` into the deployment environment and change the company values first. The React workspace reads branding from `/api/config`, so the organization name, subtitle, short name, and product name can be changed without editing page components. Replace the images in `frontend/public/branding/` with the organization’s approved logo and marks, keeping the same filenames or updating the paths in `frontend/src/App.tsx` and the share template.

Recommended production values to review:

- `APP_BASE_URL`, `COMPANY_SHORT_NAME`, `COMPANY_NAME`, `COMPANY_SUBTITLE`, and `PRODUCT_NAME`
- `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, and `DB_PASSWORD`
- `FILETRANSFER_UPLOAD_DIR` and `STORAGE_QUOTA_GB`
- `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, and `MAIL_PASSWORD`
- `JWT_SECRET`, `APP_OAUTH_ENABLED`, `GOOGLE_CLIENT_ID`, and `GOOGLE_CLIENT_SECRET`

Keep secrets in Render environment variables, a secret manager, or the host environment. Do not put real passwords, app passwords, OAuth secrets, or API tokens in `.env.example`, Git, or templates.

Set database and security values as environment variables before starting the server:

```powershell
$env:DB_HOST = "localhost"
$env:DB_PORT = "3306"
$env:DB_NAME = "filetransfer"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "your-database-password"
$env:JWT_SECRET = "replace-with-a-long-random-secret"
```

`DB_PASSWORD` must be set in the same environment that starts Spring Boot; it defaults to an empty password. If MySQL requires a password and this variable is missing or incorrect, the application cannot connect. Sign in with the registered username or work email. A new database has no user accounts, so register an account before signing in.

For production, configure mail settings through environment-backed properties and rotate any credentials used during development. Do not commit passwords, OAuth secrets, or mail app passwords.

The default upload directory is `C:\uploads\`. Change `filetransfer.storage.upload-dir` in `src/main/resources/application.properties` if required. The application process needs permission to create, read, and delete files there.

## Database

Create the database before starting the application:

```sql
CREATE DATABASE filetransfer CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

The application initializes and migrates required tables and columns at startup. The `file_shares.share_token` column stores each random public-link token, and existing transfers are backfilled when the application starts.

## Run the application

### Build the React UI

```powershell
cd frontend
npm install
npm run build
cd ..
```

The build output is written to `src/main/resources/static/app`, which is served by Spring Boot.

### Start Spring Boot

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-17"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"
.\mvnw.cmd spring-boot:run
```

Open `http://localhost:8080/login`. The dashboard is available at `http://localhost:8080/dashboard`.

## Frontend development

```powershell
cd frontend
npm run dev
```

Build the frontend again with `npm run build` when Spring Boot should serve the latest bundle.

## Important routes

| Route | Purpose |
|---|---|
| `/login` | Sign in |
| `/register` | Create an account |
| `/dashboard` | Workspace overview |
| `/dashboard#/upload` | New transfer |
| `/dashboard#/transfers` | Transfer history |
| `/dashboard#/people` | Admin user directory |
| `/dashboard#/audit` | Admin audit log |
| `/dashboard#/login-logs` | Admin login activity |
| `/share/<token>` | Secure recipient share page |

Example token-based link:

```text
http://localhost:8080/share/8581ae72ed4211f19d4d00155de420d5
```

New links and email notifications use the random token rather than the database ID.

## Email behavior

Transfer emails contain a compact Kortix-style notification and a secure portal link. Files are intentionally not sent as attachments. Recipients open the link in the application and download the file after authorization and, when enabled, passphrase verification.

The main notification template is `src/main/resources/templates/email/file-transfer-notification.html`.

## Project structure

```text
src/main/java/                         Spring Boot controllers, services, DAOs, and security
src/main/resources/application.properties  Runtime configuration
src/main/resources/templates/          Thymeleaf pages and email templates
src/main/resources/templates/ui/       Kortix UI primitives, styles, fonts, and themes
frontend/src/                          React application pages and routing
frontend/public/branding/              NCSCM branding assets
src/main/resources/static/app/         Built frontend served by Spring Boot
```

## Testing and verification

```powershell
.\mvnw.cmd test
cd frontend
npm run build
```

After starting the server:

```powershell
Invoke-WebRequest -UseBasicParsing http://localhost:8080/app/index.html
```

## Security notes

- Use HTTPS outside local development.
- Set a strong random `JWT_SECRET`.
- Keep MySQL, SMTP, OAuth, and application credentials outside source control.
- Restrict access to the upload directory.
- Do not expose database IDs as public share identifiers.
- Review audit and login logs regularly.
