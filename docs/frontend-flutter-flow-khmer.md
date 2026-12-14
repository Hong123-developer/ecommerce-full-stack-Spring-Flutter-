# Flutter Frontend Flow ជាភាសាខ្មែរ

ឯកសារនេះពន្យល់ពី Flutter Frontend របស់ E-commerce Shop Online តាម code ពិតក្នុង folder `mobile/`។ វាបង្ហាញពី flow ចាប់ពី app ចាប់ផ្តើម, routing, state management, API request, login, JWT refresh, product, cart, checkout, order និង OAuth2។

ឯកសារនេះត្រូវអានជាមួយ [backend-flow-khmer.md](./backend-flow-khmer.md) ព្រោះ Frontend ផ្ញើ request ទៅ Spring Boot Backend ដែលបានពន្យល់ក្នុងឯកសារនោះ។

## 1. Technology ដែល Flutter App ប្រើ

ក្នុង `mobile/pubspec.yaml` project ប្រើ៖

| Package | តួនាទី |
|---|---|
| Flutter | UI និង application framework |
| `flutter_riverpod` | state management និង dependency injection |
| `dio` | HTTP client ទៅ Spring Boot |
| `go_router` | routing និង protected route redirect |
| `flutter_secure_storage` | រក្សាទុក access/refresh token |
| `shared_preferences` | រក្សាទុក setting តូចៗ ដូចជា remembered email |
| `cached_network_image` | cache product images |
| `image_picker` | ជ្រើស profile image |
| `url_launcher` | បើក OAuth/payment URL |
| `pdf`, `printing`, `share_plus` | invoice និងការចែករំលែក |
| `get` | module មួយចំនួនដែលប្រើ GetX |
| `flutter_map`, `latlong2` | map និងទីតាំង delivery |

## 2. Flutter Folder Structure

```text
mobile/lib/
├── main.dart
├── employee_main.dart
├── config/
│   ├── api_config.dart
│   ├── router.dart
│   └── theme.dart
├── models/
│   └── models.dart
├── providers/
│   ├── providers.dart
│   ├── language_provider.dart
│   └── theme_provider.dart
├── services/
│   └── api_client.dart
├── screens/
│   ├── auth/
│   ├── home/
│   ├── product/
│   ├── cart/
│   ├── checkout/
│   ├── orders/
│   ├── payments/
│   ├── profile/
│   └── notifications/
├── widgets/
│   ├── auth_widgets.dart
│   ├── common_widgets.dart
│   └── app_drawer.dart
└── app/
    ├── bindings/
    ├── controllers/
    ├── data/
    ├── routes/
    ├── views/
    └── ...
```

### តួនាទី Folder

```text
main.dart       = ចាប់ផ្តើម Flutter app
config          = URL, router, theme
models          = បម្លែង JSON ទៅ Dart object
providers       = auth/data state និង API providers
services        = Dio, token storage, interceptor
screens         = page/screen របស់ user
widgets         = UI component ដែលប្រើឡើងវិញ
app             = employee/admin module ដែលមាន GetX structure
```

## 3. App ចាប់ផ្តើមដំណើរការយ៉ាងដូចម្តេច?

File ចាប់ផ្តើមគឺ [main.dart](../mobile/lib/main.dart)។

### ជំហានទី 1: Initialize Flutter

```dart
void main() {
  WidgetsFlutterBinding.ensureInitialized();
  usePathUrlStrategy();
  runApp(const ProviderScope(child: ECommerceApp()));
}
```

អត្ថន័យ៖

1. `WidgetsFlutterBinding.ensureInitialized()` រៀបចំ Flutter binding មុនប្រើ plugin។
2. `usePathUrlStrategy()` ឲ្យ Flutter Web ប្រើ URL ដូចជា `/oauth2/callback` ជំនួស `/#/oauth2/callback`។
3. `ProviderScope` បើក Riverpod សម្រាប់ app ទាំងមូល។
4. `ECommerceApp` ជា root widget។

### ជំហានទី 2: Build MaterialApp

```dart
class ECommerceApp extends ConsumerWidget {
  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final router = ref.watch(routerProvider);
    final themeStyle = ref.watch(themeStyleProvider);

    return MaterialApp.router(
      title: 'ShopOnline E-Commerce',
      theme: AppTheme.getTheme(themeStyle),
      routerConfig: router,
    );
  }
}
```

App អាន៖

- `routerProvider` សម្រាប់ប្តូរ page។
- `themeStyleProvider` សម្រាប់ light/dark theme។
- `appLanguageProvider` នៅក្នុង screen សម្រាប់ Khmer/English text។

## 4. API Base URL និង Environment

File [api_config.dart](../mobile/lib/config/api_config.dart) កំណត់ backend address។

```dart
static String get baseUrl {
  if (kIsWeb) {
    return 'http://localhost:8080';
  }
  if (defaultTargetPlatform == TargetPlatform.android) {
    return 'http://192.168.0.103:8080';
  }
  return 'http://localhost:8080';
}
```

### URL តាម platform

| Platform | URL ដែល app ប្រើ | ចំណាំ |
|---|---|---|
| Flutter Web | `http://localhost:8080` | Browser និង backend នៅលើម៉ាស៊ីនដូចគ្នា |
| Android device/emulator តាម Wi-Fi | `http://192.168.0.103:8080` | IP ត្រូវជំនួសតាមម៉ាស៊ីន server |
| Android emulator loopback | `http://10.0.2.2:8080` | ប្រសិនបើ backend នៅលើ host machine |
| iOS simulator | ជាទូទៅ `localhost` ឬ host IP | អាស្រ័យលើ backend និង network |

បើ app មិន connect backend៖

1. ពិនិត្យ Spring Boot កំពុង run នៅ port `8080`។
2. ពិនិត្យ IP ក្នុង `api_config.dart`។
3. ទូរស័ព្ទ និង computer ត្រូវនៅលើ Wi-Fi ដូចគ្នា។
4. ពិនិត្យ firewall និង CORS។
5. កុំប្រើ `localhost` ពី physical phone ដើម្បីចូល computer។

### API endpoint constants

```dart
static const String apiPrefix = '/api/v1';
static const String login = '$apiPrefix/auth/login';
static const String products = '$apiPrefix/products';
static const String cart = '$apiPrefix/cart';
static const String checkout = '$apiPrefix/orders/checkout';
```

ការរក្សាទុក endpoint នៅ file តែមួយ ជួយកុំឲ្យសរសេរ URL ស្ទួនក្នុង screen ជាច្រើន។

## 5. Routing ជាមួយ GoRouter

File [router.dart](../mobile/lib/config/router.dart) កំណត់ page និង redirect។

### Public routes

```text
/
/login
/register
/verify-email
/forgot-password
/verify-reset-code
/reset-password
/oauth2/callback
/home
/shop
/products/:id
```

### Authenticated routes

```text
/wishlist
/cart
/profile
/orders
/payments
```

### Main shell

`StatefulShellRoute.indexedStack` រក្សា tab navigation ចំនួន 5៖

```text
Home
Shop
Wishlist
Cart
Profile
```

វាមាន navigator branch ដាច់ដោយឡែក ដូច្នេះពេលប្តូរ tab អាចរក្សា navigation state របស់ tab នីមួយៗបាន។

### Redirect flow

```dart
final authStatus = ref.read(authProvider).status;
final isAuth = authStatus == AuthStatus.authenticated;
final isLoading = authStatus == AuthStatus.initial ||
    authStatus == AuthStatus.loading;
```

លក្ខខណ្ឌ៖

```text
Auth loading + protected route -> stay/redirect to /
Unauthenticated + protected route -> /login
Authenticated + login route -> /home
Public route -> allow
```

ចំណុចសំខាន់៖ `/oauth2/callback` ត្រូវបានរាប់ជា auth route ដើម្បីឲ្យ web callback មានពេលអាន token មុន redirect។

## 6. Auth State ជាមួយ Riverpod

File [providers.dart](../mobile/lib/providers/providers.dart) មាន៖

```dart
enum AuthStatus {
  initial,
  authenticated,
  unauthenticated,
  loading,
}

class AuthState {
  final AuthStatus status;
  final User? user;
  final String? error;
}
```

### អត្ថន័យ status

| Status | អត្ថន័យ |
|---|---|
| `initial` | App មិនទាន់ពិនិត្យ token |
| `loading` | កំពុងធ្វើ auth operation |
| `authenticated` | មាន user និង token ត្រឹមត្រូវ |
| `unauthenticated` | គ្មាន session ឬ token invalid |

