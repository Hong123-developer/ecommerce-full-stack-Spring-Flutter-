# លំហូរកូដ Login ក្នុង Backend (Spring Boot Login Flow Explanation)

ឯកសារនេះពន្យល់លម្អិតអំពី **ដំណើរការនៃកូដ Login របស់អ្នកប្រើប្រាស់ (User Login Flow)** ក្នុង Backend នៃគម្រោង **E-Commerce Web App** ដែលសរសេរដោយ **Java Spring Boot**, **Spring Security**, **JWT (JSON Web Token)**, និង **PostgreSQL**។

---

## ១. ដ្យាក្រាមទិដ្ឋភាពរួម (Architecture & Sequence Flow)

```
[Client: Mobile / Web / Postman]
       │
       │  1. POST /api/v1/auth/login { email, password }
       ▼
[SecurityFilterChain (SecurityConfig)] ── (permitAll() អនុញ្ញាតឱ្យឆ្លងកាត់)
       │
       │  2. Dispatch Request
       ▼
[AuthController (@PostMapping("/login"))] ── (Bean Validation @Valid LoginRequest)
       │
       │  3. authService.login(request)
       ▼
[AuthServiceImpl (Service Layer)]
       │
       ├─► 4. authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, password))
       │        │
       │        ├─► CustomUserDetailsService.loadUserByUsername(email)
       │        │         └─► UserRepository.findByEmail(email) -> PostgreSQL Database
       │        │
       │        └─► PasswordEncoder (BCrypt): ផ្ទៀងផ្ទាត់ Raw Password ជាមួយ Hash ក្នុង DB
       │                  ├─► បើខុស: បោះ BadCredentialsException (401 Unauthorized)
       │                  └─► បើត្រូវ: បន្តដំណើរការ
       │
       ├─► 5. ត្រួតពិនិត្យ Email Verification (user.isEmailVerified())
       │        └─► បើ false: បោះ ApiException (403 Forbidden)
       │
       └─► 6. issueTokensFor(user)
                ├─► JwtService.generateAccessToken(principal) (HS256 JWT មានអាយុខ្លី)
                ├─► RefreshTokenService.issue(user) (Secure Random 32 bytes + Hash SHA-256 រក្សាទុកក្នុង DB)
                └─► AuthResponse.of(accessToken, refreshToken, expiresIn, userResponse)
       │
       │  7. ApiResponse.ok(authResponse)
       ▼
[Client ទទួលបាន JSON ជាមួយ Access Token, Refresh Token និង ព័ត៌មាន User]
```

---

## ២. ការពន្យល់លម្អិតតាមជំហានកូដនីមួយៗ (Step-by-Step Code Flow)

### ជំហានទី ១៖ Client ផ្ញើ Request ចូលមក Backend
Client (Flutter Mobile, React Web, ឬ Postman) ធ្វើការផ្ញើ HTTP Request៖
* **Method**: `POST`
* **URL**: `http://localhost:8080/api/v1/auth/login`
* **Headers**: `Content-Type: application/json`
* **Request Body**:
```json
{
  "email": "customer@example.com",
  "password": "Password123"
}
```

---

### ជំហានទី ២៖ ការការពារ និងអនុញ្ញាតផ្លូវចូល (SecurityFilterChain)
* **ទីតាំងឯកសារ**: `com.ecomerceshopeonline.ecomercewepapp.config.SecurityConfig.java`

នៅពេល Request មកដល់ Spring Security វានឹងរត់កាត់ **Filter Chain** ជាមុនសិន។ ក្នុង `SecurityConfig.java` បានកំណត់ថា `/api/v1/auth/login` គឺជា **Public Endpoint (permitAll)** មិនទាមទារឱ្យមាន Token ឡើយ៖

