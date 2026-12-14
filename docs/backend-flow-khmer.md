# សេចក្តីពន្យល់ Backend និង JWT Authentication

ឯកសារនេះពន្យល់ពី Backend របស់ **E-commerce Shop Online** ដែលសរសេរដោយ Java Spring Boot តាម code ពិតក្នុង repository នេះ។ គោលបំណងគឺឲ្យអ្នកអាចតាមដាន request មួយៗពី Client ចូល Controller រហូតដល់ Database និងការត្រួតពិនិត្យ JWT។

## 1. បច្ចេកវិទ្យា និងរចនាសម្ព័ន្ធ

- **Spring Boot Web MVC**: ទទួល HTTP request និងបញ្ជូន JSON response។
- **Spring Security**: ការពារ endpoint, authentication និង authorization។
- **Spring Data JPA/Hibernate**: ភ្ជាប់ Java entity ទៅ PostgreSQL។
- **PostgreSQL**: រក្សាទុក users, roles, products, orders និង refresh tokens។
- **JJWT**: បង្កើត និង verify access token ដែលជា JWT។
- **BCrypt PasswordEncoder**: Hash password មុនរក្សាទុកក្នុង Database។

រចនាសម្ព័ន្ធសំខាន់ៗ៖

```text
Client (Flutter/Web)
        |
        v
Controller  -> ទទួល request / validate / បញ្ជូន response
        |
        v
Service     -> business logic
        |
        v
Repository  -> query Database
        |
        v
Entity      -> តារាង Database
```

ផ្នែក Authentication មាន flow បន្ថែម៖

```text
Authorization: Bearer <access-token>
        |
        v
JwtAuthenticationFilter
        |
        v
JwtService verify JWT
        |
        v
Load User ពី Database
        |
        v
SecurityContext
        |
        v
Controller អាចប្រើ @AuthenticationPrincipal
```

## 2. ឯកសារកូដសំខាន់ៗ

| ផ្នែក | ឯកសារ | តួនាទី |
|---|---|---|
| Auth API | `src/main/java/.../controller/AuthController.java` | Endpoint register, login, refresh, logout និង `/me` |
| Auth business logic | `src/main/java/.../service/impl/AuthServiceImpl.java` | ដំណើរការ login និងបង្កើត token |
| JWT | `src/main/java/.../security/JwtService.java` | បង្កើត និង verify access JWT |
| Request filter | `src/main/java/.../security/JwtAuthenticationFilter.java` | អាន Bearer token រាល់ request |
| Security rules | `src/main/java/.../config/SecurityConfig.java` | កំណត់ public, authenticated និង ADMIN endpoint |
| Refresh token | `src/main/java/.../service/impl/RefreshTokenServiceImpl.java` | បង្កើត, validate, revoke និង hash refresh token |
| Refresh entity | `src/main/java/.../entity/RefreshToken.java` | តារាង `refresh_tokens` |
| User | `src/main/java/.../entity/User.java` | ព័ត៌មាន user និង roles |
| Configuration | `src/main/resources/application.properties` | កំណត់អាយុ token និង JWT issuer |

`...` ក្នុងតារាងមានន័យថា package:
`com/ecomerceshopeonline/ecomercewepapp/`.

## 3. Request ចូល Spring Boot ដំណើរការយ៉ាងដូចម្តេច?

### ជំហានទី 1: Client ផ្ញើ HTTP request

ឧទាហរណ៍ ទៅយកព័ត៌មានអ្នកប្រើប្រាស់បច្ចុប្បន្ន៖

```http
GET /api/v1/auth/me
Authorization: Bearer eyJ...
```

### ជំហានទី 2: `JwtAuthenticationFilter` ដំណើរការមុន Controller

`JwtAuthenticationFilter` ជា `OncePerRequestFilter` ដូច្នេះវាដំណើរការម្តងក្នុងមួយ request។

1. អាន header `Authorization`។
2. ពិនិត្យថាចាប់ផ្តើមដោយ `Bearer ` ឬអត់។
3. ដក token ចេញពី header។
4. ប្រើ `JwtService.extractIdentity(token)` ដើម្បី verify signature, issuer និង expiration។
5. យក `userId` និង email ពី token។
6. Load user ថ្មីពី Database តាម user id។
7. ពិនិត្យ user នៅ enabled និង email ដូច email ដែល token ចេញឲ្យ។
8. ដាក់ `UsernamePasswordAuthenticationToken` ទៅ `SecurityContext`។

ចំណុចសំខាន់៖ system **មិនទុកចិត្ត roles ក្នុង token តែប៉ុណ្ណោះទេ**។ វា load user ពី Database រាល់ request។ ដូច្នេះ បើ admin ត្រូវបានបិទ ឬ role ត្រូវបានផ្លាស់ប្តូរ វាមានប្រសិទ្ធភាពភ្លាមៗ។

### ជំហានទី 3: `SecurityConfig` សម្រេចសិទ្ធិ

- Endpoint login/register/refresh មួយចំនួនជា public។
- `/api/v1/admin/**` ត្រូវការ `ROLE_ADMIN`។
- Endpoint ផ្សេងទៀតភាគច្រើនត្រូវការ user ដែលបាន login។
- បើគ្មាន authentication នឹងបាន `401 Unauthorized`។
- បើ login ហើយ ប៉ុន្តែមិនមែន Admin នឹងបាន `403 Forbidden` សម្រាប់ admin endpoint។

### ជំហានទី 4: Controller ដំណើរការ

បន្ទាប់ពីឆ្លង Security អាចប្រើ៖

```java
@AuthenticationPrincipal CustomUserDetails principal
```

ដើម្បីយក id របស់ user ដែលបាន login ហើយបញ្ជូនទៅ Service។

## 4. Register Customer Flow

Endpoint:

```http
POST /api/v1/auth/register
Content-Type: application/json
```

Body៖

```json
{
  "fullName": "Dara",
  "email": "dara@example.com",
  "password": "Secret123"
}
```

Flow ក្នុង `AuthServiceImpl.register()`៖

1. Normalize email ដើម្បីកុំឲ្យ email ដូចគ្នាមានច្រើនទម្រង់។
2. ពិនិត្យ email មានរួចឬនៅ។
3. យក role `ROLE_CUSTOMER` ពី Database។
4. បង្កើត `User` ថ្មី។
5. Hash password ដោយ `PasswordEncoder`។ Password ដើមមិនត្រូវបានរក្សាទុក។
6. កំណត់ `provider = LOCAL`, `enabled = true`, `emailVerified = false`។
7. បន្ថែម role customer និង save ទៅ Database។
8. បង្កើត OTP ហើយផ្ញើទៅ email។

បន្ទាប់មក user ត្រូវ verify email៖

```http
POST /api/v1/auth/verify-email
```

មុនពេល email verified, login នឹងត្រូវបានបដិសេធដោយ status `403`។

## 5. Login Flow សម្រាប់ Customer និង Admin

Endpoint:

```http
POST /api/v1/auth/login
```

Body៖

```json
{
  "email": "dara@example.com",
  "password": "Secret123"
}
```

Flow៖

1. `AuthController.login()` ទទួល `LoginRequest`។
2. `@Valid` ពិនិត្យ email និង password មិនទទេ និង email ត្រឹមត្រូវ។
3. `AuthServiceImpl.login()` normalize email។
4. `AuthenticationManager` ពិនិត្យ password ដែល user ផ្ញើជាមួយ BCrypt hash។
5. ពិនិត្យ `emailVerified`។
6. `issueTokensFor(user)` បង្កើត access token និង refresh token។
7. ផ្ញើ `AuthResponse` ទៅ Client។

Response មានរូបរាងប្រហែល៖

```json
{
  "success": true,
  "data": {
    "accessToken": "<JWT>",
    "refreshToken": "<opaque-random-token>",
    "tokenType": "Bearer",
    "expiresIn": 900,
    "user": {
      "roles": ["ROLE_CUSTOMER"]
    }
  }
}
```

`expiresIn` គិតជា seconds។ តម្លៃបច្ចុប្បន្ន៖ access token 900 seconds = **15 នាទី**។

### Customer និង Admin ខុសគ្នាយ៉ាងដូចម្តេច?

ក្នុង `RoleName` មាន៖

- `ROLE_CUSTOMER`: អ្នកទិញទំនិញ និងប្រើ customer features។
- `ROLE_ADMIN`: អ្នកគ្រប់គ្រង products, orders, customers និងទិន្នន័យ admin។

User ទាំងពីរប្រើ login endpoint ដូចគ្នា។ ភាពខុសគ្នាគឺ roles ដែលមាននៅក្នុង user និង rule ក្នុង `SecurityConfig`។ `/api/v1/admin/**` មាន `.hasRole("ADMIN")` ដូច្នេះ customer មិនអាចចូលបាន ទោះបីមាន access token ត្រឹមត្រូវក៏ដោយ។

Admin ដែល seeded ពី config គួរតែប្រើ password តាម environment variable។ កុំដាក់ password ពិត ឬ secret ទៅក្នុង Git។

## 6. Access Token គឺជាអ្វី?

Access token គឺជា JWT មានអាយុខ្លី។ ក្នុង `JwtService.generateAccessToken()` វាមានព័ត៌មានសំខាន់ៗ៖

- `sub`: user id
- `email`: email នៅពេល token ត្រូវបានចេញ
- `roles`: authorities របស់ user
- `iss`: issuer
- `iat`: ពេលចេញ
- `exp`: ពេលផុតកំណត់

JWT ត្រូវបាន sign ដោយ HS256 និង `app.jwt.secret`។ Secret ត្រូវមានយ៉ាងតិច 32 bytes។

ការប្រើប្រាស់៖

```http
Authorization: Bearer <accessToken>
```

Access token មិនមែនជាកន្លែងរក្សាទុក password ហើយ client មិនគួរបកស្រាយថា claims ជាការពិតចុងក្រោយទេ។ Server នៅតែ reload user ពី Database រាល់ request។

ពេល access token ផុតកំណត់៖