`authProvider` ជា `NotifierProvider`៖

```dart
final authProvider = NotifierProvider<AuthNotifier, AuthState>(
  AuthNotifier.new,
);
```

Screen ណាដែលប្រើ៖

```dart
final authState = ref.watch(authProvider);
```

នឹង rebuild នៅពេល auth state ផ្លាស់ប្តូរ។

## 7. App Startup និង Check Session

### Flow

```text
main()
  -> ProviderScope
  -> routerProvider
  -> authProvider build()
  -> AuthNotifier.checkAuth()
  -> read accessToken from secure storage
```

ក្នុង `AuthNotifier.build()`៖

```dart
Future.microtask(() => checkAuth());
return const AuthState();
```

`checkAuth()`៖

```dart
final token = await getAccessToken();
if (token == null) {
  state = const AuthState(
    status: AuthStatus.unauthenticated,
  );
  return;
}
```

បើមាន token វាហៅ៖

```dart
final response = await _dio.get(ApiConfig.me);
final user = User.fromJson(response.data['data']);
state = AuthState(
  status: AuthStatus.authenticated,
  user: user,
);
```

បើ `/auth/me` fail៖

```dart
await clearTokens();
state = const AuthState(
  status: AuthStatus.unauthenticated,
);
```

### Startup diagram

```text
App start
  -> read accessToken
  -> no token
       -> unauthenticated
       -> router allows public/login
  -> token exists
       -> GET /api/v1/auth/me
       -> success: authenticated + user
       -> failure: clear tokens + unauthenticated
```

## 8. Login Flow ពេញលេញ

### ជំហានទី 1: User បំពេញ form

File [login_screen.dart](../mobile/lib/screens/auth/login_screen.dart) ប្រើ៖

```dart
final _formKey = GlobalKey<FormState>();
final _emailCtrl = TextEditingController();
final _passwordCtrl = TextEditingController();
```

មុន request៖

```dart
if (!(_formKey.currentState?.validate() ?? false)) {
  return;
}
```

Validation ពិនិត្យ email និង password នៅ Frontend ដើម្បីឲ្យ user បាន feedback ភ្លាមៗ។

### ជំហានទី 2: Screen ហៅ AuthNotifier

```dart
final success = await notifier.login(
  email,
  _passwordCtrl.text,
);
```

### ជំហានទី 3: AuthNotifier ផ្ញើ Dio request

```dart
final response = await _dio.post(
  ApiConfig.login,
  data: {
    'email': email,
    'password': password,
  },
);
```

### ជំហានទី 4: Parse response

```dart
final authData = AuthData.fromJson(
  response.data['data'],
);
```

`AuthData` មាន៖

```text
accessToken
refreshToken
tokenType
expiresIn
user
```

### ជំហានទី 5: Save tokens

```dart
await saveTokens(
  accessToken: authData.accessToken,
  refreshToken: authData.refreshToken,
);
```

Token ត្រូវរក្សាទុកក្នុង `FlutterSecureStorage` មិនមែន `SharedPreferences` ទេ។

### ជំហានទី 6: Update state និង navigate

```dart
state = AuthState(
  status: AuthStatus.authenticated,
  user: authData.user,
);
```

នៅ screen៖

```dart
if (success) {
  context.go('/home');
}
```

### Login diagram

```text
LoginScreen
  -> validate form
  -> AuthNotifier.login()
  -> Dio POST /auth/login
  -> Backend verifies password
  -> AuthData.fromJson()
  -> save access + refresh token
  -> state = authenticated
  -> GoRouter -> /home
```

### Login error

បើ Dio បរាជ័យ៖

```dart
on DioException catch (e) {
  final apiError = ApiException.fromDioError(e);
  lastLoginErrorStatus = apiError.statusCode;
  state = state.copyWith(error: apiError.message);
  return false;
}
```

បើ status `403` និង message មាន `verify`៖

```text
LoginScreen
  -> resend verification code
  -> show message
  -> navigate /verify-email
```

## 9. Register និង Verify Email Flow

### Register

```text
RegisterScreen
  -> validate full name/email/password
  -> AuthNotifier.register()
  -> POST /api/v1/auth/register
  -> backend creates ROLE_CUSTOMER
  -> backend sends OTP
  -> navigate /verify-email
```

Code សំខាន់៖

```dart
final success = await ref.read(authProvider.notifier).register(
  _nameCtrl.text.trim(),
  email,
  _phoneCtrl.text.trim(),
  _passwordCtrl.text,
);
```

បើជោគជ័យ៖

```dart
context.push('/verify-email', extra: email);
```

### Verify email

```text
VerifyEmailScreen
  -> user enters 6-digit code
  -> AuthNotifier.verifyEmail(email, code)
  -> POST /api/v1/auth/verify-email
  -> backend marks emailVerified=true
  -> user returns to login
```

### Resend code

```dart
await _dio.post(
  ApiConfig.resendCode,
  data: {'email': email},
);
```

Frontend មិនគួរបង្កើត OTP ដោយខ្លួនឯងទេ។ OTP ត្រូវបង្កើត និង verify នៅ Backend។

## 10. Forgot Password Flow

### Request reset code

```text
ForgotPasswordScreen
  -> user enters email
  -> POST /auth/forgot-password
  -> backend sends OTP if account exists
  -> navigate /verify-reset-code
```

Router កំណត់៖

```dart
redirect: (context, state) =>
    state.extra is String ? null : '/forgot-password'
```

មានន័យថា បើ web reload ហើយបាត់ email នៅ `state.extra` វាត្រឡប់ទៅ forgot password។

### Reset password

```text
Verify reset code
  -> email + code
  -> /reset-password
  -> new password
  -> POST /auth/reset-password
  -> backend updates BCrypt password
  -> backend revokes refresh sessions
  -> navigate /login
```

## 11. Token Storage និង Security

File [api_client.dart](../mobile/lib/services/api_client.dart) មាន៖

```dart
const _storage = FlutterSecureStorage();

Future<String?> getAccessToken() =>
    _storage.read(key: 'accessToken');

Future<String?> getRefreshToken() =>
    _storage.read(key: 'refreshToken');
```

### Save token

```dart
Future<void> saveTokens({
  required String accessToken,
  required String refreshToken,
}) async {
  await _storage.write(
    key: 'accessToken',
    value: accessToken,
  );
  await _storage.write(
    key: 'refreshToken',
    value: refreshToken,
  );
}
```

### Clear token

```dart
Future<void> clearTokens() async {
  await _storage.delete(key: 'accessToken');
  await _storage.delete(key: 'refreshToken');
}
```

`SharedPreferences` ក្នុង LoginScreen ប្រើសម្រាប់ remembered email ប៉ុណ្ណោះ មិនមែនសម្រាប់ token ទេ។

## 12. Dio Request Flow

`dioProvider` បង្កើត Dio instance មួយ៖

```dart
final dioProvider = Provider<Dio>((ref) {
  final dio = Dio(BaseOptions(
    baseUrl: ApiConfig.baseUrl,
    connectTimeout: const Duration(seconds: 15),
    receiveTimeout: const Duration(seconds: 15),
  ));

  dio.interceptors.add(AuthInterceptor(dio));
  dio.interceptors.add(LogInterceptor(...));
  return dio;
});
```

### Request flow

```text
Screen/Provider
  -> ref.read(dioProvider)
  -> Dio builds URL from baseUrl + endpoint
  -> AuthInterceptor.onRequest()
  -> add Authorization header
  -> send HTTP request
```

`AuthInterceptor.onRequest()`៖

```dart
final token = await getAccessToken();
if (token != null) {
  options.headers['Authorization'] =
      'Bearer $token';
}
```

Endpoint public អាចមាន header ឬអត់ក៏បាន ប៉ុន្តែ protected endpoint ត្រូវការ header។

## 13. Access Token ផុតកំណត់ និង Auto Refresh

### Flow ពេញលេញ

```text
1. Screen sends API request with access token A
2. Backend returns 401
3. AuthInterceptor.onError() catches 401
4. Read refresh token R1
5. POST /auth/refresh with R1
6. Backend revokes R1 and returns A2 + R2
7. Save A2 and R2
8. Retry original request with A2
9. Return response to original screen
```

Code ស្នូល៖

