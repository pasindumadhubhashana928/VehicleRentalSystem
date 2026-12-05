Local API migration pilot (JDK HTTP server, not Spring Boot)
Set LUXE_DB_URL, LUXE_DB_USER, LUXE_DB_PASSWORD using a dedicated local test account.
Place JDBC connector in lib. Run Run_API.bat with JDK 21+ on PATH.
Listens on loopback only, port 8787. HTTP for local testing only.
GET /api/health
POST /api/login: UTF-8 body containing email, newline, password (no final newline).
Returns role and short-lived bearer token. Never put credentials in URL or logs.
GET /api/vehicles, /api/my-rentals, /api/admin/rentals: Authorization: Bearer TOKEN.
Admin endpoint checks role, active account and session expiry.
POST /api/logout: same authorization header.
Limits: read-only business endpoints, 500 rows; in-memory sessions; no TLS;
no distributed throttling beyond existing database login attempt handling.
Swing UI is NOT migrated. Next phase: authenticated write endpoints and replace
all desktop JDBC calls with typed HTTP client, then verified TLS and server-only
database credentials. Never expose this prototype to an external network.