- កុំបន្តប្រើវា។
- ប្រើ refresh token ទៅកាន់ `/api/v1/auth/refresh`។
- ទទួល access token ថ្មី។
- Retry request ដើមដោយ token ថ្មី។

## 7. Refresh Token គឺជាអ្វី?

Refresh token ជា random opaque string មិនមែន JWT។ ក្នុង `RefreshTokenServiceImpl`៖

1. បង្កើត random 32 bytes ដោយ `SecureRandom`។
2. Encode ជា Base64 URL-safe។
3. Hash ដោយ SHA-256។
4. រក្សាទុកតែ hash ក្នុងតារាង `refresh_tokens`។
5. ផ្ញើ raw token ទៅ Client តែម្តង។

ដូច្នេះ Database មិនមាន raw refresh token ទេ។ បើ Database ត្រូវបានអាន ក៏មិនអាចយក hash ទៅប្រើជំនួស raw token បានងាយទេ។

Refresh token បច្ចុប្បន្នមានអាយុ **7 ថ្ងៃ** តាម `app.jwt.refresh-token-expiration=604800000` milliseconds។

## 8. Refresh Flow និង Token Rotation

ពេល access token ផុតកំណត់ Client ផ្ញើ៖

```http
POST /api/v1/auth/refresh
Content-Type: application/json
```

```json
{
  "refreshToken": "<old-refresh-token>"
}
```

Server ដំណើរការ៖

1. Hash raw token ដែលបានផ្ញើ។
2. ស្វែងរក hash ក្នុង `refresh_tokens`។
3. ពិនិត្យ `revoked = false` និង `expiresAt` មិនទាន់ផុត។
4. ពិនិត្យ user នៅ enabled។
5. **Revoke token ចាស់ភ្លាមៗ**។
6. បង្កើត access token ថ្មី និង refresh token ថ្មី។
7. ផ្ញើ pair ថ្មីទៅ Client។

នេះហៅថា **refresh token rotation**។ Token ចាស់មិនអាចប្រើ refresh ម្តងទៀតបានទេ។ បើអ្នកវាយប្រហារលួច token ហើយ token នោះត្រូវបានប្រើរួច វានឹងបរាជ័យនៅការប្រើបន្ទាប់។

> ចំណាំ៖ Client ត្រូវ replace refresh token ចាស់ដោយ token ថ្មីរាល់ពេល refresh។ កុំរក្សាទុក token ចាស់បន្ត។

## 9. Logout និង Logout All

Logout ឧបករណ៍មួយ៖

```http
POST /api/v1/auth/logout
```

ផ្ញើ refresh token របស់ឧបករណ៍នោះ។ Server revoke វា។ Access token ដែលនៅសល់អាចផុតតាម expiration របស់វា ប៉ុន្តែវាមានអាយុខ្លីត្រឹម 15 នាទី។

Logout គ្រប់ឧបករណ៍៖

```http
POST /api/v1/auth/logout-all
Authorization: Bearer <accessToken>
```

Server revoke refresh tokens ទាំងអស់របស់ user។ វាមានប្រយោជន៍ពេលប្តូរ password ឬសង្ស័យថាមានអ្នកផ្សេងចូល account។

`reset-password()` និង `change-password()` ក៏ revoke refresh tokens ទាំងអស់ដែរ។

## 10. Endpoint ដែលគួរដឹង

| Endpoint | ត្រូវការ token? | អត្ថន័យ |
|---|---:|---|
| `POST /api/v1/auth/register` | ទេ | បង្កើត customer |
| `POST /api/v1/auth/login` | ទេ | login និងទទួល token pair |
| `POST /api/v1/auth/verify-email` | ទេ | បញ្ជាក់ email ដោយ OTP |
| `POST /api/v1/auth/refresh` | refresh token ក្នុង body | ប្តូរ token pair |
| `POST /api/v1/auth/logout` | refresh token ក្នុង body | revoke session មួយ |
| `GET /api/v1/auth/me` | access token | យក user បច្ចុប្បន្ន |
| `POST /api/v1/auth/logout-all` | access token | revoke sessions ទាំងអស់ |
| `/api/v1/admin/**` | access token + `ROLE_ADMIN` | Admin APIs |

## 11. ឧទាហរណ៍ Client flow ងាយៗ

```text
1. User login
2. Save accessToken និង refreshToken ក្នុង secure storage
3. Request API ដោយ Authorization: Bearer accessToken
4. បើ response = 401:
      POST /auth/refresh ជាមួយ refreshToken
5. Save pair ថ្មី
6. Retry request ដើមម្តង
7. បើ refresh បរាជ័យ:
      clear tokens និងបញ្ជូន user ទៅ login screen
```

កុំ retry refresh ជារង្វង់គ្មានទីបញ្ចប់។ បើ refresh token invalid, expired ឬ revoked ត្រូវ logout local។

## 12. ការកំណត់សុវត្ថិភាពសំខាន់ៗ

1. កំណត់ `JWT_SECRET` ខ្លាំង និងខុសគ្នាតាម environment។
2. កុំ commit database password, OAuth secret, mail password ឬ JWT secret។
3. ប្រើ HTTPS នៅ production។
4. រក្សាទុក token ក្នុង secure storage របស់ mobile; សម្រាប់ web ពិចារណា HttpOnly/Secure cookie តាម architecture។
5. កុំ log access token ឬ refresh token។
6. កុំដាក់ព័ត៌មានសម្ងាត់ក្នុង JWT claims ព្រោះ JWT payload អាច decode បាន; signature មានតួនាទីការពារការកែប្រែ មិនមែន encryption។
7. ពិនិត្យ CORS ឲ្យមានតែ origin ដែលត្រូវការ មុនដាក់ production។
8. បើប្តូរ role ឬបិទ user តម្រង filter នឹង load user ថ្មីពី Database ដូច្នេះសិទ្ធិថ្មីមានប្រសិទ្ធភាពភ្លាមៗ។

## 13. សង្ខេបខ្លី

- **Login**: password ត្រូវបាន verify → server ចេញ access token 15 នាទី និង refresh token 7 ថ្ងៃ។
- **Access token**: ផ្ញើជាមួយ `Authorization: Bearer ...` រាល់ API ដែលការពារ។
- **Refresh token**: ប្រើតែទៅ `/auth/refresh` ដើម្បីទទួល pair ថ្មី; token ចាស់ត្រូវបាន revoke។
- **Customer/Admin**: ដូចគ្នានៅ login ប៉ុន្តែសិទ្ធិខុសគ្នាតាម roles; `/admin/**` ត្រូវការ `ROLE_ADMIN`។
- **Logout**: revoke refresh token; logout-all/password change revoke sessions ទាំងអស់។

## 14. Test ដែលបញ្ជាក់ flow

`AuthFlowIntegrationTest` បញ្ជាក់ flow ពេញលេញ៖

```text
register -> verify email -> login -> protected endpoint
         -> refresh -> old refresh token cannot be reused -> logout
```

នេះជាវិធីល្អសម្រាប់យល់ថា implementation ពិតដំណើរការយ៉ាងដូចម្តេច និងការពារ regression នៅពេលកែ code។

## 15. អត្ថន័យរបស់ Layer នីមួយៗ

### 15.1 Controller

Controller ជាច្រកចូលរបស់ HTTP API។ វាមិនគួរដាក់ business logic ច្រើនទេ។ ការងារសំខាន់ៗរបស់វាគឺ៖

1. កំណត់ URL ដោយ `@RequestMapping`, `@GetMapping`, `@PostMapping` ជាដើម។
2. ទទួល body ដោយ `@RequestBody`។
3. ទទួល path parameter ដោយ `@PathVariable` និង query ដោយ `@RequestParam`។
4. Validate request ដោយ `@Valid`។
5. បញ្ជូនការងារទៅ Service។
6. បញ្ចេញ `ApiResponse` ជា JSON។

ឧទាហរណ៍ `ProductController`៖

```java
@GetMapping
public ApiResponse<PageResponse<ProductResponse>> browse(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) Long categoryId,
        Pageable pageable) {
    return ApiResponse.ok(
            productService.browse(search, categoryId, minPrice, maxPrice, pageable));
}
```

ន័យគឺ Controller មិនស្វែងរក product ដោយខ្លួនឯងទេ។ វាបញ្ជូន parameters ទៅ `ProductService` ហើយប្រគល់ result ទៅ Client។

### 15.2 Service

Service ជាកន្លែង business rule។ ឧទាហរណ៍៖

- `AuthServiceImpl`: verify password និង issue tokens។
- `ProductServiceImpl`: ពិនិត្យ SKU មិនស្ទួន, category មានពិត និង product enabled។
- Order service: គណនា subtotal, delivery fee, discount និង total។
- Refresh token service: validate និង revoke session។

`@Transactional` មានន័យថា operation ទាំងមូលត្រូវធ្វើជាប្រតិបត្តិការតែមួយ។ បើមាន error កណ្តាលផ្លូវ ការកែប្រែ Database ដែលពាក់ព័ន្ធអាច rollback បាន។

`@Transactional(readOnly = true)` ប្រើសម្រាប់ការអាន ដើម្បីបង្ហាញថា operation នោះមិនគួរកែប្រែ Database។

### 15.3 Repository

Repository ជាផ្នែកដែលនិយាយជាមួយ Database។ Service គួរប្រើ Repository ជំនួសការសរសេរ SQL នៅក្នុង Controller។ ឧទាហរណ៍ query អាចស្វែងរក user តាម email ឬ refresh token តាម hash។

### 15.4 Entity និង DTO

- **Entity**: តំណាងឲ្យ table ដូចជា `User`, `Product`, `Order`, `RefreshToken`។
- **Request DTO**: ទិន្នន័យដែល Client ផ្ញើចូល ដូចជា `LoginRequest`។
- **Response DTO**: ទិន្នន័យដែល Server បញ្ជូនចេញ ដូចជា `AuthResponse` និង `ProductResponse`។