```dart
if (err.response?.statusCode == 401 &&
    !_isRefreshing) {
  _isRefreshing = true;
  try {
    final refreshTk = await getRefreshToken();
    final response = await Dio(
      BaseOptions(baseUrl: ApiConfig.baseUrl),
    ).post(
      ApiConfig.refreshToken,
      data: {'refreshToken': refreshTk},
    );
    final data = response.data['data'];
    await saveTokens(
      accessToken: data['accessToken'],
      refreshToken: data['refreshToken'],
    );
  } finally {
    _isRefreshing = false;
  }
}
```

### Retry request

```dart
final opts = err.requestOptions;
if (opts.data is FormData) {
  opts.data = (opts.data as FormData).clone();
}
opts.headers['Authorization'] =
    'Bearer $newAccessToken';
handler.resolve(await _dio.fetch(opts));
```

`FormData` ត្រូវ clone ព្រោះ multipart body អាចត្រូវបានអាន/ប្រើម្តងរួចហើយ។

### Refresh failure

```text
refresh token missing/expired/revoked
  -> clearTokens()
  -> original request remains failed
  -> UI should send user to login
```

### Important concurrency note

`_isRefreshing` ក្នុង code បច្ចុប្បន្នជួយការពារ refresh ជាន់គ្នាក្នុង instance មួយ ប៉ុន្តែ request ផ្សេងទៀតដែលបាន `401` នៅពេលកំពុង refresh អាចត្រូវការរៀបចំ queue បន្ថែម ប្រសិនបើ app មាន concurrent requests ច្រើន។ Production app គួរប្រើ refresh lock/completer ដើម្បីឲ្យ request ទាំងអស់រង់ចាំ token ថ្មីតែមួយ។

## 14. Error Handling នៅ Flutter

`ApiException.fromDioError()` បម្លែង backend error ទៅ error ដែល UI អានបាន។

```dart
factory ApiException.fromDioError(
  DioException error,
) {
  if (error.response?.data is Map) {
    final data = error.response!.data as Map;
    final fieldErrors = data['fieldErrors'];
    return ApiException(
      fieldErrors is Map && fieldErrors.isNotEmpty
          ? fieldErrors.values.first.toString()
          : data['message']?.toString()
              ?? 'Something went wrong',
      statusCode: error.response?.statusCode,
    );
  }
  ...
}
```

### UI response តាម status

| Status | Flutter គួរធ្វើអ្វី |
|---:|---|
| `400` | បង្ហាញ validation error |
| `401` | Interceptor refresh ម្តង; បើ fail logout |
| `403` | បង្ហាញ no permission ឬ verify email |
| `404` | បង្ហាញ empty/not found state |
| `409` | បង្ហាញ conflict ដូចជា email ស្ទួន |
| timeout | បង្ហាញ connection timeout |
| connection error | បង្ហាញ no internet |

កុំបង្ហាញ raw exception ឬ stack trace ទៅ user។

## 15. Models: JSON ទៅ Dart Object

File [models.dart](../mobile/lib/models/models.dart) មាន model សម្រាប់ response របស់ Backend។

### User model

```dart
class User {
  final int id;
  final String fullName;
  final String email;
  final List<String> roles;

  factory User.fromJson(
    Map<String, dynamic> json,
  ) {
    return User(
      id: json['id'] ?? 0,
      fullName: json['fullName'] ?? '',
      email: json['email'] ?? '',
      roles: (json['roles'] as List?)
          ?.map((e) => e.toString())
          .toList() ?? [],
    );
  }
}
```

### AuthData model

```dart
class AuthData {
  final String accessToken;
  final String refreshToken;
  final String tokenType;
  final int expiresIn;
  final User user;
}
```

### Product model

Product អាន៖

```text
id, name, description, price
originalPrice, discountPercent
stockQuantity, inStock
galleryUrls, optionNames, variants
rating, reviewCount, likeCount, liked
```

Flow ទូទៅ៖

```text
JSON response
  -> response.data['data']
  -> Product.fromJson()
  -> Product object
  -> ConsumerWidget rebuild
```

កុំប្រើ `Map<String, dynamic>` ទូទាំង UI ព្រោះ model ជួយ type safety និងអាន code ងាយ។

## 16. Riverpod Data Provider Flow

ឧទាហរណ៍ categories៖

```dart
final categoriesProvider =
    FutureProvider<List<Category>>((ref) async {
  final dio = ref.watch(dioProvider);
  final response = await dio.get(
    ApiConfig.categories,
    queryParameters: {
      'page': 0,
      'size': 50,
      'sort': 'name,asc',
    },
  );
  final page = response.data['data'];
  return (page['content'] as List)
      .map((e) => Category.fromJson(e))
      .toList();
});
```

### UI ប្រើ provider

```dart
final categories = ref.watch(categoriesProvider);

return categories.when(
  loading: () => const CircularProgressIndicator(),
  error: (error, stack) => Text('Failed to load'),
  data: (items) => CategoryList(items: items),
);
```

`FutureProvider` មាន state 3 សំខាន់៖

```text
loading -> API កំពុងរត់
data    -> បាន response
error   -> request fail
```

## 17. Current User និង Cache Isolation

```dart
final currentUserIdProvider = Provider<int?>((ref) {
  return ref.watch(
    authProvider.select(
      (auth) => auth.status == AuthStatus.authenticated
          ? auth.user?.id
          : null,
    ),
  );
});
```

Provider របស់ cart, order, wishlist និង address គួរតាមដាន `currentUserIdProvider`។

### ហេតុអ្វីសំខាន់?

```text
Customer A logout
  -> Customer B login
  -> cached cart/order របស់ A ត្រូវ drop
  -> fetch data របស់ B ថ្មី
```

បើមិន drop cache អ្នកប្រើ B អាចឃើញ data របស់ A នៅ UI។

## 18. Home និង Main Shell Flow

### Splash

```text
SplashScreen
  -> watch authProvider
  -> checkAuth finishes
  -> authenticated/unauthenticated
  -> navigate /home
```

`SplashScreen` បង្ហាញ loading ខណៈ app ពិនិត្យ session។

### MainShell

File [main_shell.dart](../mobile/lib/screens/main_shell.dart) មើល cart state៖

```dart
final cart = ref.watch(cartProvider);
```

ហើយបង្ហាញ `cart.totalQuantity` ជា badge។ ពេល cart state ផ្លាស់ប្តូរ bottom navigation rebuild ដោយស្វ័យប្រវត្តិ។

## 19. Product Browse Flow

```text
ProductsScreen
  -> watch products provider
  -> GET /api/v1/products
  -> parse PageResponse<Product>
  -> show product cards
```

Query parameters អាចមាន៖

```text
search
categoryId
minPrice
maxPrice
page
size
sort
```

### Product detail

```text
ProductsScreen tap card
  -> context.push('/products/:id')
  -> ProductDetailScreen reads id
  -> GET /api/v1/products/{id}
  -> show gallery, variants, stock, rating
```

### Like/wishlist

```text
tap like
  -> POST /api/v1/products/{productId}/like
  -> update liked/likeCount
  -> invalidate/refetch wishlist and product
```

Like endpoint ត្រូវការ access token។ Product browse អាច public ប៉ុន្តែ like មិនអាច anonymous បានទេ។

## 20. Cart Flow

### Add item

```text
ProductDetailScreen
  -> choose variant
  -> choose quantity
  -> POST /api/v1/cart/items
  -> cartProvider refresh
  -> MainShell badge updates
```

### Update/remove

```text
CartScreen
  -> PUT /api/v1/cart/items/{itemId}
  -> DELETE /api/v1/cart/items/{itemId}
  -> GET /api/v1/cart
  -> rebuild cart UI
```

Frontend អាចបង្ហាញ price ប៉ុន្តែ Backend ជាអ្នក verify price និង stock ចុងក្រោយនៅ checkout។

## 21. Checkout និង Payment Flow

```text
CartScreen
  -> user taps checkout
  -> CheckoutScreen
  -> load addresses
  -> load delivery options
  -> optionally validate coupon
  -> submit checkout
  -> Order created
  -> choose payment method
```

Endpoint constants៖

```dart
static const String checkout =
    '$apiPrefix/orders/checkout';
static const String couponValidate =
    '$apiPrefix/coupons/validate';
static const String payments =
    '$apiPrefix/payments';
```

Payment flow៖

```text
POST /api/v1/payments/orders/{orderId}
  -> backend creates payment
  -> KHQR/card instructions
  -> PaymentsScreen polls/checks payment
  -> show paid/failed/pending
```