```java
.authorizeHttpRequests(auth -> auth
    // Preflight CORS requests
    .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
    // Public Auth endpoints
    .requestMatchers(HttpMethod.POST,
            "/api/v1/auth/register",
            "/api/v1/auth/login",           // <--- អនុញ្ញាតឱ្យចូលដោយសេរី
            "/api/v1/auth/verify-email",
            "/api/v1/auth/resend-code",
            "/api/v1/auth/refresh",
            "/api/v1/auth/logout").permitAll()
    ...
)
```

---

### ជំហានទី ៣៖ Controller ទទួលទិន្នន័យ (AuthController)
* **ទីតាំងឯកសារ**: `com.ecomerceshopeonline.ecomercewepapp.controller.AuthController.java`

Controller ទទួល JSON Body តាមរយៈ `@RequestBody` និងធ្វើការ Validate តាម `@Valid`៖

```java
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }
}
```

* **DTO Validation (`LoginRequest.java`)**:
```java
public record LoginRequest(
    @NotBlank(message = "Email is required")
    @Email(message = "Email must be a valid address")
    String email,

    @NotBlank(message = "Password is required")
    String password
) {}
```
ប្រសិនបើ Email ទទេរ ឬខុសទម្រង់ ឬ Password ទទេរ នោះ Spring នឹងបោះ `MethodArgumentNotValidException` (400 Bad Request) ភ្លាមៗដោយមិនបាច់ទៅដល់ Service ឡើយ។

---

### ជំហានទី ៤៖ Service Logic ផ្ទៀងផ្ទាត់អត្តសញ្ញាណ (AuthServiceImpl)
* **ទីតាំងឯកសារ**: `com.ecomerceshopeonline.ecomercewepapp.service.impl.AuthServiceImpl.java`

នេះជាបេះដូងនៃដំណើរការ Login៖

```java
@Override
@Transactional
public AuthResponse login(LoginRequest request) {
    // 1. Normalize អ៊ីមែល (ដក space ចេញ និងប្តូរទៅជាអក្សរតូចទាំងអស់)
    String email = normalizeEmail(request.email());

    // 2. ផ្ទៀងផ្ទាត់ Password តាមរយៈ Spring Security AuthenticationManager
    // ប្រសិនបើពាក្យសម្ងាត់ខុស វានឹងបោះ BadCredentialsException ត្រង់ចំណុចនេះ
    authenticationManager.authenticate(
            new UsernamePasswordAuthenticationToken(email, request.password()));

    // 3. ទាញយក User Entity ចេញពី Database
    User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("Account not found"));

    // 4. ត្រួតពិនិត្យថា តើ User បាន Verify Email រួចរាល់ហើយឬនៅ
    if (!user.isEmailVerified()) {
        throw new ApiException(
                "Please verify your email address before signing in", HttpStatus.FORBIDDEN);
    }

    // 5. បង្កើត Access Token និង Refresh Token ជូន User
    return issueTokensFor(user);
}
```

#### តើ `authenticationManager.authenticate(...)` ដំណើរការយ៉ាងដូចម្តេចនៅពីក្រោយខ្នង?
1. `AuthenticationManager` ហៅទៅកាន់ `CustomUserDetailsService.loadUserByUsername(email)`។
2. `CustomUserDetailsService` ស្វែងរក User ក្នុង database តាម `userRepository.findByEmail(email)`។
3. បម្លែង `User` entity ទៅជា `CustomUserDetails` (ដែលផ្ទុក email, password hash, roles, enabled status)។
4. `DaoAuthenticationProvider` ប្រើ `PasswordEncoder` (BCrypt) ដើម្បីប្រៀបធៀប៖
   * **Password ដែល User វាយបញ្ចូល** (Plain text: `Password123`)
   * ជាមួយ **Password Hash ក្នុង Database** (`$2a$10$...`)
   * ប្រសិនបើតម្លៃផ្គូផ្គងត្រូវ -> ការផ្ទៀងផ្ទាត់ជោគជ័យ។
   * ប្រសិនបើខុស -> បោះ `BadCredentialsException` (GlobalExceptionHandler បម្លែងទៅជា Response `401 Unauthorized` ជាមួយសារ "Invalid email or password")។
   * ប្រសិនបើគណនីត្រូវបាន Disable (`enabled = false`) -> បោះ `DisabledException` (403 Forbidden)។