ការប្រើ DTO ជួយកុំឲ្យបញ្ចេញ field ខាងក្នុង Entity ដោយចៃដន្យ ដូចជា password hash ឬ internal database fields។

## 16. API Response និង Error Response

### 16.1 Success response

`ApiResponse` មាន field សំខាន់ៗ៖

```json
{
  "success": true,
  "message": null,
  "data": {}
}
```

សម្រាប់ endpoint ដែលមានតែសារ៖

```json
{
  "success": true,
  "message": "Signed out.",
  "data": null
}
```

### 16.2 Error response

`GlobalExceptionHandler` បំលែង exception ទៅ response ដែលមាន format ស្របគ្នា៖

```json
{
  "success": false,
  "status": 400,
  "error": "Validation Failed",
  "message": "One or more fields are invalid",
  "path": "/api/v1/auth/login",
  "timestamp": "2026-11-05T09:00:00",
  "fieldErrors": {
    "email": "Email must be a valid address"
  }
}
```

ប្រភេទ status ដែលគួរយល់៖

| Status | អត្ថន័យ | ឧទាហរណ៍ |
|---:|---|---|
| `400` | Request មិនត្រឹមត្រូវ | password ខ្លី ឬ minPrice ធំជាង maxPrice |
| `401` | មិនទាន់ login ឬ token មិនត្រឹមត្រូវ | access token ផុតកំណត់ |
| `403` | login ហើយ ប៉ុន្តែមិនមានសិទ្ធិ | Customer ចូល `/api/v1/admin/**` |
| `404` | Resource មិនមាន | product ឬ order មិនរកឃើញ |
| `409` | ទិន្នន័យស្ទួន/ប៉ះទង្គិច | email ឬ SKU មានរួច |
| `500` | កំហុសខាង Server | Database ឬ configuration មានបញ្ហា |

### 16.3 តើ Client គួរដោះស្រាយ error ដូចម្តេច?

1. `400`: បង្ហាញ error នៅជិត input field។
2. `401`: សាក refresh តែម្តង ប្រសិនបើ refresh បរាជ័យ clear session។
3. `403`: បង្ហាញថា user មិនមានសិទ្ធិ។
4. `404`: បង្ហាញថា data មិនមាន ឬត្រូវបានលុប។
5. `409`: បង្ហាញ conflict ដូចជា email/SKU ស្ទួន។
6. `500`: បង្ហាញសារទូទៅ ហើយកុំបង្ហាញ stack trace ទៅ user។

## 17. Product និង Catalog Flow

### 17.1 អ្នកទិញមើល product

```text
GET /api/v1/products?search=phone&categoryId=2&page=0&size=20
        |
        v
ProductController.browse()
        |
        v
ProductServiceImpl.browse()
        |
        v
ProductRepository.browse(...)
        |
        v
PageResponse<ProductResponse>
```

Endpoint catalog ជា public ដូច្នេះអ្នកមិនទាន់ login ក៏អាចមើល products បាន។ ប្រសិនបើមាន access token Service អាចបន្ថែម `liked=true/false` តាម user បច្ចុប្បន្ន។ ប្រសិនបើ product ត្រូវបាន disabled វាត្រូវបានបង្ហាញដូចជា `404` សម្រាប់ storefront មិនមែន `403` ទេ។

### 17.2 Admin បង្កើត product

```text
POST /api/v1/admin/products
Authorization: Bearer <admin-access-token>
        |
        v
SecurityConfig ពិនិត្យ ROLE_ADMIN
        |
        v
AdminProductController
        |
        v
ProductServiceImpl.create()
        |
        v
Validate SKU/category/variants -> save Product
```

មុន save service ពិនិត្យ៖

- SKU មិនស្ទួន។
- ឈ្មោះមិនស្ទួន។
- Category មានពិត។
- Variant option និង variant SKU ត្រឹមត្រូវ។
- Product និង variant ត្រូវបាន map ទៅ response។

## 18. Cart, Checkout និង Order Flow

Flow ទូទៅរបស់ customer៖

```text
មើល Product
   -> POST /api/v1/cart/items
   -> PUT /api/v1/cart/items/{itemId}
   -> POST /api/v1/orders/checkout
   -> POST /api/v1/payments/orders/{orderId}
   -> GET /api/v1/orders/{id}
```

រាល់ endpoint cart និង checkout ត្រូវការ authentication ព្រោះ data ជារបស់ user ម្នាក់ៗ។ Server មិនគួរទុកចិត្ត total price ដែល Client ផ្ញើទេ។ Service ត្រូវអាន product price/stock ពី Database ហើយគណនាឡើងវិញ៖

```text
subtotal = sum(product price × quantity)
total = subtotal + delivery fee - discount
```

នៅពេល checkout `Order` រក្សាទុក shipping address និង delivery method ជា snapshot។ ដូច្នេះ បើ user កែ address នៅពេលក្រោយ order ចាស់នៅតែមានប្រវត្តិដើមត្រឹមត្រូវ។

Admin អាចគ្រប់គ្រង order តាម៖

- `GET /api/v1/admin/orders`
- `GET /api/v1/admin/orders/{id}`
- `PATCH /api/v1/admin/orders/{id}/status`
- `PUT /api/v1/admin/orders/{id}/shipment`

Customer អាចមើល order របស់ខ្លួន និង cancel តាម business rule។ Service ត្រូវពិនិត្យ ownership ដើម្បីកុំឲ្យ customer ម្នាក់មើល order របស់ customer ម្នាក់ទៀត។

## 19. OAuth2 Google/Facebook Flow

Local login ប្រើ email/password។ OAuth2 login ប្រើ provider ដូចជា Google ឬ Facebook៖

```text
Client ចាប់ផ្តើម OAuth2
        -> Provider login
        -> Provider callback ទៅ Spring Security
        -> CustomOAuth2UserService/CustomOidcUserService
        -> Create ឬ update local User
        -> OAuth2LoginSuccessHandler
        -> issue access + refresh token
        -> redirect ទៅ frontend callback
```

`OAuth2LoginSuccessHandler` ធ្វើដូចនេះ៖

1. អាន email ពី provider។
2. ស្វែងរក local user។
3. បើ user ថ្មី ត្រូវបាន provision ជា `ROLE_CUSTOMER`។
4. បើ email មិនទាន់ verify វាមិនផ្តល់ token ទេ ប៉ុន្តែផ្ញើ OTP ទៅ verification page។
5. បើ verified វាបង្កើត token pair ដូច local login។

Admin មិនគួរត្រូវបានផ្តល់ role តាម email ពី Client ឬ provider ទេ។ Role admin ត្រូវគ្រប់គ្រងនៅ Database/seed configuration ដោយ server។

## 20. Flutter Client ភ្ជាប់ជាមួយ Backend

ក្នុង `mobile/lib/services/api_client.dart` Client ប្រើ Dio និង `FlutterSecureStorage`៖

### Request ធម្មតា

1. `AuthInterceptor.onRequest()` អាន access token ពី secure storage។
2. បន្ថែម header `Authorization: Bearer <token>`។
3. បញ្ជូន request ទៅ Backend។

### ពេលបាន `401`

1. Interceptor អាន refresh token។
2. ផ្ញើ `POST /api/v1/auth/refresh` ដោយមិនដាក់ access token ចាស់។
3. រក្សាទុក access token និង refresh token ថ្មី។
4. Retry request ដើម។
5. បើ refresh បរាជ័យ វាលុប tokens ហើយ user ត្រូវ login ម្តងទៀត។

សម្រាប់ request មាន `FormData` ត្រូវ clone body មុន retry ព្រោះ multipart body អាចប្រើបានតែម្តង។

> ក្នុង production គួរបិទ ឬកាត់បន្ថយ `LogInterceptor` ដែល log request/response body ព្រោះ body អាចមានព័ត៌មានផ្ទាល់ខ្លួន ឬ token។

## 21. Database Tables ដែលពាក់ព័ន្ធ Authentication

### `users`

រក្សាទុក id, name, email, password hash, provider, email verification និង enabled status។

### `roles`

រក្សាទុក `ROLE_CUSTOMER` និង `ROLE_ADMIN`។

### `user_roles`

ជាតារាងភ្ជាប់ many-to-many រវាង users និង roles។

### `refresh_tokens`

រក្សាទុក៖

- user id
- token hash
- expires at
- revoked
- created at
- revoked at

Relationship សង្ខេប៖

```text
User 1 ---- * RefreshToken
User * ---- * Role
User 1 ---- * Order
Product 1 ---- * ProductVariant
```

`RefreshToken` ប្រើ `ManyToOne` ទៅ User។ ពេល user ត្រូវលុប ឬ logout all service អាច revoke tokens ទាក់ទងនឹង user នោះ។

## 22. Configuration សំខាន់ៗ

ក្នុង `application.properties`៖

```properties
app.jwt.access-token-expiration=900000
app.jwt.refresh-token-expiration=604800000
app.jwt.issuer=ecomercewepapp
```

ការបំលែង unit៖

- `900000` milliseconds = 15 នាទី។
- `604800000` milliseconds = 7 ថ្ងៃ។

Environment values គួរត្រូវប្រើនៅ server៖

```powershell
$env:JWT_SECRET="random-secret-at-least-32-bytes"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your-password"
$env:ADMIN_EMAIL="admin@example.com"
$env:ADMIN_PASSWORD="strong-admin-password"
```

កុំបញ្ចូលតម្លៃពិតទាំងនេះក្នុង Git ឬផ្ញើទៅ chat/log។

`DataSeeder` ដំណើរការពេល application start៖

1. បង្កើត roles បើមិនទាន់មាន។
2. បង្កើត default admin បើ email មិនទាន់មាន។
3. Hash admin password មុន save។
4. អាច run ម្តងហើយម្តងទៀតដោយមិនបង្កើត duplicate។

## 23. របៀបសាកល្បង API ដោយខ្លួនឯង

### Login

```powershell
curl.exe -X POST http://localhost:8080/api/v1/auth/login `
  -H "Content-Type: application/json" `
  -d '{\"email\":\"admin@example.com\",\"password\":\"your-password\"}'
```