កុំសម្គាល់ order ជា paid តាម UI តែប៉ុណ្ណោះ។ Payment status ត្រូវទទួលពី Backend និង payment provider។

## 22. Order និង Invoice Flow

```text
OrdersScreen
  -> GET /api/v1/orders
  -> show order list
  -> tap order
  -> OrderDetailScreen
  -> GET /api/v1/orders/{id}
  -> show items, total, status
```

Tracking៖

```dart
ApiConfig.orderTracking(orderId)
```

Invoice៖

```dart
ApiConfig.orderInvoice(orderId)
```

App អាចប្រើ `pdf`, `printing` និង `share_plus` ដើម្បីបង្ហាញ/print/share invoice។

## 23. Profile និង Avatar Flow

### Load profile

```text
ProfileScreen
  -> authProvider.user
  -> GET /api/v1/me if refresh needed
```

### Update profile

```text
PersonalDetailsScreen
  -> edit name/phone
  -> PUT /api/v1/me
  -> parse User response
  -> authProvider state user updated
```

### Upload avatar

```text
pick image bytes
  -> POST /api/v1/me/avatar (multipart/form-data)
  -> receive public URL
  -> PUT /api/v1/me with profileImage URL
```

`uploadAvatar()` upload រូបសិន ហើយ return URL។ វាមិន update profile ដោយស្វ័យប្រវត្តិទេ; ត្រូវបញ្ជូន URL ទៅ `updateProfile()`។

## 24. Logout Flow

ក្នុង `AuthNotifier.logout()`៖

```text
1. Read refreshToken
2. POST /api/v1/auth/logout
3. clearTokens()
4. state = unauthenticated
5. GoRouter redirects protected routes to /login
```

Code concept៖

```dart
final refreshTk = await getRefreshToken();
if (refreshTk != null) {
  await _dio.post(
    ApiConfig.logout,
    data: {'refreshToken': refreshTk},
  );
}
await clearTokens();
state = const AuthState(
  status: AuthStatus.unauthenticated,
);
```

បើ logout API fail ក៏ត្រូវ clear local tokens ដែរ ដើម្បីកុំឲ្យ local user នៅសល់ session ចាស់។

## 25. Google/Facebook OAuth2 Flow

### Start OAuth

នៅ auth screen app ប្រើ `launchSocialAuth(context, provider, label)`។ Flow ទូទៅ៖

```text
1. User taps Google/Facebook
2. Flutter opens backend OAuth URL
3. Backend redirects to provider
4. User authenticates at provider
5. Provider redirects to Spring Boot
6. Backend issues access + refresh token
7. Backend redirects to /oauth2/callback
8. Flutter reads query tokens
9. Save tokens
10. checkAuth()
11. navigate /home
```

### OAuth callback

File [oauth2_callback_screen.dart](../mobile/lib/screens/auth/oauth2_callback_screen.dart) ទទួល៖

```dart
final String? accessToken;
final String? refreshToken;
final String? error;
```

បើមាន error៖

```text
show SnackBar
-> go /login
```

បើមាន token៖

```dart
await saveTokens(
  accessToken: widget.accessToken!,
  refreshToken: widget.refreshToken ?? '',
);
await ref.read(authProvider.notifier).checkAuth();
context.go('/home');
```

> Security note: code បច្ចុប្បន្នទទួល token តាម callback query parameters។ នៅ production គួរពិចារណា authorization code ឬ secure one-time exchange ដើម្បីកុំឲ្យ token បង្ហាញក្នុង URL history/logs។

## 26. Customer និង Admin Frontend Flow

### Customer

```text
login
  -> user.roles contains ROLE_CUSTOMER
  -> home/shop/cart/orders/profile
```

### Admin

Backend admin endpoints ត្រូវការ `ROLE_ADMIN`។ ក្នុង Flutter routing បច្ចុប្បន្ន route សំខាន់ៗគឺ storefront/customer routes។ មាន `mobile/lib/app/` ដែលមាន employee/GetX module ប៉ុន្តែត្រូវភ្ជាប់ admin API និង role guard ឲ្យច្បាស់ ប្រសិនបើប្រើជាផ្នែក admin។

គោលការណ៍ admin route៖

```dart
final isAdmin = user.roles.contains('ROLE_ADMIN');
if (!isAdmin) {
  context.go('/home');
}
```

ការត្រួតពិនិត្យនៅ Frontend គ្រាន់តែសម្រាប់ UX។ Backend ត្រូវត្រួតពិនិត្យ role ម្តងទៀតជានិច្ច។

## 27. Theme និង Language Flow

`theme_provider.dart` និង `language_provider.dart` ជា Riverpod providers។

```text
user changes theme/language
  -> provider state changes
  -> MaterialApp/screen rebuilds
  -> palette/text changes
```

ក្នុង screen៖

```dart
final language = ref.watch(appLanguageProvider);
final palette = context.palette;
```

`appText(language, 'login')` ជួយជ្រើស Khmer ឬ English label។

## 28. Loading, Empty និង Error UI

រាល់ API screen គួរមាន state ទាំងនេះ៖

```text
loading -> shimmer/progress indicator
success -> content
empty -> no data message/action
error -> error message + retry button
```

ឧទាហរណ៍ Riverpod៖

```dart
ref.watch(productsProvider).when(
  loading: () => const ProductShimmer(),
  error: (error, stack) => RetryView(
    onRetry: () => ref.invalidate(productsProvider),
  ),
  data: (products) => ProductGrid(products: products),
);
```

កុំបង្ហាញ blank screen នៅពេល network fail។ User គួរដឹងថាកំពុង loading, គ្មាន data ឬមាន error។

## 29. Flutter App Flow សរុប

```text
main.dart
  -> ProviderScope
  -> MaterialApp.router
  -> GoRouter
  -> AuthNotifier.checkAuth()

Unauthenticated:
  /login
    -> POST /auth/login
    -> save tokens
    -> authenticated
    -> /home

Authenticated:
  /home /shop /wishlist /cart /profile
    -> Riverpod providers
    -> Dio
    -> AuthInterceptor
    -> Spring Boot API

401:
  -> POST /auth/refresh
  -> save rotated tokens
  -> retry request

Business flow:
  product -> cart -> checkout -> payment -> order

Logout:
  -> revoke refresh token
  -> clear secure storage
  -> unauthenticated
  -> /login
```

## 30. បង្កើត Flutter Project ពីសូន្យ

### ជំហានទី 1: បង្កើត project

```powershell
flutter create ecomerce_shop
Set-Location .\ecomerce_shop
```

### ជំហានទី 2: បន្ថែម packages

```powershell
flutter pub add flutter_riverpod dio go_router
flutter pub add flutter_secure_storage shared_preferences
flutter pub add cached_network_image image_picker
flutter pub add url_launcher intl
```

### ជំហានទី 3: រៀបចំ folders

```powershell
New-Item -ItemType Directory -Force `
  lib\config, lib\models, lib\providers, `
  lib\services, lib\screens\auth, lib\widgets
```

### ជំហានទី 4: បង្កើត API config

```dart
class ApiConfig {
  static const apiPrefix = '/api/v1';
  static const login = '$apiPrefix/auth/login';
  static const refreshToken = '$apiPrefix/auth/refresh';
  static const me = '$apiPrefix/auth/me';
}
```

### ជំហានទី 5: បង្កើត secure token storage

```dart
const storage = FlutterSecureStorage();

Future<void> saveTokens(
  String accessToken,
  String refreshToken,
) async {
  await storage.write(
    key: 'accessToken',
    value: accessToken,
  );
  await storage.write(
    key: 'refreshToken',
    value: refreshToken,
  );
}
```

### ជំហានទី 6: បង្កើត Dio interceptor

```dart
class AuthInterceptor extends Interceptor {
  final Dio dio;

  AuthInterceptor(this.dio);

  @override
  void onRequest(
    RequestOptions options,
    RequestInterceptorHandler handler,
  ) async {
    final token = await getAccessToken();
    if (token != null) {
      options.headers['Authorization'] = 'Bearer $token';
    }
    handler.next(options);
  }
}
```

បន្ទាប់មកបន្ថែម refresh logic និង retry logic ដូចជំពូកទី 13។

### ជំហានទី 7: បង្កើត AuthNotifier

