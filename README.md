# UserManagementService

Spring Boot service for managing AgroConnect user profiles.

## Stack
- Java 17
- Spring Boot 3
- Spring Data MongoDB
- Spring Security (JWT validation)
- Eureka Client (optional in local)

## Run
1. Ensure MongoDB is running on `localhost:27017`.
2. Database/collection used:
   - DB: `AgroRental`
   - Collection: `user_management`
3. Run:

```bash
mvn spring-boot:run
```

## Base URL
- `http://localhost:8082/api/v1/user-management`

## APIs
- `POST /profiles/sync`
- `GET /profiles/me`
- `PUT /profiles/me`
- `GET /profiles/{authUserId}` (ADMIN)
- `GET /profiles` (ADMIN)
- `PATCH /profiles/{authUserId}/status` (ADMIN)
- `DELETE /profiles/{authUserId}` (ADMIN)