យក `accessToken` ពី response ហើយដាក់ក្នុង request៖

```powershell
curl.exe http://localhost:8080/api/v1/auth/me `
  -H "Authorization: Bearer <access-token>"
```

### Admin endpoint

```powershell
curl.exe http://localhost:8080/api/v1/admin/dashboard `
  -H "Authorization: Bearer <admin-access-token>"
```

បើប្រើ customer token នឹងបាន `403`។ បើ token ផុតកំណត់ ឬបាត់ header នឹងបាន `401`។

### Refresh

```powershell
curl.exe -X POST http://localhost:8080/api/v1/auth/refresh `
  -H "Content-Type: application/json" `
  -d '{\"refreshToken\":\"<refresh-token>\"}'
```

ត្រូវរក្សាទុក refresh token ថ្មីក្នុង response។ កុំយក refresh token ចាស់ទៅប្រើម្ដងទៀត។

## 24. បញ្ហាដែលជួបញឹកញាប់ និងវិធីដោះស្រាយ

| បញ្ហា | មូលហេតុ | ដំណោះស្រាយ |
|---|---|---|
| Login បាន `403` | Email មិនទាន់ verify | ប្រើ verify-email ជាមួយ OTP |
| API បាន `401` | Access token ខុស/ផុតកំណត់ | Refresh ឬ login ម្តងទៀត |
| Admin API បាន `403` | User មានតែ ROLE_CUSTOMER | ប្រើ admin user ដែលមាន ROLE_ADMIN |
| Refresh បាន `401` | Token ចាស់ត្រូវបាន rotate/revoke | ប្រើ refresh token ថ្មីចុងក្រោយ |
| Refresh បាន `403` | Account ត្រូវបាន disabled | Admin ត្រូវបើក account ឬ login user ផ្សេង |
| User មិនឃើញ product | Product `enabled=false` | Admin បើក status product |
| Email ស្ទួន | User មាន email នោះរួច | ប្រើ email ផ្សេង ឬ reset password |
| Database connection error | PostgreSQL មិនដំណើរការ ឬ config ខុស | ពិនិត្យ URL, username, password និង database |
| JWT secret error | Secret ខ្លីជាង 32 bytes | កំណត់ `JWT_SECRET` យ៉ាងតិច 32 bytes |

## 25. Checklist មុន Deploy Production

- [ ] ផ្លាស់ប្តូរ `JWT_SECRET` ទៅ random secret ខ្លាំង។
- [ ] ផ្លាស់ប្តូរ admin password និងកុំប្រើ default credential។
- [ ] ប្រើ HTTPS។
- [ ] កំណត់ CORS ជា domains ពិត មិនប្រើ wildcard។
- [ ] ដាក់ database password, OAuth secret និង mail password ជា environment variables។
- [ ] ប្តូរ Hibernate `ddl-auto` ពី `update` ទៅ migration/validate តាម production policy។
- [ ] បិទ verbose SQL និង response logging។
- [ ] ពិនិត្យថា refresh token មិនត្រូវបាន log ឬបញ្ជូនតាម URL។
- [ ] ដាក់ rate limit សម្រាប់ login, OTP និង refresh endpoint។
- [ ] រក្សាទុក backup និងពិនិត្យ restore procedure។
- [ ] Run integration tests មុន deploy។

## 26. សេចក្តីសង្ខេបជារូបភាព

```text
REGISTER
  -> Save CUSTOMER + BCrypt password
  -> Send OTP
  -> Verify email

LOGIN
  -> AuthenticationManager checks password
  -> Check emailVerified
  -> Issue Access JWT (15 minutes)
  -> Issue Refresh Token (7 days)

NORMAL API
  -> Send Bearer Access JWT
  -> Filter verifies JWT
  -> Load current user from Database
  -> Check authentication/role
  -> Controller -> Service -> Repository

ACCESS TOKEN EXPIRED
  -> Send Refresh Token
  -> Validate hash, expiry and revoked flag
  -> Revoke old refresh token
  -> Issue new access + refresh pair
  -> Retry original request once

LOGOUT
  -> Revoke refresh token
  -> Clear tokens on Client
```

## 27. អាន Flow តាម Code ពិត៖ របៀបចាប់ផ្តើមសិក្សា

ពេលចង់យល់ feature មួយ កុំចាប់ផ្តើមអានគ្រប់ file ទាំងអស់។ អានតាមលំដាប់នេះ៖

```text
1. រក Controller និង URL
2. អាន Request DTO
3. តាម method ទៅ Service interface
4. អាន Service implementation
5. រក Repository ដែល Service ហៅ
6. ពិនិត្យ Entity និង relationship
7. អាន Response DTO
8. ពិនិត្យ Integration Test
```

ឧទាហរណ៍សម្រាប់ login៖

```text
AuthController.login()
    -> AuthService.login()
    -> AuthenticationManager.authenticate()
    -> UserRepository.findByEmail()
    -> issueTokensFor()
        -> JwtService.generateAccessToken()
        -> RefreshTokenService.issue()
    -> AuthResponse
```

នេះជាវិធីតាមដាន code ដោយមិនច្រឡំថា class ណាធ្វើការងារអ្វី។

## 28. Flow ពេញលេញទី១៖ Register Customer ជាជំហានៗ

### ជំហាន 1: Client បង្កើត request

Client ផ្ញើ JSON ទៅ `POST /api/v1/auth/register`៖

```json
{
  "fullName": "Dara",
  "email": "DARA@example.com",
  "password": "Secret123"
}
```

### ជំហាន 2: Spring រក Controller

Spring រក `AuthController` ព្រោះ class មាន៖

```java
@RequestMapping("/api/v1/auth")
```

ហើយ method មាន៖

```java
@PostMapping("/register")
public ApiResponse<Void> register(@Valid @RequestBody RegisterRequest request)
```

ន័យ៖

- `@RequestBody`: បម្លែង JSON ទៅជា `RegisterRequest`។
- `@Valid`: រត់ validation annotations នៅក្នុង DTO។
- `ApiResponse<Void>`: endpoint នេះមិនត្រឡប់ user data ទេ ត្រឡប់តែ message។

### ជំហាន 3: Validate request

បើ email ទទេ ឬ password មិនត្រឹមត្រូវ Spring មិនទាន់ចូល Service ទេ។ វាបញ្ជូន `400 Bad Request` និង `fieldErrors` ទៅ Client។

នេះល្អព្រោះ business logic មិនត្រូវដំណើរការជាមួយ input ដែលខុស។

### ជំហាន 4: Controller ហៅ Service

```java
authService.register(request);
```

Controller មិន encode password និងមិន save user ដោយខ្លួនឯងទេ។ ការងារទាំងនេះជាការងាររបស់ Service។

### ជំហាន 5: Normalize email

```java
String email = normalizeEmail(request.email());
```

ឧទាហរណ៍ `DARA@example.com` ត្រូវបានបម្លែងទៅ `dara@example.com`។ វាជួយការពារ account duplicate ដោយសារតែអក្សរធំ/តូច។

### ជំហាន 6: ពិនិត្យ email ស្ទួន

```java
if (userRepository.existsByEmail(email)) {
    throw new ConflictException("An account with that email already exists");
}
```

បើមានរួច៖

```text
Service throws ConflictException
    -> GlobalExceptionHandler
    -> HTTP 409
```

### ជំហាន 7: រក role customer

```java
Role customerRole = roleRepository.findByName(RoleName.ROLE_CUSTOMER)
```

Role មិនគួរទទួលពី Client ទេ។ Client មិនអាចផ្ញើ `"role": "ADMIN"` ដើម្បីក្លាយជា admin បានទេ។ Server ជាអ្នកកំណត់ role customer សម្រាប់ registration ធម្មតា។

### ជំហាន 8: បង្កើត User និង hash password

```java
User user = User.builder()
        .fullName(request.fullName().trim())
        .email(email)
        .password(passwordEncoder.encode(request.password()))
        .provider(AuthProvider.LOCAL)
        .emailVerified(false)
        .enabled(true)
        .build();
```

Database រក្សាទុក BCrypt hash មិនមែន `Secret123` ទេ៖

```text
Client password: Secret123
Database value: $2a$... (BCrypt hash)
```

### ជំហាន 9: បន្ថែម role និង save

```java
user.addRole(customerRole);
userRepository.save(user);
```

ពេលនេះមាន record ក្នុង `users` និង relationship ក្នុង `user_roles`។

### ជំហាន 10: បង្កើត និងផ្ញើ OTP

```java
verificationCodeService.issueAndSend(
        user, VerificationPurpose.EMAIL_VERIFICATION);
```

User នៅតែ `emailVerified=false` រហូតដល់បញ្ចូល code ត្រឹមត្រូវ។

### ជំហាន 11: Response ទៅ Client

```json
{
  "success": true,
  "message": "Account created. Check your email for the 6-digit verification code."
}
```

នៅដំណាក់កាលនេះ **មិនទាន់មាន access token** ទេ។

## 29. Flow ពេញលេញទី២៖ Verify Email

### Request

```http
POST /api/v1/auth/verify-email
Content-Type: application/json
```

```json
{
  "email": "dara@example.com",
  "code": "123456"
}
```

### លំដាប់កូដ

```text
AuthController.verifyEmail()
    -> AuthServiceImpl.verifyEmail()
    -> requireUser(email)
    -> verificationCodeService.consume(...)
    -> user.setEmailVerified(true)
    -> userRepository.save(user)
    -> sendWelcome(...)
```

បើ code ខុស ឬផុតកំណត់ Service throws exception ហើយ user នៅតែ unverified។ បើជោគជ័យ៖

```java
user.setEmailVerified(true);
userRepository.save(user);
```

Response៖

```json
{
  "success": true,
  "message": "Email verified. You can now sign in."
}
```

## 30. Flow ពេញលេញទី៣៖ Login និងការបង្កើត Token

