# AuthService

AuthService is a Java 21 / Spring Boot REST API that demonstrates persistent account registration, password authentication, JWT access tokens, and rotating refresh tokens backed by MySQL.

## Features

- Register accounts with validated usernames and BCrypt-hashed passwords.
- Authenticate with username and password and issue a short-lived signed JWT plus a refresh token.
- Rotate refresh tokens on use; only a SHA-256 digest is stored in the database.
- Revoke a refresh token at logout and expose the authenticated user's profile.
- Keep the API stateless and protect endpoints with a Spring Security JWT filter.
- Assign the `ROLE_USER` role automatically to new accounts.

## Configure and run

Install Java 21 and MySQL, then create a database named `authservice` (or set `DB_URL` to an existing database). Set these environment variables before starting the app:

```sh
export DB_URL='jdbc:mysql://localhost:3306/authservice?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC'
export DB_USERNAME='root'
export DB_PASSWORD='your-local-mysql-password'
export JWT_SECRET_BASE64="$(openssl rand -base64 32)"
```

The JWT secret must be Base64 and decode to at least 32 bytes. Keep it private and stable across restarts. The app defaults to port `9898`, access tokens live for 15 minutes, and refresh tokens live for 7 days. Override these with `SERVER_PORT`, `JWT_ACCESS_TTL`, and `JWT_REFRESH_TTL` as needed.

From this directory, run:

```sh
./gradlew :app:bootRun
```

The default schema mode is `update` for local development. Set `JPA_DDL_AUTO=validate` after preparing the schema with migrations in environments where Hibernate should not manage schema changes.

## API

All endpoints use the `/auth/v1` base path. JSON request and response fields use camelCase.

| Method | Path | Authentication | Purpose |
| --- | --- | --- | --- |
| `POST` | `/auth/v1/signup` | Public | Create a user and return access and refresh tokens |
| `POST` | `/auth/v1/login` | Public | Verify credentials and return tokens |
| `POST` | `/auth/v1/refresh` | Public | Rotate a refresh token and issue a new access token |
| `DELETE` | `/auth/v1/logout` | Bearer access token | Revoke the supplied refresh token for the signed-in user |
| `GET` | `/auth/v1/me` | Bearer access token | Return the signed-in user's id, username, and roles |

Example signup body:

```json
{"username":"chetan","password":"a-long-local-password"}
```

For protected endpoints, send `Authorization: Bearer <accessToken>`. A refresh request accepts `{"refreshToken":"..."}` and returns a replacement refresh token; the previous token cannot be reused. Logout accepts the same request body and requires the user's current access token.

## Security notes

The sample is intended for learning and local development. It keeps signing secrets and database credentials outside source control. Before production use, add database migrations, rate limiting, account recovery and email verification, stricter deployment configuration, and operational monitoring.