```dart
class AuthNotifier extends Notifier<AuthState> {
  @override
  AuthState build() => const AuthState();

  Future<bool> login(
    String email,
    String password,
  ) async {
    final response = await ref.read(dioProvider).post(
      ApiConfig.login,
      data: {
        'email': email,
        'password': password,
      },
    );
    final auth = AuthData.fromJson(response.data['data']);
    await saveTokens(
      auth.accessToken,
      auth.refreshToken,
    );
    state = AuthState(
      status: AuthStatus.authenticated,
      user: auth.user,
    );
    return true;
  }
}
```

### ជំហានទី 8: បង្កើត router guard

```dart
redirect: (context, state) {
  final auth = ref.read(authProvider);
  final protected = state.matchedLocation == '/cart';

  if (protected &&
      auth.status == AuthStatus.unauthenticated) {
    return '/login';
  }
  return null;
}
```

### ជំហានទី 9: បង្កើត LoginScreen

```dart
final ok = await ref
    .read(authProvider.notifier)
    .login(email, password);

if (ok && context.mounted) {
  context.go('/home');
}
```

### ជំហានទី 10: Run និង test

```powershell
flutter pub get
flutter analyze
flutter test
flutter run
```

សម្រាប់ Web៖

```powershell
flutter run -d chrome
```

សម្រាប់ Android៖

```powershell
flutter devices
flutter run -d <device-id>
```

## 31. Debugging Checklist

### App មិន start

```powershell
flutter doctor
flutter pub get
flutter clean
flutter pub get
```

### API connection fail

- ពិនិត្យ `ApiConfig.baseUrl`។
- Backend ត្រូវ run។
- Android physical device ត្រូវប្រើ host LAN IP។
- Android emulator អាចប្រើ `10.0.2.2`។
- ពិនិត្យ Android internet permission។
- ពិនិត្យ CORS សម្រាប់ Web។

### App redirect ទៅ login ជានិច្ច

```text
1. Check secure storage has accessToken
2. Check GET /api/v1/auth/me
3. Check token not expired
4. Check backend JWT_SECRET is unchanged
5. Check backend returned 401/403
```

### Login ជោគជ័យ ប៉ុន្តែ UI មិនទៅ home

- ពិនិត្យ `AuthStatus.authenticated` ត្រូវបាន set។
- ពិនិត្យ `context.go('/home')`។
- ពិនិត្យ GoRouter redirect មិន redirect ត្រឡប់ login។
- ពិនិត្យ response `data` parse ទៅ `AuthData` ត្រឹមត្រូវ។

### Refresh មិនដំណើរការ

- ពិនិត្យ refresh token ថ្មីត្រូវបាន save។
- កុំប្រើ refresh token ចាស់ក្រោយ rotation។
- ពិនិត្យ `/auth/refresh` មិនត្រូវបានផ្ញើតាម interceptor ដដែល។
- ពិនិត្យ `_isRefreshing` និង concurrent requests។

## 32. Testing Flutter Flow

### Unit test

សាក model parsing៖

```text
AuthData.fromJson parses token pair
User.fromJson parses roles
Product.fromJson parses variants
ApiException parses fieldErrors
```

### Provider test

```text
login success -> authenticated
login failure -> error message
logout -> unauthenticated
checkAuth without token -> unauthenticated
```

### Widget test

```text
Login form validates email
Register form validates password confirmation
loading button disables duplicate tap
error shows SnackBar
```

### Integration test

```text
start app
login
load home
open product
add cart item
checkout
view order
logout
```

## 33. Security Checklist សម្រាប់ Flutter

- [ ] Access/refresh token រក្សាទុកក្នុង secure storage។
- [ ] កុំដាក់ token ក្នុង `SharedPreferences`។
- [ ] កុំ log token ឬ password។
- [ ] កាត់បន្ថយ `LogInterceptor` នៅ production។
- [ ] ប្រើ HTTPS នៅ production។
- [ ] កុំដាក់ secret ក្នុង Flutter app; mobile app អាចត្រូវបាន reverse-engineer។
- [ ] Backend ជាអ្នក verify role និង price/stock ចុងក្រោយ។
- [ ] Refresh token ត្រូវ replace រាល់ពេល rotation។
- [ ] Clear token ពេល logout ឬ refresh fail។
- [ ] កុំ retry request ជារៀងរហូត។
- [ ] Validate file type/size មុន upload avatar។
- [ ] កុំទុក payment secret/API secret នៅក្នុង app។

## 34. Flutter Definition of Done

Flutter Frontend អាចចាត់ទុកថារួចរាល់នៅពេល៖

- App run បានលើ Web/Android/iOS target។
- API base URL ត្រឹមត្រូវតាម environment។
- Login/register/verify email ដំណើរការ។
- Access token ត្រូវបានបន្ថែមទៅ protected request។
- Refresh token auto-rotation និង retry ដំណើរការ។
- Refresh fail បញ្ជូន user ទៅ login និង clear storage។
- Router ការពារ cart/profile/orders។
- Customer អាច browse product, cart, checkout, payment និង order។
- Profile/avatar update ដំណើរការ។
- OAuth callback ដំណើរការ។
- Loading/empty/error UI មានគ្រប់ screen សំខាន់ៗ។
- Model parsing មាន type safety។
- `flutter analyze` និង tests pass។
- Production logs មិនបង្ហាញ credentials/tokens។

## 35. សេចក្តីសង្ខេបចុងក្រោយ

```text
Flutter app
  -> main.dart
  -> ProviderScope
  -> GoRouter + AuthNotifier
  -> Login/Register screen
  -> Dio API client
  -> Secure token storage
  -> Spring Boot Backend

Every protected request:
  -> read access token
  -> add Bearer header
  -> send API
  -> on 401 refresh pair
  -> retry once

Every user action:
  -> Screen collects input
  -> Provider/Notifier handles state
  -> Dio calls endpoint
  -> Model parses JSON
  -> Riverpod rebuilds UI
```

ចំណុចសំខាន់បំផុតគឺ៖ **Screen មិនគួរដាក់ business logic និង token logic ដោយផ្ទាល់ច្រើនទេ**។ Screen គួរទទួល input និងបង្ហាញ state; `AuthNotifier`, providers និង `api_client.dart` គួរគ្រប់គ្រង state/API; Backend គួរជាអ្នកសម្រេច authentication, authorization, price និង data ownership ចុងក្រោយ។

## 36. ផែនទី Code Flutter ទាំងមូល

តារាងនេះជួយឲ្យអ្នកដឹងថាត្រូវបើក file ណា ពេលចង់កែ feature មួយ៖

| តម្រូវការ | Files សំខាន់ |
|---|---|
| App ចាប់ផ្តើម | `lib/main.dart`, `lib/config/router.dart` |
| API URL | `lib/config/api_config.dart` |
| HTTP/token/error | `lib/services/api_client.dart` |
| Login/register/session | `lib/providers/providers.dart`, `lib/screens/auth/*` |
| Data model | `lib/models/models.dart` |
| Product/shop | `lib/providers/providers.dart`, `lib/screens/product/*`, `lib/screens/home/home_screen.dart` |
| Cart | `lib/providers/providers.dart`, `lib/screens/cart/cart_screen.dart` |
| Checkout/payment | `lib/screens/checkout/checkout_screen.dart`, `lib/screens/payments/payments_screen.dart` |
| Order | `lib/screens/orders/*`, `lib/providers/providers.dart` |
| Profile | `lib/screens/profile/*` |
| Theme | `lib/config/theme.dart`, `lib/providers/theme_provider.dart` |
| Language | `lib/providers/language_provider.dart` |
| Reusable UI | `lib/widgets/common_widgets.dart`, `lib/widgets/auth_widgets.dart` |
| Drawer/settings | `lib/widgets/app_drawer.dart` |
| Employee demo/module | `lib/employee_main.dart`, `lib/app/*` |

Flow ទូទៅគឺ៖

```text
Screen
  -> Provider/Notifier
  -> Dio service
  -> Backend API
  -> JSON
  -> Model.fromJson()
  -> Provider state
  -> Screen rebuild
```

## 37. Dart និង Flutter Concepts ដែលប្រើក្នុង Project

### `StatelessWidget`

ប្រើពេល UI មិនមាន local mutable state៖

```dart
class ProductCard extends StatelessWidget {
  final Product product;

  const ProductCard({
    super.key,
    required this.product,
  });

  @override
  Widget build(BuildContext context) {
    return Text(product.name);
  }
}
```

### `StatefulWidget`

ប្រើពេល screen មាន form, loading, tab, scroll ឬ local state៖