### ជំហាន 1: Client ផ្ញើ credentials

```http
POST /api/v1/auth/login
Content-Type: application/json
```

```json
{
  "email": "dara@example.com",
  "password": "Secret123"
}
```

### ជំហាន 2: Spring ឆ្លង public rule

ក្នុង `SecurityConfig` មានការអនុញ្ញាត៖

```java
.requestMatchers(HttpMethod.POST,
        "/api/v1/auth/register",
        "/api/v1/auth/login",
        "/api/v1/auth/refresh")
.permitAll()
```

ដូច្នេះ login អាចចូលបានដោយមិនមាន access token។

### ជំហាន 3: `AuthenticationManager` ពិនិត្យ password

```java
authenticationManager.authenticate(
        new UsernamePasswordAuthenticationToken(email, request.password()));
```

Spring ប្រើ `CustomUserDetailsService.loadUserByUsername(email)` ដើម្បី load user។ បន្ទាប់មក `PasswordEncoder` ប្រៀបធៀប password ថ្មីជាមួយ BCrypt hash។

លទ្ធផល៖

```text
Password ត្រឹមត្រូវ -> បន្ត
Password ខុស -> BadCredentialsException -> HTTP 401
User disabled -> DisabledException -> error response
```

### ជំហាន 4: ពិនិត្យ email verified

```java
if (!user.isEmailVerified()) {
    throw new ApiException(
        "Please verify your email address before signing in",
        HttpStatus.FORBIDDEN);
}
```

នេះជាមូលហេតុដែល account ទើប register មិនអាច login មុន verify email។

### ជំហាន 5: បង្កើត access token

```java
String accessToken = jwtService.generateAccessToken(principal);
```

ក្នុង JWT builder៖

```java
.subject(String.valueOf(principal.getId()))
.claim("email", principal.getUsername())
.claim("roles", ...)
.issuer(properties.jwt().issuer())
.issuedAt(Date.from(now))
.expiration(Date.from(expiry))
.signWith(signingKey())
```

`signWith(signingKey())` បង្កើត signature។ បើអ្នកណាកែ payload ដោយគ្មាន secret នោះ signature មិនត្រូវ ហើយ token ត្រូវបាន reject។

### ជំហាន 6: បង្កើត refresh token

```java
String refreshToken = refreshTokenService.issue(user);
```

Server ផ្ញើ raw token ទៅ Client ប៉ុន្តែរក្សាទុក hash ក្នុង Database។

### ជំហាន 7: បង្កើត response

```java
return AuthResponse.of(
        accessToken,
        refreshToken,
        jwtService.getAccessTokenExpirationMillis(),
        UserResponse.from(user));
```

Client ត្រូវរក្សាទុក token pair ហើយប្រើ access token សម្រាប់ API បន្ទាប់។

## 31. Flow ពេញលេញទី៤៖ Access Protected API

សន្មត់ថា Client ចង់មើល `/api/v1/auth/me`។

### ជំហាន 1: ដាក់ token ក្នុង header

```http
GET /api/v1/auth/me
Authorization: Bearer <access-token>
```

កុំដាក់ token ក្នុង query string ព្រោះ URL អាចទៅក្នុង browser history, proxy log ឬ analytics log។

### ជំហាន 2: Filter resolve token

```java
String token = resolveToken(request);
```

`resolveToken()` អានតែ header ដែលចាប់ផ្តើមដោយ `Bearer `។ បើ header ទទេ request នៅ anonymous។

### ជំហាន 3: Verify signature និង claims

```java
jwtService.extractIdentity(token)
```

`JwtService.parseClaims()` ពិនិត្យ៖

1. Signature ត្រឹមត្រូវ។
2. `issuer` ត្រូវនឹង `app.jwt.issuer`។
3. `exp` មិនទាន់ផុត។
4. Subject អាចបម្លែងទៅជា user id។

បើបរាជ័យ method ត្រឡប់ `Optional.empty()` ហើយ request មិនបាន authenticate។

### ជំហាន 4: Load user ពី Database

```java
CustomUserDetails principal =
        (CustomUserDetails) userDetailsService.loadUserById(identity.userId());
```

Filter មិនទុកចិត្ត `roles` ក្នុង JWT តែប៉ុណ្ណោះទេ។ វាយក user បច្ចុប្បន្នពី Database ដើម្បីឲ្យ៖

- account ដែល disabled ត្រូវបានបិទភ្លាមៗ។
- role ដែលបានដកចេញមានប្រសិទ្ធភាពភ្លាមៗ។
- token ដែល user id/email មិនត្រូវគ្នាត្រូវបាន reject។

### ជំហាន 5: ដាក់ authentication ទៅ SecurityContext

```java
var authentication = new UsernamePasswordAuthenticationToken(
        principal, null, principal.getAuthorities());
SecurityContextHolder.getContext().setAuthentication(authentication);
```

ចាប់ពីពេលនេះ Controller អាចប្រើ `@AuthenticationPrincipal` បាន។

### ជំហាន 6: Controller យក current user

```java
public ResponseEntity<ApiResponse<UserResponse>> currentUser(
        @AuthenticationPrincipal CustomUserDetails principal) {
    return ResponseEntity.ok(
            ApiResponse.ok(authService.currentUser(principal.getId())));
}
```

### ជំហាន 7: Service query និង response

```java
userRepository.findById(userId)
        .map(UserResponse::from)
```

Password មិនត្រូវបញ្ចេញក្នុង `UserResponse` ទេ។

## 32. Flow ពេញលេញទី៥៖ Admin API និង Role Check

សន្មត់ថា Admin ចង់ហៅ៖

```http
GET /api/v1/admin/dashboard
Authorization: Bearer <admin-access-token>
```

លំដាប់ដំណើរការ៖

```text
1. JwtAuthenticationFilter verify token
2. Load User និង authorities
3. SecurityConfig match /api/v1/admin/**
4. hasRole("ADMIN")
5. ROLE_ADMIN មាន -> ចូល Controller
6. ROLE_CUSTOMER only -> AccessDeniedHandler -> HTTP 403
```

ចំណាំថា `hasRole("ADMIN")` របស់ Spring ស្វែងរក authority ឈ្មោះ `ROLE_ADMIN` ដោយស្វ័យប្រវត្តិ។ ដូច្នេះ enum ក្នុង project ប្រើ `ROLE_ADMIN` និង `ROLE_CUSTOMER`។

### Admin ត្រូវបានបង្កើតនៅពេលណា?

`DataSeeder` រត់ពេល application start៖

```text
seedRoles()
    -> ROLE_CUSTOMER
    -> ROLE_ADMIN

seedAdmin()
    -> read app.admin.email/password
    -> BCrypt encode password
    -> save user with ROLE_ADMIN
```

បើ admin email មានរួច វាមិនបង្កើត duplicate ទេ។ Admin password គួរផ្តល់តាម environment variable។

## 33. Flow ពេញលេញទី៦៖ Refresh Token Rotation

### ស្ថានភាពដើម

```text
Access Token A: valid
Refresh Token R1: active
Database: hash(R1), revoked=false
```

### ជំហាន 1: API ត្រឡប់ `401`

Access token A ផុតកំណត់ ឬ signature ខុស។ Flutter interceptor មិនគួរចូល refresh ជាមួយ access token ទេ។ វាត្រូវផ្ញើ raw R1 ទៅ refresh endpoint។

### ជំហាន 2: Validate R1

```java
RefreshToken token = refreshTokenRepository
        .findByTokenHash(sha256(rawToken))
        .orElseThrow(() -> new UnauthorizedException(
                "Invalid refresh token"));
```

បន្ទាប់មក៖

```java
if (!token.isActive(LocalDateTime.now())) {
    throw new UnauthorizedException(
            "Refresh token has expired or been revoked");
}
```

`isActive()` ត្រូវការ៖

```text
revoked == false
expiresAt != null
now < expiresAt
```

### ជំហាន 3: ពិនិត្យ user enabled

```java
if (!user.isEnabled()) {
    throw new ApiException(
            "This account has been disabled",
            HttpStatus.FORBIDDEN);
}
```

### ជំហាន 4: Revoke R1

```java
refreshTokenService.revoke(token);
```

Database ប្តូរ៖

```text
revoked: false -> true
revoked_at: null -> current time
```

### ជំហាន 5: Issue pair ថ្មី

```text
Access Token B: valid 15 minutes
Refresh Token R2: active 7 days
Database: hash(R2), revoked=false
```

Client ត្រូវ overwrite៖

```text
old access A -> new access B
old refresh R1 -> new refresh R2
```

### ជំហាន 6: Retry request ដើម

Client ប្រើ access token B ហើយ retry request ដើមតែម្តង។ បើ retry បាន `401` ម្តងទៀត កុំធ្វើ infinite loop។

### បើមានអ្នកលួច R1?

បើ R1 ត្រូវបានប្រើរួច វាត្រូវបាន revoke។ ការប្រើ R1 ម្តងទៀតនឹងបាន `401`។ នេះជាអត្ថប្រយោជន៍របស់ rotation។

## 34. Flow ពេញលេញទី៧៖ Logout

### Logout ឧបករណ៍មួយ

```text
Client -> POST /api/v1/auth/logout
       -> body { refreshToken: R2 }
       -> validate R2
       -> revoke R2
       -> Client clear accessToken និង refreshToken
```

Access token ដែលនៅក្នុង Client ត្រូវ clear ភ្លាមៗ ទោះបី server មិនរក្សាទុក access JWT ជា session ក៏ដោយ។ វាធ្វើឲ្យ Client មិនផ្ញើ token ចាស់ដោយចៃដន្យ។

### Logout គ្រប់ឧបករណ៍

```text
Client -> POST /api/v1/auth/logout-all
       -> JwtAuthenticationFilter identify user
       -> refreshTokenService.revokeAllForUser(userId)
       -> revoke rows ទាំងអស់របស់ user
```

Endpoint នេះត្រូវការ access token ព្រោះ server ត្រូវដឹងថា user ណាកំពុងស្នើ logout។