---

### ជំហានទី ៥៖ បង្កើត Tokens (Token Issuance)
* **ទីតាំងឯកសារ**: `AuthServiceImpl.java` (Method: `issueTokensFor`)

```java
@Override
@Transactional
public AuthResponse issueTokensFor(User user) {
    // 1. បង្កើត Principal
    CustomUserDetails principal = new CustomUserDetails(user);

    // 2. បង្កើត JWT Access Token (HS256)
    String accessToken = jwtService.generateAccessToken(principal);

    // 3. បង្កើត Refresh Token (Opaque Token) រក្សាទុកក្នុង PostgreSQL
    String refreshToken = refreshTokenService.issue(user);

    // 4. វេចខ្ចប់ជា AuthResponse
    return AuthResponse.of(
            accessToken,
            refreshToken,
            jwtService.getAccessTokenExpirationMillis(),
            UserResponse.from(user)
    );
}
```

#### ៥.១ របៀបបង្កើត Access Token (`JwtService.java`):
* ប្រើបច្ចេកវិទ្យា **JJWT (io.jsonwebtoken)** ជាមួយក្បួន **HS256**:
* **Payload Claims រួមមាន**:
  * `sub`: User ID (ឧ. `"1"`)
  * `email`: User Email
  * `roles`: បញ្ជី Role របស់ User (ឧ. `["ROLE_CUSTOMER"]` ឬ `["ROLE_ADMIN"]`)
  * `iat`: ពេលវេលាបង្កើត (Issued At)
  * `exp`: ពេលវេលាផុតកំណត់ (Expiration Time, ឧទាហរណ៍ 1 ម៉ោង ឬ 24 ម៉ោង)
* ចុះហត្ថលេខាឌីជីថល (Digital Signature) ដោយប្រើ Secret Key ដែលមានប្រវែងយ៉ាងតិច 32 bytes (`Keys.hmacShaKeyFor(...)`)។

```java
public String generateAccessToken(CustomUserDetails principal) {
    Instant now = Instant.now();
    Instant expiry = now.plusMillis(properties.jwt().accessTokenExpiration());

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

#### ៥.២ របៀបបង្កើត Refresh Token (`RefreshTokenServiceImpl.java`):
* Refresh Token មិនមែនជា JWT ទេ គឺត្រូវបានបង្កើតឡើងពី **Cryptographically Secure Random Bytes** ចំនួន 32 bytes (`SecureRandom`)។
* Base64 URL Safe string ត្រូវបានប្រគល់ឱ្យ Client។
* នៅក្នុង Database (តារាង `refresh_tokens`) វារក្សាទុកតែតម្លៃ **SHA-256 Hash** នៃ Token នោះប៉ុណ្ណោះ (ដើម្បីសុវត្ថិភាពខ្ពស់ បើទោះជា Database ត្រូវគេ Hack ក៏គេមិនអាចយក Token ទៅប្រើបានដែរ)។
* Refresh Token មានអាយុកាលវែង (ឧទាហរណ៍ 7 ថ្ងៃ ទៅ 30 ថ្ងៃ) សម្រាប់ប្រើប្តូរយក Access Token ថ្មីនៅពេល Access Token ចាស់ផុតកំណត់ (Token Rotation)។

---

### ជំហានទី ៦៖ Response ត្រឡប់ទៅកាន់ Client
Backend ឆ្លើយតបមកវិញនូវ JSON Formatted តាម `ApiResponse<AuthResponse>`៖

```json
{
  "success": true,
  "message": null,
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxIiwiZW1haWwiOiJjdXN0b21lckBleGFtcGxlLmNvbSIsInJvbGVzIjpbIlJPTEVfQ1VTVE9NRVIiXSwiaXNzIjoiZWNvbW1lcmNlLXN0b3JlIiwiaWF0IjoxNzg0ODIxMjAwLCJleHAiOjE3ODQ4MjQ4MDB9.abcdef...",
    "refreshToken": "4xX_9qP3kL8mZ1vW0yT5rQ2...",
    "tokenType": "Bearer",
    "expiresIn": 3600,
    "user": {
      "id": 1,
      "fullName": "Sokha Mean",
      "email": "customer@example.com",
      "phone": "+85512345678",
      "profileImage": null,
      "provider": "LOCAL",
      "emailVerified": true,
      "enabled": true,
      "roles": [
        "ROLE_CUSTOMER"
      ],
      "createdAt": "2026-11-01T10:00:00"
    }
  }
}
```

---

## ៣. ដំណើរការបន្ទាប់ពី Login៖ តើ Client យក Token ទៅប្រើប្រាស់យ៉ាងដូចម្តេច? (Authentication Filter Flow)

បន្ទាប់ពី Client ទទួលបាន `accessToken` រួចរាល់ រាល់ពេល Client ចង់ហៅទៅកាន់ API ដែលទាមទារសិទ្ធិ (Protected Endpoints ដូចជា Profile, Cart, Orders, Admin CRUD):

```
Client Request Header:
Authorization: Bearer <accessToken>
       │
       ▼