```dart
class LoginScreen extends ConsumerStatefulWidget {
  const LoginScreen({super.key});

  @override
  ConsumerState<LoginScreen> createState() =>
      _LoginScreenState();
}
```

### `ConsumerWidget`

ប្រើពេល widget ត្រូវអាន Riverpod state៖

```dart
class MainShell extends ConsumerWidget {
  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final cart = ref.watch(cartProvider);
    return Text('${cart.totalQuantity}');
  }
}
```

### `ConsumerStatefulWidget`

ជាការរួមបញ្ចូល StatefulWidget និង Riverpod៖

```dart
class CheckoutScreen extends ConsumerStatefulWidget {
  const CheckoutScreen({super.key});

  @override
  ConsumerState<CheckoutScreen> createState() =>
      _CheckoutScreenState();
}
```

ក្នុង `ConsumerState` អាចប្រើ `ref.watch()` និង `ref.read()`។

### `ref.watch()` និង `ref.read()`

```text
ref.watch(provider)
  -> rebuild widget/notifier ពេល state ផ្លាស់ប្តូរ

ref.read(provider)
  -> អាន/ហៅ method ម្តង ដោយមិន rebuild
```

ប្រើ `watch` សម្រាប់ UI ដែលត្រូវ update។ ប្រើ `read` សម្រាប់ button action ដូចជា login, logout, add cart។

### `mounted`

បន្ទាប់ពី `await` ត្រូវពិនិត្យ៖

```dart
if (!mounted) return;
```

ដើម្បីកុំឲ្យ `setState()` ឬ navigation លើ widget ដែលបាន dispose រួច។

## 38. `models.dart`: ពន្យល់ Model ទាំងអស់

Model គឺជាស្រទាប់បម្លែង JSON response ពី Java DTO ទៅ typed Dart object។

### User និង Auth

```text
User       -> profile, roles, provider, enabled
AuthData   -> accessToken, refreshToken, expiresIn, user
```

`User.roles` ប្រើសម្រាប់ UI decision ដូចជា show admin menu ប៉ុន្តែ backend នៅតែជាអ្នកសម្រេចសិទ្ធិចុងក្រោយ។

### Catalog

```text
Category
Product
ProductVariant
PageData<T>
```

`Product` មាន variant list, gallery, price, discount, stock, rating និង liked state។ `ProductVariant` ប្រើពេល product មាន size/color ឬ option ផ្សេងៗ។

`PageData<T>` បកស្រាយ Spring `PageResponse`៖

```text
content
page
size
totalElements
totalPages
last
```

### Shopping

```text
CartItem -> item ក្នុង cart
Cart     -> items, subtotal, delivery/total summary
Address  -> shipping address
DeliveryOption -> delivery method និង fee
```

### Order/Payment

```text
Order
OrderItem
OrderTracking
OrderTrackingEvent
Invoice
InvoiceLine
PaymentData
KhqrData
```

`OrderTracking` គ្រប់គ្រង shipment timeline។ `Invoice` ប្រើបង្កើត PDF។ `PaymentData` និង `KhqrData` ប្រើសម្រាប់ KHQR/card payment status និង QR information។

### Store/engagement

```text
HeroSlide
AppNotification
Review
ReviewSummary
ProductLike
```

រាល់ model មាន `fromJson()` ដើម្បីបម្លែង response។ បើ backend ប្តូរ field name ត្រូវកែ model និង test parsing ជាមួយគ្នា។

## 39. Providers ទាំងអស់ក្នុង `providers.dart`

### Authentication providers

```text
authProvider
currentUserIdProvider
```

`currentUserIdProvider` ជា dependency របស់ cart/order/wishlist providers។ ពេល user id ប្តូរ provider ដែលពឹង user data នឹង reload។

### Catalog providers

```text
categoriesProvider
productFilterProvider
productsProvider
paginatedProductsProvider
homeProductsProvider
productDetailProvider(productId)
```

`productFilterProvider` រក្សា search/category/price/page។ `paginatedProductsProvider` មាន load first page និង load more។ `productDetailProvider` ជា `FutureProvider.family` ដែលទទួល product id។

### Shopping providers

```text
cartProvider
addressesProvider
deliveryOptionsProvider
```

`cartProvider` ជា `NotifierProvider` ព្រោះវាត្រូវមាន methods ដូចជា fetch, update quantity, remove និង clear។ addresses/delivery options ជា `FutureProvider` ព្រោះវាអាន data។

### Order/payment providers

```text
ordersProvider
orderDetailProvider(orderId)
orderTrackingProvider(orderId)
orderInvoiceProvider(orderId)
paymentsProvider
```

`family` មានន័យថា cache ដាច់ដោយ id៖ order 1 និង order 2 មិនច្រឡំគ្នា។

### Engagement providers

```text
heroSlidesProvider
notificationsProvider
unreadCountProvider
reviewsProvider(productId)
reviewSummaryProvider(productId)
wishlistProvider
wishlistPageProvider
```

## 40. Product Filter និង Pagination Flow

### Change filter

```text
User searches "phone"
  -> ProductFilterNotifier.state = filter
  -> paginatedProductsProvider listens
  -> fetchFirstPage()
  -> GET /products?page=0&search=phone
  -> replace products list
```

### Load more

```dart
if (state.isLoading ||
    state.isLoadingMore ||
    !state.hasMore) {
  return;
}
```

ការពារកុំឲ្យ scroll event បញ្ជូន request ច្រើនដង។

បន្ទាប់ពី response៖

```dart
final combined = [
  ...state.products,
  ...pageData.content,
];
final uniqueMap = {
  for (var p in combined) p.id: p,
};
```

`uniqueMap` ការពារ product duplicate ពេល page ត្រួតគ្នា ឬ refresh ពេល scroll។

## 41. Home Screen Flow

File [home_screen.dart](../mobile/lib/screens/home/home_screen.dart) ជា dashboard របស់ storefront។

វាអាន៖

```text
authProvider
heroSlidesProvider
categoriesProvider
homeProductsProvider
cartProvider
unreadCountProvider
paginatedProductsProvider
```

UI section សំខាន់ៗ៖

```text
header/user greeting
notification badge
hero carousel
category list
popular/new products
product grid
cart badge
```

ពេល user pull-to-refresh៖

```text
refresh home providers
fetch cart again if authenticated
reload products/categories/slides
```

បើ user មិន authenticated app នៅតែអាចបង្ហាញ catalog public ប៉ុន្តែ cart/like/profile ត្រូវការចូល។

## 42. Product Screen និង Product Detail ពេញលេញ

### Product list

```text
ProductsScreen
  -> watch paginatedProductsProvider
  -> show loading shimmer
  -> show ProductCard grid
  -> scroll bottom
  -> notifier.loadMore()
```

### Product detail

```text
ProductDetailScreen(productId)
  -> productDetailProvider(productId)
  -> show image gallery
  -> select variant
  -> calculate selected price/stock
  -> choose quantity
  -> add to cart
```

Product detail ក៏អាន៖

```text
reviewsProvider(productId)
reviewSummaryProvider(productId)
wishlistProvider
authProvider
```

បើ anonymous user ចុច like/review app គួរបញ្ជូនទៅ login។ Backend ក៏នឹងការពារ endpoint ម្តងទៀត។

## 43. Wishlist និង Like Flow

```text
tap WishlistButton
  -> check auth status
  -> POST /api/v1/products/{id}/like
  -> backend toggles relation
  -> update local liked map
  -> update likeCount
```

`WishlistNotifier` រក្សា `Map<int, bool>` ដែល key ជា product id។ វាអាចធ្វើ optimistic UI ប៉ុន្តែបើ API fail ត្រូវ rollback ឬ refetch។

Wishlist page៖

```text
wishlistProvider
  -> wishlistPageProvider
  -> GET /api/v1/me/likes
  -> list liked products
```

## 44. Cart Provider ពន្យល់តាម Method

`CartNotifier` មាន responsibility ដូចនេះ៖

```text
fetchCart()
addItem(product/variant, quantity)
updateQuantity(itemId, quantity)
removeItem(itemId)
clearCart()
```

Flow `fetchCart()`៖

```text
GET /api/v1/cart
  -> Cart.fromJson()
  -> state = cart
  -> MainShell badge updates
```

Flow `updateQuantity()`៖

```text
user taps plus/minus
  -> validate quantity > 0
  -> PUT /api/v1/cart/items/{id}
  -> fetch/replace cart
  -> calculate totalQuantity
```

បើ quantity ក្លាយជា 0 code អាចប្រើ `removeItem()` ជំនួស update។