## 35. Flow ពេញលេញទី៨៖ Password Change និង Forgot Password

### Change password

```text
Access token
  -> POST /api/v1/auth/change-password
  -> load user by principal id
  -> compare current password
  -> reject if new password equals old password
  -> BCrypt encode new password
  -> save user
  -> revoke all refresh tokens
```

បន្ទាប់ពីប្តូរ password Client ត្រូវ login ម្តងទៀត ព្រោះ sessions ចាស់ត្រូវបាន revoke។

### Forgot/reset password

```text
POST /forgot-password
  -> find email
  -> send reset OTP if account exists

POST /reset-password
  -> consume reset OTP
  -> BCrypt encode new password
  -> save password
  -> revoke all refresh tokens
```

`forgot-password` ប្រើ response ដូចគ្នា ទោះ email មាន ឬមិនមាន ដើម្បីកុំឲ្យអ្នកដទៃសាកល្បងរកថា email ណាមាន account។

## 36. Flow ពេញលេញទី៩៖ Public Product → Cart → Checkout

### មើល product

```text
GET /api/v1/products
    -> ProductController.browse()
    -> ProductServiceImpl.browse()
    -> ProductRepository.browse(...)
    -> map Product -> ProductResponse
```

Endpoint នេះ public។ Query parameters ដូចជា `search`, `categoryId`, `minPrice`, `maxPrice` ត្រូវបានបញ្ជូនទៅ Service។

### បន្ថែមទៅ cart

```text
POST /api/v1/cart/items
Authorization: Bearer <customer-token>
    -> CartController
    -> CartService
    -> identify current user from principal
    -> load product/variant
    -> validate quantity and stock
    -> save CartItem
```

Server ត្រូវយក price និង stock ពី Database មិនមែនទុកចិត្ត price ពី mobile app ទេ។

### Checkout

```text
POST /api/v1/orders/checkout
    -> authenticate customer
    -> load cart
    -> validate address and delivery option
    -> calculate subtotal
    -> apply coupon
    -> calculate delivery fee
    -> check stock
    -> create Order + OrderItems
    -> update stock
    -> clear cart
```

ការងារទាំងនេះគួររត់ក្នុង transaction ដើម្បីជៀសវាងករណី order save បាន ប៉ុន្តែ stock មិនបាន update ឬ cart មិនបាន clear។

## 37. អ្វីកើតឡើងពេលមាន Error?

ឧទាហរណ៍ `GET /api/v1/auth/me` ដោយគ្មាន token៖

```text
Request
  -> JwtAuthenticationFilter មិនអាច authenticate
  -> SecurityConfig ឃើញ endpoint authenticated()
  -> RestAuthenticationEntryPoint
  -> HTTP 401 JSON
```

ឧទាហរណ៍ customer ចូល admin៖

```text
Request
  -> Filter បង្កើត authentication ជា ROLE_CUSTOMER
  -> SecurityConfig hasRole("ADMIN") មិនឆ្លង
  -> RestAccessDeniedHandler
  -> HTTP 403 JSON
```

ឧទាហរណ៍ request body ខុស៖

```text
JSON -> @Valid fails
     -> GlobalExceptionHandler
     -> ErrorResponse.validation(...)
     -> HTTP 400 + fieldErrors
```

ការបែងចែក `401` និង `403`៖

```text
401 = Server មិនស្គាល់ថាអ្នកជានរណា
403 = Server ស្គាល់អ្នកហើយ ប៉ុន្តែអ្នកមិនមានសិទ្ធិ
```

## 38. Flow Test ពេញលេញនៅក្នុង `AuthFlowIntegrationTest`

Test នេះគួរអានតាមលំដាប់ដូចជា user story៖

```text
1. DataSeeder បង្កើត roles និង admin
2. Anonymous ចូល /auth/me -> 401
3. Public categories -> 200
4. Register customer
5. Read OTP ពី mocked email service
6. Verify email
7. Login -> accessToken + refreshToken
8. /auth/me ជាមួយ access token -> 200
9. Refresh -> token ថ្មី
10. Refresh token ចាស់ប្រើម្តងទៀត -> fail
11. Logout -> session revoked
```

មូលហេតុដែល test ប្រើ mocked `EmailService` គឺមិនឲ្យ test ពិតព្យាយាមភ្ជាប់ SMTP។ វាធ្វើឲ្យ test លឿន និងអាចអាន OTP ដែល service បង្កើតបាន។

## 39. សន្លឹកចងចាំសម្រាប់ Developer ថ្មី

```text
Controller = ទទួល request
DTO = រូបរាងទិន្នន័យចូល/ចេញ
Service = ច្បាប់អាជីវកម្ម
Repository = ទាក់ទង Database
Entity = Table model
Filter = ពិនិត្យ token មុន Controller
SecurityConfig = កំណត់អ្នកណាអាចចូល URL ណា
Access token = ប្រើហៅ API អាយុខ្លី
Refresh token = ប្រើប្តូរ access token ថ្មី
Role = កំណត់សិទ្ធិ Customer/Admin
Transaction = ធានាថាការងារពាក់ព័ន្ធជោគជ័យ ឬ rollback ទាំងអស់
```

នៅពេលកែ code សម្រាប់ feature ថ្មី ត្រូវពិនិត្យទាំង Controller, DTO, Service, Repository, Entity, Security rule, Error response និង Integration test ដើម្បីកុំឲ្យ flow ខូចត្រឹមផ្នែកមួយ។

## 40. បង្កើត Project Spring Boot ពេញលេញពីសូន្យ

ជំពូកនេះបង្ហាញពីការបង្កើត Backend ស្រដៀង project នេះ ចាប់ពី folder ទទេ រហូតដល់ API login ដែលអាច run បាន។

### ជំហានទី 1: ត្រៀម Tools

ត្រូវមាន៖

- JDK 25 ឬ version ដែល project កំណត់ក្នុង `build.gradle`។
- IntelliJ IDEA ឬ VS Code។
- PostgreSQL។
- Git។
- Flutter/React ប្រសិនបើត្រូវបង្កើត Frontend។

ពិនិត្យ Java៖

```powershell
java -version
```

ពិនិត្យ Gradle Wrapper របស់ project៖

```powershell
.\gradlew.bat --version
```

បើប្រើ Linux/macOS ប្រើ `./gradlew` ជំនួស `.\gradlew.bat`។

### ជំហានទី 2: បង្កើត Spring Boot Project

អាចប្រើ Spring Initializr ឬបង្កើតតាម command line។ កំណត់៖

```text
Project: Gradle - Groovy
Language: Java
Spring Boot: project version ដែលត្រូវការ
Group: com.ecomerceshopeonline
Artifact: ecomercewepapp
Packaging: Jar
Java: 25
```

ជ្រើស dependencies៖

- Spring Web MVC
- Spring Data JPA
- Spring Security
- Validation
- PostgreSQL Driver
- Lombok
- OAuth2 Client
- Mail Sender

បន្ទាប់ពី download zip៖

```powershell
Expand-Archive .\ecomercewepapp.zip -DestinationPath .
Set-Location .\ecomercewepapp
```

### ជំហានទី 3: បង្កើត Package Structure

រៀបចំ folder ដូចនេះ៖

```text
src/main/java/com/ecomerceshopeonline/ecomercewepapp/
├── EcomercewepappApplication.java
├── config/
├── controller/
│   └── admin/
├── dto/
│   ├── request/
│   └── response/
├── entity/
│   └── enums/
├── exception/
├── mapper/
├── repository/
├── security/
└── service/
    └── impl/
```

គោលការណ៍៖

```text
controller = HTTP API
dto        = request/response shape
entity     = database model
repository = database access
service    = business logic
security   = login/JWT/roles
config     = Spring configuration
exception  = error mapping
```

កុំដាក់ class ទាំងអស់ក្នុង package តែមួយ ព្រោះពេល project ធំ នឹងពិបាករក និងថែទាំ។

### ជំហានទី 4: កំណត់ `build.gradle`

ផ្នែកសំខាន់សម្រាប់ project នេះ៖

```groovy
plugins {
    id 'java'
    id 'org.springframework.boot' version '4.1.1'
    id 'io.spring.dependency-management' version '1.1.7'
}

dependencies {
    implementation 'org.springframework.boot:spring-boot-starter-webmvc'
    implementation 'org.springframework.boot:spring-boot-starter-data-jpa'
    implementation 'org.springframework.boot:spring-boot-starter-validation'
    implementation 'org.springframework.boot:spring-boot-starter-security'
    implementation 'org.springframework.boot:spring-boot-starter-security-oauth2-client'
    implementation 'org.springframework.boot:spring-boot-starter-mail'

    implementation 'io.jsonwebtoken:jjwt-api:0.12.6'
    runtimeOnly 'io.jsonwebtoken:jjwt-impl:0.12.6'
    runtimeOnly 'io.jsonwebtoken:jjwt-jackson:0.12.6'

    runtimeOnly 'org.postgresql:postgresql'
    compileOnly 'org.projectlombok:lombok'
    annotationProcessor 'org.projectlombok:lombok'
}
```

ក្រោយកែ dependency ត្រូវ reload Gradle ហើយ compile៖

```powershell
.\gradlew.bat clean compileJava
```

### ជំហានទី 5: បង្កើត Database PostgreSQL

បើ PostgreSQL ដំណើរការនៅ local៖

```sql
CREATE DATABASE db_ecomerce_wepapp;
```

កំណត់ `application.properties`៖

```properties
spring.datasource.url=jdbc:postgresql://localhost:5432/db_ecomerce_wepapp
spring.datasource.username=${DB_USERNAME:postgres}
spring.datasource.password=${DB_PASSWORD:change-me}
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.open-in-view=false
```

`ddl-auto=update` សមស្របសម្រាប់ development។ Production គួរប្រើ Flyway/Liquibase និង `validate` ដើម្បីកុំឲ្យ Hibernate កែ schema ដោយស្វ័យប្រវត្តិ។