[JwtAuthenticationFilter.java]
       │
       ├─► 1. ចាប់យក Header "Authorization"
       ├─► 2. កាត់ពាក្យ "Bearer " ចេញដើម្បីយកតែ Token String
       ├─► 3. ហៅ jwtService.extractUserId(token) ដើម្បី Parse & Verify Signature
       ├─► 4. ហៅ customUserDetailsService.loadUserById(userId)
       └─► 5. បង្កើត UsernamePasswordAuthenticationToken និងផ្ទុកចូលទៅក្នុង SecurityContextHolder:
                SecurityContextHolder.getContext().setAuthentication(authentication);
       │
       ▼
[Controller Method អាចដឹងថា User ណាខ្លះកំពុងហៅមក]
@GetMapping("/me")
public ApiResponse<UserResponse> currentUser(@AuthenticationPrincipal CustomUserDetails principal) {
    ...
}
```

---

## ៤. តារាងសង្ខេប Classes សំខាន់ៗ និងតួនាទី

| ល.រ | ឈ្មោះ Class / Interface | ទីតាំង Folder | តួនាទីចម្បង |
|:---:|---|---|---|
| **១** | `AuthController` | `controller/` | ទទួល HTTP POST request `/api/v1/auth/login` |
| **២** | `LoginRequest` | `dto/request/` | ផ្ទៀងផ្ទាត់ទិន្នន័យបញ្ចូល (Email & Password Validation) |
| **៣** | `AuthService` / `AuthServiceImpl` | `service/impl/` | គ្រប់គ្រង Business logic នៃ Login, Check Verified Email, Issue Tokens |
| **៤** | `AuthenticationManager` | `config/SecurityConfig.java` | Component របស់ Spring Security សម្រាប់ផ្ទៀងផ្ទាត់ Password (BCrypt) |
| **៥** | `CustomUserDetailsService` | `security/` | ទាញយកទិន្នន័យ User ពី PostgreSQL មកធ្វើជា UserDetails |
| **៦** | `CustomUserDetails` | `security/` | Object តំណាងឱ្យ Principal របស់ User (ID, Email, Password, Roles) |
| **៧** | `JwtService` | `security/` | បង្កើត Access Token (JWT HS256) និង Verify Signature |
| **៨** | `RefreshTokenService` | `service/impl/` | បង្កើត Opaque Refresh Token និងរក្សាទុកក្នុង Database (SHA-256 Hash) |
| **៩** | `AuthResponse` | `dto/response/` | DTO វេចខ្ចប់ Token និង User Info ត្រឡប់ទៅ Client |
| **១០** | `GlobalExceptionHandler` | `exception/` | ចាប់កំហុសដូចជា `BadCredentialsException` -> 401, `ApiException` -> 403 |