## 45. Checkout Screen ពន្យល់តាមដំណាក់កាល

`CheckoutScreen` អាន៖

```dart
final cart = ref.watch(cartProvider);
final addressesAsync = ref.watch(addressesProvider);
final deliveryOptionsAsync =
    ref.watch(deliveryOptionsProvider);
```

### UI state

```text
cart empty -> cannot submit
addresses loading -> show loading
delivery loading -> show loading
data ready -> allow selection
```

### Apply coupon

```text
enter coupon code
  -> POST /api/v1/coupons/validate
  -> display discount
  -> backend recalculates again at checkout
```

Coupon preview មិនមែនជាការធានាថា order នឹងបាន discount ទេ។ Backend ត្រូវ validate នៅពេល checkout ម្តងទៀត។

### Submit checkout

```text
select address
select delivery option
select payment method
  -> build payload
  -> POST /api/v1/orders/checkout
  -> receive order
  -> refresh cart
  -> start payment
```

### Payment polling

```text
create payment
  -> show KHQR/card information
  -> call payment check periodically
  -> stop when paid/failed/expired
  -> navigate order detail
```

ត្រូវបញ្ឈប់ Timer/polling នៅ `dispose()` ឬពេល status final ដើម្បីកុំឲ្យ memory leak និង request មិនចាំបាច់។

## 46. Orders, Tracking និង Invoice

### Orders list

```text
OrdersScreen
  -> ordersProvider
  -> GET /api/v1/orders
  -> map List<Order>
  -> show status/total/date
```

### Detail

```text
OrderDetailScreen(orderId)
  -> orderDetailProvider(orderId)
  -> GET /orders/{id}
  -> show items/payment/shipping
```

### Tracking

```text
OrderTrackingSection
  -> orderTrackingProvider(order.id)
  -> GET /orders/{id}/tracking
  -> render timeline
```

### Invoice

```text
tap View Invoice
  -> orderInvoiceProvider(orderId)
  -> GET /orders/{id}/invoice
  -> build PDF using pdf package
  -> print/share using printing/share_plus
```

Order cancel និង payment action ត្រូវ refresh order detail បន្ទាប់ពី API success ដើម្បីកុំឲ្យ UI បង្ហាញ status ចាស់។

## 47. Notifications Flow

```text
Home/AppDrawer
  -> unreadCountProvider
  -> GET /api/v1/notifications/unread-count
  -> show badge

NotificationsScreen
  -> notificationsProvider
  -> GET /api/v1/notifications
  -> tap notification
  -> PATCH /notifications/{id}/read
  -> navigate to link
```

ពេល read all៖

```text
PATCH /api/v1/notifications/read-all
  -> invalidate notificationsProvider
  -> invalidate unreadCountProvider
```

## 48. Profile Screen និង Drawer

### Profile

`ProfileScreen` បង្ហាញ៖

```text
user name/email/avatar
orders shortcut
addresses
change password
theme/language
logout
```

### Drawer

`AppDrawer` ជា navigation menu ដែលប្រើ `context.go()` ឬ `context.push()`។ វាអាន language/theme/auth state ដើម្បីបង្ហាញ៖

```text
profile header
home/shop/orders
notifications
settings
language selector
theme selector
logout
```

`Drawer` មិនគួរធ្វើ API logic ដោយខ្លួនឯងច្រើនទេ។ វាគួរហៅ notifier ឬ navigate ទៅ screen ដែលមាន responsibility។

## 49. Reusable Widgets ទាំងអស់

ក្នុង `common_widgets.dart`៖

```text
WishlistButton    -> like toggle
ProductCard       -> product preview
CategoryChip      -> category filter
OrderStatusBadge  -> order status color/text
ShimmerLoading    -> loading placeholder
EmptyState        -> no-data state
GradientButton    -> primary action
AppBackButton     -> standard back action
CartIconButton    -> cart navigation + badge
```

ក្នុង `auth_widgets.dart`៖

```text
AuthStepScaffold
AuthStepMessage
AuthIllustration
AuthTextField
AuthDivider
SocialAuthButton
GoogleLogo
FacebookLogo
```

គោលបំណងរបស់ reusable widget គឺកុំឲ្យ login/register/product screen សរសេរ UI ដូចគ្នាស្ទួន។

## 50. Theme និង Palette ពេញលេញ

File [theme.dart](../mobile/lib/config/theme.dart) មាន៖

```text
AppColors
AppThemeStyle
AppPalette
AppTheme
AppSpacing
AppRadius
```

`AppThemeStyle` គ្រប់គ្រង style ដែល user ជ្រើស។ `AppPalette` ជា `ThemeExtension` ដើម្បីអាន custom colors តាម៖

```dart
final palette = context.palette;
```

`ThemeStyleNotifier`៖

```text
build()
  -> return default theme
  -> load saved theme asynchronously

setTheme(style)
  -> state = style
  -> save style.id to SharedPreferences
```

វាមិនប្រើ secure storage ព្រោះ theme មិនមែន secret។

## 51. Language Provider

`language_provider.dart` រក្សា language state និងការរក្សាទុក preference។ Screen ប្រើ៖

```dart
final language = ref.watch(appLanguageProvider);
Text(appText(language, 'login'));
```

Flow៖

```text
select Khmer/English
  -> provider state changes
  -> all watching widgets rebuild
  -> save preference
```

ពេលបន្ថែម label ថ្មី ត្រូវបន្ថែម key ទាំង Khmer និង English ដើម្បីកុំឲ្យ UI បង្ហាញ key ដើម។

## 52. Auth Screens ទាំងអស់

| Screen | Function |
|---|---|
| `LoginScreen` | login, remember email, OAuth, forgot password |
| `RegisterScreen` | validate form និង create customer |
| `VerifyEmailScreen` | verify/resend OTP |
| `ForgotPasswordScreen` | request reset code |
| `ResetPasswordScreen` | set new password |
| `OAuth2CallbackScreen` | receive provider tokens/error |

### Lifecycle ដែលត្រូវយល់

```text
initState()
  -> load initial data/listeners

build()
  -> render current state

dispose()
  -> dispose TextEditingController/timer/listener
```

កុំភ្លេច dispose controllers៖

```dart
@override
void dispose() {
  _emailCtrl.dispose();
  _passwordCtrl.dispose();
  super.dispose();
}
```

## 53. Employee Module: App ទីពីររបស់ Flutter

Project មាន entry point បន្ថែម៖

[employee_main.dart](../mobile/lib/employee_main.dart)

Run ដោយ៖

```powershell
flutter run -t lib/employee_main.dart
```

វាមិនប្រើ `MaterialApp.router` និង Riverpod storefront ទេ។ វាប្រើ៖

```text
GetMaterialApp
GetX routes
GetX bindings
GetX controller
Repository
Provider
```

### Employee startup flow

```text
employee_main.dart
  -> GetMaterialApp
  -> initialBinding: AppBinding()
  -> AppPages.initial = '/'
  -> EmployeeListScreen
```

### AppBinding

```dart
Get.lazyPut<EmployeeProvider>(
  () => EmployeeProvider(),
  fenix: true,
);
Get.lazyPut<EmployeeRepository>(
  () => EmployeeRepository(
    Get.find<EmployeeProvider>(),
  ),
  fenix: true,
);
Get.lazyPut<EmployeeController>(
  () => EmployeeController(
    Get.find<EmployeeRepository>(),
  ),
  fenix: true,
);
```

`lazyPut` មានន័យថា dependency បង្កើតនៅពេលត្រូវប្រើ។ `fenix: true` អនុញ្ញាតឲ្យ GetX បង្កើតឡើងវិញបន្ទាប់ពី dispose។

### Employee data flow

```text
EmployeeListScreen
  -> EmployeeController
  -> EmployeeRepository
  -> EmployeeProvider
  -> mock in-memory List<EmployeeModel>
```

> ចំណាំ៖ `EmployeeProvider` បច្ចុប្បន្នជា mock provider មាន list ក្នុង memory មិនមែន Backend API ពិតទេ។ បិទ app ឬ restart app ទិន្នន័យថ្មីនឹងបាត់។

### Employee CRUD

```text
fetchEmployees()
  -> provider.getEmployees()
  -> employees.value = result

createEmployee()
  -> validate form
  -> read TextEditingControllers
  -> repository.createEmployee()
  -> provider adds item
  -> fetch list
  -> clear form
  -> Get.back()

updateEmployee(id)
  -> read form
  -> provider replaces item
  -> reload list

deleteEmployee(id)
  -> provider removes item
  -> reload list
```