### ជំហានទី 6: បង្កើត Main Application និង Properties

Main class៖

```java
@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class EcomercewepappApplication {
    public static void main(String[] args) {
        SpringApplication.run(EcomercewepappApplication.class, args);
    }
}
```

បង្កើត typed configuration សម្រាប់ JWT៖

```java
@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Admin admin) {
    public record Jwt(
            String secret,
            long accessTokenExpiration,
            long refreshTokenExpiration,
            String issuer) {}

    public record Admin(String email, String password, String fullName) {}
}
```

កំណត់ values៖

```properties
app.jwt.secret=${JWT_SECRET:change-this-dev-only-secret-at-least-32-bytes-long}
app.jwt.access-token-expiration=900000
app.jwt.refresh-token-expiration=604800000
app.jwt.issuer=ecomercewepapp
app.admin.email=${ADMIN_EMAIL:admin@example.com}
app.admin.password=${ADMIN_PASSWORD:change-me}
app.admin.full-name=System Administrator
```

កុំប្រើ default password នៅ production។

## 41. បង្កើត User និង Role Model

### ជំហានទី 1: បង្កើត Role enum

```java
public enum RoleName {
    ROLE_CUSTOMER,
    ROLE_ADMIN
}
```

`ROLE_` ជា prefix ដែល Spring Security ប្រើជាមួយ `hasRole("ADMIN")`។

### ជំហានទី 2: បង្កើត Role entity

```java
@Entity
@Table(name = "roles")
public class Role {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, unique = true)
    private RoleName name;
}
```

### ជំហានទី 3: បង្កើត User entity

```java
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String fullName;

    private String password;
    private boolean emailVerified;
    private boolean enabled;

    @ManyToMany(fetch = FetchType.EAGER)
    private Set<Role> roles = new HashSet<>();
}
```

### ជំហានទី 4: បង្កើត Repository

```java
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
}

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(RoleName name);
}
```

### ជំហានទី 5: បង្កើត Seeder

Seeder ត្រូវបង្កើត roles និង admin នៅ startup។ វាគួរតែ idempotent មានន័យថា run ម្តងហើយម្តងទៀតមិនបង្កើត duplicate។

```java
@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties properties;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        // seed ROLE_CUSTOMER and ROLE_ADMIN
        // seed admin only when email does not exist
    }
}
```

## 42. បង្កើត Password Authentication

### ជំហានទី 1: Password encoder

```java
@Bean
PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
}
```

កុំរក្សាទុក password ដើម។ ពេល register៖

```java
user.setPassword(passwordEncoder.encode(request.password()));
```

ពេល login៖

```java
passwordEncoder.matches(rawPassword, storedHash);
```

### ជំហានទី 2: `CustomUserDetails`

`CustomUserDetails` បម្លែង `User` entity ទៅ Spring Security user៖

```java
public class CustomUserDetails implements UserDetails {
    private final User user;

    @Override
    public String getUsername() {
        return user.getEmail();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return user.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority(
                        role.getName().name()))
                .toList();
    }

    @Override
    public boolean isEnabled() {
        return user.isEnabled();
    }
}
```

### ជំហានទី 3: `CustomUserDetailsService`

```java
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {
    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) {
        return userRepository.findByEmail(email)
                .map(CustomUserDetails::new)
                .orElseThrow(() ->
                        new UsernameNotFoundException("Account not found"));
    }
}
```

`AuthenticationManager` នឹងហៅ method នេះនៅពេល login។

## 43. បង្កើត JWT Access Token

### ជំហានទី 1: បង្កើត signing key

```java
private SecretKey signingKey() {
    byte[] bytes = properties.jwt().secret()
            .getBytes(StandardCharsets.UTF_8);
    if (bytes.length < 32) {
        throw new IllegalStateException(
                "JWT secret must be at least 32 bytes");
    }
    return Keys.hmacShaKeyFor(bytes);
}
```

### ជំហានទី 2: Generate token

```java
public String generateAccessToken(CustomUserDetails principal) {
    Instant now = Instant.now();
    Instant expiry = now.plusMillis(
            properties.jwt().accessTokenExpiration());

    return Jwts.builder()
            .subject(String.valueOf(principal.getId()))
            .claim("email", principal.getUsername())
            .claim("roles", principal.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .toList())
            .issuer(properties.jwt().issuer())
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiry))
            .signWith(signingKey())
            .compact();
}
```

### ជំហានទី 3: Parse និង verify token

```java
Claims claims = Jwts.parser()
        .verifyWith(signingKey())
        .requireIssuer(properties.jwt().issuer())
        .build()
        .parseSignedClaims(token)
        .getPayload();
```

បើ token ផុតកំណត់, signature ខុស ឬ issuer ខុស ត្រូវ catch `JwtException` ហើយទុក request ជា anonymous។

## 44. បង្កើត Refresh Token

### ជំហានទី 1: Entity និង table

```java
@Entity
@Table(name = "refresh_tokens")
public class RefreshToken {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private User user;

    @Column(nullable = false, unique = true)
    private String tokenHash;

    private LocalDateTime expiresAt;
    private boolean revoked;
    private LocalDateTime revokedAt;
}
```

### ជំហានទី 2: Issue raw token និង save hash

```java
byte[] raw = new byte[32];
secureRandom.nextBytes(raw);
String rawToken = Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString(raw);

RefreshToken entity = RefreshToken.builder()
        .user(user)
        .tokenHash(sha256(rawToken))
        .expiresAt(LocalDateTime.now().plusDays(7))
        .revoked(false)
        .build();
repository.save(entity);
return rawToken;
```

Raw token ត្រឡប់ទៅ Client។ Database រក្សាទុកតែ hash។

### ជំហានទី 3: Validate និង revoke

```java
RefreshToken token = repository.findByTokenHash(sha256(rawToken))
        .orElseThrow(() -> new UnauthorizedException(
                "Invalid refresh token"));

if (!token.isActive(LocalDateTime.now())) {
    throw new UnauthorizedException(
            "Refresh token expired or revoked");
}
```

## 45. បង្កើត Auth DTO, Service និង Controller

### Request DTO

```java
public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password) {}

public record RefreshTokenRequest(
        @NotBlank String refreshToken) {}
```

### Response DTO

```java
public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresIn,
        UserResponse user) {}
```

### Auth service

```java
public AuthResponse login(LoginRequest request) {
    String email = request.email().trim().toLowerCase(Locale.ROOT);

    authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(
                    email, request.password()));

    User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException(
                    "Account not found"));

    if (!user.isEmailVerified()) {
        throw new ApiException("Email is not verified",
                HttpStatus.FORBIDDEN);
    }

    return issueTokensFor(user);
}
```

### Auth controller

```java
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(
            @Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthResponse> refresh(
            @Valid @RequestBody RefreshTokenRequest request) {
        return ApiResponse.ok(authService.refresh(request));
    }
}
```

## 46. បង្កើត Security Configuration និង JWT Filter

### ជំហានទី 1: Authentication beans

```java
@Bean
PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
}

@Bean
AuthenticationProvider authenticationProvider(
        CustomUserDetailsService users,
        PasswordEncoder encoder) {
    DaoAuthenticationProvider provider =
            new DaoAuthenticationProvider(users);
    provider.setPasswordEncoder(encoder);
    return provider;
}

@Bean
AuthenticationManager authenticationManager(
        AuthenticationConfiguration configuration)
        throws Exception {
    return configuration.getAuthenticationManager();
}
```

### ជំហានទី 2: Security rules

```java
@Bean
SecurityFilterChain securityFilterChain(
        HttpSecurity http,
        JwtAuthenticationFilter jwtFilter) throws Exception {
    http
        .csrf(AbstractHttpConfigurer::disable)
        .sessionManagement(session -> session
            .sessionCreationPolicy(
                SessionCreationPolicy.IF_REQUIRED))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers(
                "/api/v1/auth/register",
                "/api/v1/auth/login",
                "/api/v1/auth/refresh")
            .permitAll()
            .requestMatchers("/api/v1/admin/**")
            .hasRole("ADMIN")
            .anyRequest()
            .authenticated())
        .addFilterBefore(jwtFilter,
                UsernamePasswordAuthenticationFilter.class);

    return http.build();
}
```

OAuth2 flow ត្រូវការ `IF_REQUIRED` session ដើម្បីរក្សាទុក authorization request រវាង redirect។ API ធម្មតានៅតែ authenticate ដោយ JWT រាល់ request។

### ជំហានទី 3: JWT filter

```java
protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain chain)
        throws ServletException, IOException {

    String token = resolveToken(request);
    if (token != null
            && SecurityContextHolder.getContext()
                .getAuthentication() == null) {
        jwtService.extractIdentity(token)
                .ifPresent(identity ->
                    authenticate(identity, request));
    }
    chain.doFilter(request, response);
}
```

Filter ត្រូវដាក់មុន `UsernamePasswordAuthenticationFilter` ដើម្បីឲ្យ SecurityContext មាន user មុន Spring សម្រេច authorization។

## 47. បង្កើត Register និង Email Verification

### Register service

```java
@Transactional
public void register(RegisterRequest request) {
    String email = normalizeEmail(request.email());
    if (userRepository.existsByEmail(email)) {
        throw new ConflictException(
                "An account with that email already exists");
    }

    Role customerRole = roleRepository.findByName(
            RoleName.ROLE_CUSTOMER).orElseThrow();

    User user = User.builder()
            .fullName(request.fullName().trim())
            .email(email)
            .password(passwordEncoder.encode(request.password()))
            .provider(AuthProvider.LOCAL)
            .emailVerified(false)
            .enabled(true)
            .build();
    user.addRole(customerRole);
    userRepository.save(user);
    verificationCodeService.issueAndSend(
            user, VerificationPurpose.EMAIL_VERIFICATION);
}
```

### Verification service

បង្កើត OTP ដោយ random generator, រក្សាទុក hash/expiration/attempt count និងផ្ញើ email។ ពេល verify ត្រូវ៖

```text
1. រក user តាម email
2. រក code តាម purpose
3. ពិនិត្យ expiration
4. ពិនិត្យ attempts
5. compare code
6. mark code consumed
7. set user.emailVerified=true
```

កុំរក្សាទុក OTP ជា plain text ប្រសិនបើត្រូវការសុវត្ថិភាពខ្ពស់ ហើយកុំបង្ហាញថា email ណាមាននៅក្នុង forgot-password response។

## 48. បង្កើត Public API និង Admin API

### Public API

```java
@RestController
@RequestMapping("/api/v1/products")
public class ProductController {
    @GetMapping
    public ApiResponse<PageResponse<ProductResponse>> browse(
            @RequestParam(required = false) String search,
            @PageableDefault(size = 20) Pageable pageable) {
        return ApiResponse.ok(
                productService.browse(search, pageable));
    }
}
```

កំណត់ public នៅ SecurityConfig តែ endpoint ដែលចង់ឲ្យ anonymous ចូលបាន៖

```java
.requestMatchers(HttpMethod.GET,
        "/api/v1/products/**").permitAll()
```

### Admin API

```java
@RestController
@RequestMapping("/api/v1/admin/products")
public class AdminProductController {
    @PostMapping
    public ApiResponse<ProductResponse> create(
            @Valid @RequestBody ProductRequest request) {
        return ApiResponse.ok(productService.create(request));
    }
}
```

Admin API ត្រូវការទាំង៖

```text
valid access token
AND current user has ROLE_ADMIN
```

កុំទុកចិត្ត role ពី request body ឬ header ដែល Client បង្កើតដោយខ្លួនឯង។

## 49. បង្កើត Error Handling

បង្កើត exception classes សម្រាប់ error ដែលអាចយល់បាន៖

```java
public class ResourceNotFoundException
        extends RuntimeException {}

public class ConflictException
        extends RuntimeException {}

public class BadRequestException
        extends RuntimeException {}
```

បន្ទាប់មក `@RestControllerAdvice` បំលែងទៅ JSON៖

```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorResponse> validation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        Map<String, String> fields = ...;
        return ResponseEntity.badRequest().body(
                ErrorResponse.validation(
                        400, "Invalid fields",
                        request.getRequestURI(), fields));
    }
}
```

កុំប្រើ `catch (Exception)` ដើម្បីលាក់កំហុសទាំងអស់។ ត្រូវ map exception តាមប្រភេទ និង log server-side តាមសមស្រប។

## 50. បង្កើត Order និង Checkout

ក្រោយ auth និង catalog ដំណើរការ អាចបន្ថែម commerce flow៖

```text
1. Product + ProductVariant
2. Cart + CartItem
3. Address
4. DeliveryOption
5. Coupon
6. Order + OrderItem
7. Payment
8. Notification
```

លំដាប់អនុវត្ត៖

```text
Product CRUD
  -> Cart CRUD
  -> Address CRUD
  -> Checkout
  -> Order history
  -> Payment
  -> Admin order status
```

នៅក្នុង checkout ត្រូវ validate ទិន្នន័យទាំងអស់នៅ server៖

```text
user owns cart
product exists and is enabled
variant exists
quantity > 0
stock is enough
address belongs to user
delivery option is active
coupon is valid
```

ប្រើ `@Transactional` សម្រាប់ create order, reserve/decrease stock និង clear cart។ តម្លៃ `subtotal`, `discount`, `deliveryFee` និង `totalAmount` ត្រូវគណនាដោយ server។

## 51. បង្កើត Test ជាដំណាក់កាល

### Unit test

សាក service ដោយ mock repository៖

```text
login with correct password -> returns tokens
login with unverified email -> 403
refresh with revoked token -> 401
duplicate email -> 409
```

### Integration test

ប្រើ `@SpringBootTest` និង MockMvc ដើម្បីឲ្យ request ឆ្លង filter chain ពិត៖

```java
mockMvc.perform(post("/api/v1/auth/login")
        .contentType(MediaType.APPLICATION_JSON)
        .content(credentials))
    .andExpect(status().isOk())
    .andExpect(jsonPath("$.data.accessToken")
        .isNotEmpty());
```

### Test order សម្រាប់ auth

```text
1. Application context starts
2. Seeder creates roles/admin
3. Anonymous protected endpoint -> 401
4. Register -> 201
5. Verify email -> 200
6. Login -> access + refresh
7. Access /me -> 200
8. Refresh -> new pair
9. Reuse old refresh -> 401
10. Logout -> revoked
```

Run commands៖

```powershell
.\gradlew.bat test
```

បើត្រូវ run test class តែមួយ៖

```powershell
.\gradlew.bat test --tests "*AuthFlowIntegrationTest"
```

## 52. Run Project ពេញលេញ

### ជំហានទី 1: កំណត់ environment

```powershell
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="your-db-password"
$env:JWT_SECRET="use-a-random-secret-with-at-least-32-bytes"
$env:ADMIN_EMAIL="admin@example.com"
$env:ADMIN_PASSWORD="strong-admin-password"
```

### ជំហានទី 2: Start PostgreSQL

ពិនិត្យថា database `db_ecomerce_wepapp` មាន និង PostgreSQL កំពុង listen នៅ port `5432`។

### ជំហានទី 3: Run Spring Boot

```powershell
.\gradlew.bat bootRun
```

បើជោគជ័យ server នឹង run នៅ៖

```text
http://localhost:8080
```

### ជំហានទី 4: សាក health/public endpoint

```powershell
curl.exe http://localhost:8080/api/v1/categories
```

### ជំហានទី 5: Login admin

```powershell
curl.exe -X POST http://localhost:8080/api/v1/auth/login `
  -H "Content-Type: application/json" `
  -d '{\"email\":\"admin@example.com\",\"password\":\"strong-admin-password\"}'
```

យក `accessToken` ពី response ហើយសាក៖

```powershell
curl.exe http://localhost:8080/api/v1/admin/dashboard `
  -H "Authorization: Bearer <access-token>"
```

### ជំហានទី 6: Build JAR

```powershell
.\gradlew.bat clean bootJar
java -jar .\build\libs\ecomercewepapp-0.0.1-SNAPSHOT.jar
```

## 53. បង្កើត Frontend Client តភ្ជាប់ Backend

Frontend ត្រូវមាន auth state ដែលរក្សាទុក៖

```text
accessToken
refreshToken
currentUser
isAuthenticated
```

Flow login៖

```text
1. POST /auth/login
2. Parse data.accessToken/data.refreshToken
3. Save tokens in secure storage
4. Save user profile in state
5. Navigate to home/admin dashboard by role
```

Flow request៖

```text
1. Read accessToken
2. Add Authorization header
3. Send API
4. On 401, refresh once
5. Save rotated pair
6. Retry original request
7. On refresh failure, clear storage and navigate login
```

សម្រាប់ Flutter project នេះ `Dio` និង `FlutterSecureStorage` ត្រូវបានប្រើសម្រាប់ flow នេះ។ ត្រូវប្រយ័ត្ន race condition ប្រសិនបើ request ច្រើនបាន `401` ក្នុងពេលតែមួយ។ គួរមាន refresh lock/queue ដើម្បីកុំឲ្យ refresh token តែមួយត្រូវបានប្រើច្រើនដងពេលតែមួយ។

## 54. Roadmap សម្រាប់បង្កើត Project តាមលំដាប់

បើអ្នកកំពុងអនុវត្តពីសូន្យ សូមធ្វើតាម checklist នេះ៖

```text
[ ] 1. Create Spring Boot + Gradle project
[ ] 2. Add Web/JPA/Security/Validation/PostgreSQL/JJWT
[ ] 3. Configure application.properties
[ ] 4. Create User, Role and repositories
[ ] 5. Create PasswordEncoder and UserDetailsService
[ ] 6. Create login/register DTOs
[ ] 7. Create JwtService
[ ] 8. Create RefreshToken entity/service
[ ] 9. Create SecurityConfig and JWT filter
[ ] 10. Create AuthService and AuthController
[ ] 11. Add email verification/OTP
[ ] 12. Add DataSeeder for roles/admin
[ ] 13. Add public Product API
[ ] 14. Add admin Product API
[ ] 15. Add Cart and Address
[ ] 16. Add Checkout and Order
[ ] 17. Add Payment and notifications
[ ] 18. Add GlobalExceptionHandler
[ ] 19. Add integration tests
[ ] 20. Run test, bootRun and bootJar
[ ] 21. Connect Flutter/Web client
[ ] 22. Harden secrets, CORS, HTTPS and logging
```

លំដាប់នេះសំខាន់ ព្រោះ feature ខាងក្រោយពឹងផ្អែកលើ feature ខាងមុខ។ ឧទាហរណ៍ មិនគួរបង្កើត Admin Product API មុនពេលមាន User, Role, SecurityConfig និង JWT filter ទេ។

## 55. Definition of Done សម្រាប់ Backend

Project មួយអាចចាត់ទុកថារួចរាល់នៅពេល៖

- App start បានដោយគ្មាន configuration error។
- Database schema និង seed data ត្រូវបានបង្កើតត្រឹមត្រូវ។
- Customer register, verify និង login បាន។
- Admin login និង admin endpoint បាន។
- Access token ត្រូវបាន validate រាល់ request។
- Refresh token ត្រូវបាន hash, rotate និង revoke។
- `401`, `403`, `400`, `404`, `409` មាន response format ស្របគ្នា។
- Customer មិនអាចមើល/កែ data របស់ user ផ្សេង។
- Server គណនា price/stock/total មិនទុកចិត្ត Client។
- Integration tests សំខាន់ៗ pass។
- Secrets មិនមានក្នុង source code ឬ log។
- Production ប្រើ HTTPS, restricted CORS និង database migration។

បន្ទាប់ពីចប់ checklist នេះ អ្នកអាចអាន code ពី `AuthController` ឬ Controller ផ្សេងៗ ហើយតាម flow ទៅ Service, Repository និង Database បានយ៉ាងច្បាស់។