GetX observable fields៖

```dart
final employees = <EmployeeModel>[].obs;
final isLoading = false.obs;
final isSaving = false.obs;
final errorMessage = ''.obs;
```

Screen ដែលប្រើ `Obx()` នឹង rebuild ពេល `.value` ផ្លាស់ប្តូរ។

## 54. Employee Model និង Mock Provider

`EmployeeModel` មាន៖

```text
id
name
position
department
salary
phone
email
imageUrl
createdAt
```

`toJson()` សម្រាប់បញ្ជូនទៅ API អនាគត។ `fromJson()` សម្រាប់ parse response អនាគត។ បច្ចុប្បន្ន provider ប្រើ `copyWith()` ដើម្បីបង្កើត object ថ្មីពេល create/update។

### Mock behavior

```dart
Future<void> _delay() =>
    Future.delayed(const Duration(milliseconds: 800));
```

Delay នេះធ្វើ simulation ដូច network request ដើម្បីឲ្យ loading UI អាចសាកល្បងបាន។

ពេលប្តូរទៅ Backend ពិត៖

```text
EmployeeProvider
  -> inject Dio
  -> GET /admin/employees
  -> POST /admin/employees
  -> PUT /admin/employees/{id}
  -> DELETE /admin/employees/{id}
```

ត្រូវបន្ថែម admin JWT និង error handling។ កុំទុក salary/employee data ជា mock នៅ production។

## 55. GetX Employee Routes និង Screens

`AppPages.routes` កំណត់៖

```text
/                -> EmployeeListScreen
/employee/add    -> EmployeeFormScreen
/employee/edit   -> EmployeeFormScreen
```

`EmployeeFormScreen` អាន `selectedEmployee` ដើម្បីសម្រេចថា form ជា create ឬ edit។ `Get.back()` ត្រឡប់ទៅ list បន្ទាប់ពី save។

Validation នៅ controller៖

```text
validateRequired()
validateSalary()
validateEmail()
```

Controller បង្ហាញ success/failure ដោយ `Get.snackbar()`។ នៅពេលភ្ជាប់ Backend ពិត គួរបម្លែង exception ទៅ message ដែលមានសុវត្ថិភាព មិនបង្ហាញ raw stack trace។

## 56. Riverpod និង GetX នៅក្នុង Project ដូចម្តេច?

Project មាន state management ពីរ៖

```text
Storefront customer app -> Riverpod
Employee module          -> GetX
```

កុំលាយ pattern ដោយគ្មានមូលហេតុ៖

- Screen ក្នុង storefront ប្រើ `ref.watch/ref.read`។
- Screen ក្នុង employee module ប្រើ `Get.find`, `Obx`, `Get.to`។
- Auth token/API client របស់ storefront មិនត្រូវបានភ្ជាប់ទៅ mock employee provider ដោយស្វ័យប្រវត្តិទេ។

បើត្រូវបង្រួម architecture អនាគត អាច migrate employee module ទៅ Riverpod ឬបង្កើត API repository ស្របតែមួយ ប៉ុន្តែត្រូវធ្វើជាដំណាក់កាល និង test រាល់ route។

## 57. Complete User Story: Customer ទិញទំនិញ

```text
1. App starts
2. AuthNotifier checks secure token
3. User logs in or continues public browsing
4. HomeScreen loads slides/categories/products
5. User opens ProductDetailScreen
6. User chooses variant and quantity
7. CartNotifier sends add item
8. MainShell updates cart badge
9. User opens CartScreen
10. CheckoutScreen loads address/delivery
11. User applies coupon
12. Backend validates checkout
13. Payment is created
14. Flutter polls/checks payment
15. OrdersScreen shows order
16. User views tracking/invoice
17. User logs out
```

## 58. Complete User Story: App Restart និង Token Refresh

```text
1. User closes app
2. accessToken/refreshToken remain in secure storage
3. User opens app
4. AuthNotifier.checkAuth()
5. GET /auth/me uses access token
6. If valid -> authenticated
7. If expired -> Dio receives 401
8. AuthInterceptor sends refresh token
9. Backend rotates refresh token
10. Flutter saves new pair
11. Original /auth/me request retries
12. User stays signed in
```

បើ refresh token expired/revoked៖

```text
clearTokens()
  -> unauthenticated
  -> GoRouter sends user to /login
```

## 59. Common Flutter Mistakes ក្នុង Project

### Mistake 1: Token ដាក់ក្នុង SharedPreferences

កុំធ្វើ៖

```dart
prefs.setString('accessToken', token);
```

ប្រើ `FlutterSecureStorage` សម្រាប់ token។

### Mistake 2: រំលង `mounted`

បន្ទាប់ពី `await` ត្រូវពិនិត្យ `mounted` មុន `setState`/navigation។

### Mistake 3: កុំ refresh provider បន្ទាប់ពី mutation

បន្ទាប់ពី add cart, like, cancel order ឬ read notification ត្រូវ update/invalidate provider ដែលពាក់ព័ន្ធ។

### Mistake 4: Client គណនា price ជាចុងក្រោយ

UI អាច preview total ប៉ុន្តែ Backend ត្រូវគណនាចុងក្រោយ។

### Mistake 5: Refresh token ចាស់

Backend rotation ប្តូរ R1 ទៅ R2។ Flutter ត្រូវ save R2 រាល់ពេល។

### Mistake 6: Concurrent refresh

Request ច្រើនបាន 401 ក្នុងពេលតែមួយអាចប្រើ R1 ច្រើនដង។ ត្រូវមាន lock/queue។

### Mistake 7: Employee mock ត្រូវយល់ថាជា API ពិត

Employee provider បច្ចុប្បន្នគ្រាន់តែ in-memory list។ វាមិន sync ជាមួយ Spring Backend ទេ។

## 60. Flutter Code Review Checklist

ពេល review ឬកែ Flutter code ត្រូវពិនិត្យ៖

```text
[ ] Widget type ត្រឹមត្រូវ (Stateless/Stateful/Consumer)
[ ] Controller និង timer ត្រូវបាន dispose
[ ] ref.watch និង ref.read ប្រើត្រឹមត្រូវ
[ ] API endpoint មកពី ApiConfig
[ ] Token មិន log
[ ] 401 refresh មិន loop
[ ] New refresh token ត្រូវ save
[ ] Error/empty/loading state មាន
[ ] Provider invalidated ក្រោយ mutation
[ ] currentUserId បំបែក cache របស់ user
[ ] Model.fromJson handles null/missing fields
[ ] Backend ជាអ្នក verify role/price/stock
[ ] Navigation route មាន redirect rule
[ ] Form validation មាន frontend និង backend
[ ] Upload/polling/timer cleanup
[ ] Flutter analyze/test pass
```

## 61. Run និង Validate Code ទាំងមូល

ពី folder `mobile`៖

```powershell
Set-Location .\mobile
flutter pub get
flutter analyze
flutter test
```

Run storefront៖

```powershell
flutter run
```

Run employee module៖

```powershell
flutter run -t lib/employee_main.dart
```

Build Android៖

```powershell
flutter build apk
```

Build Web៖

```powershell
flutter build web
```

## 62. សេចក្តីសង្ខេប៖ អាន Flutter Code តាមលំដាប់

បើអ្នកចង់យល់ code ទាំងមូល សូមអានតាមលំដាប់នេះ៖

```text
1. pubspec.yaml       -> packages
2. main.dart          -> app entry
3. api_config.dart    -> backend endpoints
4. api_client.dart    -> Dio/token/error
5. models.dart        -> JSON data shapes
6. providers.dart     -> state and API calls
7. router.dart        -> navigation/guards
8. auth screens       -> login/session
9. home/product       -> catalog
10. cart/checkout     -> shopping
11. orders/payments   -> post-checkout
12. profile/drawer    -> account/settings
13. widgets           -> reusable UI
14. theme/language    -> presentation settings
15. employee_main     -> separate GetX module
16. tests/analyze     -> validation
```

ចំណុចសំខាន់៖ Frontend គឺជាអ្នកប្រមូល input, បង្ហាញ state និងហៅ API។ វាមិនមែនជាកន្លែងសម្រេចសុវត្ថិភាពចុងក្រោយទេ។ JWT, role, ownership, stock, price និង payment status ត្រូវបាន verify ម្តងទៀតនៅ Spring Boot Backend។
