# WhatTheFood – Tài liệu Workflow (Frontend, Backend, Use cases)

> Tài liệu được viết bằng cách đọc mã nguồn trong thư mục `SE114-WhatTheFood-FE` (repo `WeareTestingFood/SE114-WhatTheFood-FE`).
> **Thư mục này chỉ chứa ứng dụng Android (frontend).** Mã nguồn backend **không có** ở đây, nên phần Backend bên dưới được suy ra từ các lời gọi API trong app (`data/remote/ApiService.kt`). Những chỗ là suy luận đều được ghi rõ "(suy luận)".

---

## 1. Tổng quan

WhatTheFood là app đặt đồ ăn trên Android, có **2 vai trò**:

| Vai trò | Giá trị `role` từ server | Giao diện sau khi đăng nhập |
|---|---|---|
| Khách hàng | `User` | `UserScaffold` (Home, Đơn hàng, Giỏ hàng, Thông báo, Tôi) |
| Chủ cửa hàng | `Owner` (và `Admin`) | `SellerScaffold` (Sản phẩm, Quản lý đơn, Đánh giá, Thông báo, Tài khoản) |

### 1.1. Công nghệ

| Thành phần | Công nghệ |
|---|---|
| Ngôn ngữ / UI | Kotlin + Jetpack Compose (Material 3), một vài file Java (ZaloPay) |
| Kiến trúc | MVVM thủ công: `View (Composable)` → `ViewModel` → `Model (repository)` → `ApiService (Retrofit)` |
| Điều hướng | Navigation Compose, 2 tầng NavHost |
| Mạng | Retrofit + Gson + OkHttp (log BODY) |
| Lưu trữ cục bộ | DataStore Preferences (`user_pref`, key `auth_token`) |
| Xác thực SĐT (OTP) | Firebase Authentication (Phone Auth) |
| Push notification | Firebase Cloud Messaging (`PushNotificationService`) |
| Bản đồ / địa chỉ | HERE SDK (Explore, file `.aar` trong `app/libs`), reverse geocoding tiếng Việt |
| Vị trí | Google Play Services `FusedLocationProviderClient` |
| Thanh toán | ZaloPay SDK (môi trường **SANDBOX**) |
| Ảnh | Coil (hiển thị), upload multipart lên backend (URL ảnh dạng Cloudinary `cldnrUrl`) |
| SDK | minSdk 31, targetSdk/compileSdk 35 |

> Hilt và Room có trong `build.gradle.kts` nhưng **không được dùng**: mọi ViewModel/Model được tạo thủ công bằng `remember { ... }` trong `MainActivity.kt`.

### 1.2. Cấu hình để chạy (theo README)

1. Đặt `google-services.json` (Firebase) vào `app/`, khai báo SHA để gửi OTP.
2. Tạo `secret.properties` ở thư mục gốc với `HERE_API_KEY`, `HERE_API_SECRET_KEY` (được đưa vào `BuildConfig`).
3. Backend phải chạy và truy cập được qua `BASE_URL` trong `data/remote/RetrofitInstance.kt`:
   `https://correct-seasnail-luckily.ngrok-free.app/api/` (một tunnel ngrok, cần sửa khi đổi máy chạy backend).

---

## 2. Kiến trúc tổng thể

```
┌─────────────────────────── Android App ───────────────────────────┐
│                                                                    │
│  MainActivity                                                      │
│   ├─ init ZaloPaySDK (sandbox), HERE SDK, xin quyền thông báo       │
│   └─ NavHost (tầng 1 – theo vai trò)                                │
│        ├─ LoginOrRegisterScaffold → AuthScreen                     │
│        ├─ UserScaffold   → NavHost (tầng 2 – màn hình khách)        │
│        └─ SellerScaffold → NavHost (tầng 2 – màn hình chủ quán)     │
│                                                                    │
│  View (Composable) ──► ViewModel (state Compose / StateFlow)        │
│                          └──► Model (AuthModel, FoodModel, ...)     │
│                                 ├─ đọc token từ DataStore           │
│                                 └─ ApiService (Retrofit)            │
└───────────────┬───────────────────────────┬────────────────────────┘
                │ HTTPS + "Authorization: Bearer <JWT>"
                ▼                           ▼
     Backend REST API (/api/...)      Dịch vụ bên ngoài
     (không có trong repo này)        • Firebase Auth (OTP), FCM (push)
                                      • HERE Maps (bản đồ, reverse geocode)
                                      • ZaloPay sandbox (sb-openapi.zalopay.vn)
```

### 2.1. Cấu trúc thư mục `app/src/main/java/com/example/se114_whatthefood_fe/`

| Thư mục | Vai trò |
|---|---|
| `MainActivity.kt` | Điểm vào, khởi tạo SDK, khai báo toàn bộ NavHost, `UserScaffold`, `SellerScaffold` |
| `data/remote/` | `ApiService.kt` (DTO + toàn bộ endpoint), `RetrofitInstance.kt` (BASE_URL, OkHttp) |
| `model/` | Lớp "repository": `AuthModel`, `FoodModel`, `CartModel`, `OrderModel`, `RatingModel`, `ImageModel`, `LocationManager` |
| `view_model/` | ViewModel phía khách: Auth, Food, FoodDetail, Cart, ConfirmOrder, Order, OrderDetail, Comment, Noti, Map, `UIState` |
| `SellerView_model/` | ViewModel phía chủ quán: SellerHome, SellerManager, SellerNotification, SellerRated |
| `view/` | Màn hình khách: `authScreen/`, `deviceScreen/` (Home, Orders, Cart, Notifications, Account, Search), `detailFoodScreen/`, `detailOrderScreen/`, `confirmScreen/` (xác nhận đơn, đánh giá), `map/`, `card/` (các card UI) |
| `SellerView/` | Màn hình chủ quán: SellerHome, Add/Edit Product, SellerManager, DealDetail, Rated, Notification, Account, BottomBar |
| `service/` | `PushNotificationService` (nhận FCM, hiện notification hệ thống) |
| `Api/`, `Helper/`, `Constant/` | Tạo đơn ZaloPay trực tiếp từ client (HMAC-SHA256), `AppInfo` (APP_ID, MAC_KEY, URL) |
| `util/` | `DefaultPaginator`, `CustomPaginateList` (phân trang), `FileUtils` (Uri → Multipart) |

### 2.2. Quản lý state

* **Compose state** (`mutableStateOf`) trong hầu hết ViewModel (Auth, Food, Cart, ConfirmOrder, Noti…); **StateFlow** trong FoodDetail, OrderDetail, SellerManager, SellerRated.
* `UIState` = `IDLE | LOADING | SUCCESS | ERROR | NETWORK_ERROR` dùng cho login/register.
* `AuthViewModel` là **dùng chung** cho cả app (tạo một lần ở `MainActivity`), giữ `userInfo`, trạng thái login/register, OTP, upload ảnh.
* Các ViewModel khác được tạo lại mỗi khi vào route (vì `remember` nằm trong `composable {}`), riêng `MapViewModel` được giữ ở cấp `UserScaffold` để chia sẻ địa chỉ đã chọn giữa `MapScreen` và `ConfirmOrderScreen`.
* **Phân trang**: `DefaultPaginator` giữ `currentKey` (số trang), gọi `onRequest(page, location)`, nối kết quả vào `CustomPaginateList.items`, đặt `endReached` khi trang trả về rỗng. Dùng cho 3 tab Home và 5 tab Đơn hàng.

### 2.3. Xác thực (auth) phía client

* Đăng nhập thành công → server trả `accessToken` (JWT) → lưu vào DataStore key `auth_token`.
* Mọi Model đọc token từ DataStore và gắn header `Authorization: Bearer <token>` cho từng request (không dùng interceptor).
* Sau khi login, app lấy FCM device token và gửi lên `POST users/device-token`; khi logout thì `DELETE users/device-token` rồi xóa token khỏi DataStore.
* App luôn mở ở màn hình đăng nhập (`startDestination = LoginOrRegisterScaffold`); không có auto-login dù token còn lưu.

---

## 3. Điều hướng (Navigation)

### 3.1. Tầng 1 – theo vai trò (`MainActivity`)

```
LoginOrRegisterScaffold (AuthScreen)
   │ login OK + GET users/info
   ├── role == "User"            → UserScaffold
   └── role == "Owner" / "Admin" → SellerScaffold
Đăng xuất (Account) → quay lại LoginOrRegisterScaffold
```

### 3.2. Tầng 2 – Khách hàng (`UserScaffold`, file `view/ScreenRoute.kt`)

| Route | Màn hình | Bottom bar | ViewModel |
|---|---|---|---|
| `Home` | `HomeScreen` | có | `FoodViewModel` |
| `Orders` | `OrderScreen` | có | `OrderViewModel` |
| `Cart` | `CartScreen` (`view/cart/cartView.kt`) | có | `CartViewModel` |
| `Notifications` | `NotificationScreen` | có | `NotiViewModel` |
| `Account` | `AccountScreen` | có | `AuthViewModel` |
| `SearchResultScreen` | `searchScreen` | không | `FoodViewModel` |
| `DetailFoodItem/{foodItemId}` | `DetailFoodScreen` | không | `FoodDetailViewModel` |
| `ConfirmOrder/{restaurantId}` | `ConfirmOrderScreen` | không | `ConfirmOrderViewModel` + `MapViewModel` |
| `Map` | `MapScreen` | không | `MapViewModel` |
| `DetailOrder/{orderId}` | `DetailOrderScreen` | không | `OrderDetailViewModel` |
| `Comment/{shippingId}` | `CommentScreen` | không | `CommentViewModel` |

Sơ đồ chuyển màn hình chính:

```
Home ──(ô tìm kiếm)──► SearchResultScreen ──(chọn món)──┐
  └──(chọn card món)─────────────────────────────────────┴─► DetailFoodItem/{id} ──(Thêm vào giỏ)
Cart ──(Chi tiết)──► ConfirmOrder/{restaurantId} ──(Địa chỉ)──► Map ──(back)──┘
                         └──(Xác nhận)──► Orders
Orders ──(đơn Completed)──► Comment/{id} ──(Gửi)──► Home
       └──(đơn khác)──────► DetailOrder/{id} ──(Delivered: "Xác nhận")──► Home
Account ──(Đăng xuất)──► LoginOrRegisterScaffold
```

### 3.3. Tầng 2 – Chủ cửa hàng (`SellerScaffold`)

| Route | Màn hình | Nội dung | ViewModel |
|---|---|---|---|
| `SellerHome` | `SellerHome` | Danh sách sản phẩm, thêm/sửa món (màn Add/Edit hiển thị bằng state, không phải route) | `SellerHomeViewModel` |
| `SellerManager` | `SellerManager` | 5 tab đơn: Chờ duyệt / Đã duyệt / Đang giao / Đã giao / Hoàn tất; bấm đơn → `SellerDealDetail` | `SellerManagerViewModel` |
| `SellerRated` | `SellerRatedScreen` | Đánh giá của khách cho nhà hàng | `SellerRatedViewModel` |
| `SellerNotification` | `SellerNotificationContent` | Danh sách + chi tiết thông báo | `SellerNotificationViewModel` |
| `SellerAccount` | `SellerAccountScreen` | Thông tin, đổi avatar, đăng xuất | `AuthViewModel` |

---

## 4. Backend (nhìn từ phía app)

> **Mã nguồn backend không nằm trong thư mục này.** Phần dưới mô tả API mà app gọi tới. Từ cấu trúc JWT được dùng trong code (claim `http://schemas.xmlsoap.org/ws/2005/05/identity/claims/...`, issuer `TheFood`, audience `FoodAudience`, role trong claim `.../role`) có thể **suy luận** backend là **ASP.NET Core Web API** dùng JWT Bearer, phân quyền theo role (`User`, `Owner`, `Admin`), lưu ảnh trên **Cloudinary** (trường `cldnrUrl`) và gửi push qua **FCM** dựa trên device token đã đăng ký.

Base URL: `https://correct-seasnail-luckily.ngrok-free.app/api/`

### 4.1. Danh sách endpoint

**Người dùng / Auth**

| Method | Endpoint | Auth | Body / Query | Trả về | Dùng ở |
|---|---|---|---|---|---|
| POST | `users/register` | – | `{phoneNumber, password, name, role}` | `{id, phoneNumber, name, pfpUrl}` | Đăng ký |
| POST | `users/login` | – | `{phoneNumber, password}` | `{accessToken}` | Đăng nhập (400 = sai thông tin) |
| GET | `users/info` | Bearer | – | `UserInfo {name, phoneNumber, role, pfpUrl}` | Sau login, Account |
| POST | `users/device-token` | Bearer | `{deviceToken}` | – | Đăng ký FCM token sau login |
| DELETE | `users/device-token` | Bearer | `?deviceToken=` | – | Logout |
| GET | `users/ownedrestaurant` | Bearer | – | `{restaurantId}` | Có khai báo, chưa được dùng ở UI |
| GET | `users/notifications` | Bearer | – | `List<Notification>` | Thông báo |
| GET | `users/notifications/{id}` | Bearer | – | `Notification` | Mở thông báo (đánh dấu đã đọc – suy luận) |

**Ảnh**

| Method | Endpoint | Body | Trả về | Dùng ở |
|---|---|---|---|---|
| POST (multipart) | `images/profile` | part `image` | `UserInfo` (có `pfpUrl` mới) | Đổi avatar |
| POST (multipart) | `images/custom/food` | part `image` | `{url}` | Upload ảnh món trước khi tạo/sửa |
| POST | `images/fooditem?foodItemId=` | part `image` | `FoodItemResponse` | Có khai báo (thiếu `@Multipart`), không dùng ở UI |

**Món ăn**

| Method | Endpoint | Query / Body | Trả về |
|---|---|---|---|
| GET | `fooditems` | `pageNumber, pageSize, categoryId, nameContains, restaurantId, isAvailableOnly, priceLowerThan, priceHigherThan, sortBy` | `List<FoodItemResponse>` (tìm kiếm, danh sách món của quán) |
| GET | `fooditems/{id}` | – | `FoodItemResponse` |
| GET | `fooditems/recommended/bylocation` | `latitude, longitude, pageNumber, pageSize` | `List<FoodItemNearByResponse>` (tab "Gần bạn") |
| GET | `fooditems/recommended/bysoldamount` | `pageNumber, pageSize` | tab "Bán chạy" |
| GET | `fooditems/recommended/byrating` | `pageNumber, pageSize` | tab "Đánh giá tốt" |
| POST | `fooditems` | `{restaurantId, name, description, categoryName, price, imgUrl}` | Tạo món (Owner) |
| PUT | `fooditems/{id}` | `{name, description, categoryName, price, soldAmount, available, imgUrl}` | Sửa món (Owner) |
| GET | `fooditems/{id}/ratings` | – | `List<RatingFood>` |
| GET | `fooditems/{id}/ratings/summary` | – | `{number, avgRating}` |
| GET | `restaurants/{restaurantId}/ratings` | – | `List<RatingFood>` (Owner xem đánh giá) |

**Giỏ hàng** (giỏ được nhóm theo nhà hàng)

| Method | Endpoint | Query | Ý nghĩa |
|---|---|---|---|
| GET | `cart` | – | `List<CartItem>`: mỗi phần tử là 1 nhà hàng + danh sách món + tổng tiền |
| GET | `cart/{restaurantId}` | – | Giỏ của 1 nhà hàng |
| POST | `cart` | `foodItemId, amount` | Thêm món / cập nhật số lượng. Màn chi tiết món gửi `amount=0` (mặc định), màn xác nhận đơn gửi số lượng mới (`amount±1`) → (suy luận) backend coi `0` là "thêm 1", còn số dương là "đặt số lượng" |
| DELETE | `cart/ordered` | `restaurantId` | Xóa giỏ của 1 nhà hàng |

**Đơn hàng (`shippinginfo`)**

| Method | Endpoint | Vai trò | Ý nghĩa |
|---|---|---|---|
| POST | `shippinginfo/order` | User | Tạo đơn: `{restaurantId, shippingInfoDetails:[{foodItemId, amount}], userNote, paymentMethod, address:{name, longitude, latitude}}` |
| GET | `shippinginfo` | User | Tất cả đơn (Lịch sử) – phân trang |
| GET | `shippinginfo/pending` · `/approved` · `/delivering` · `/delivered` · `/completed` | User | Đơn của khách theo trạng thái |
| GET | `shippinginfo/detail/{id}` | User/Owner | Chi tiết đơn |
| POST | `shippinginfo/{id}/setcompleted` | User | Khách xác nhận đã nhận hàng |
| POST | `shippinginfo/{id}/rating` | User | Đánh giá đơn `{star, comment}` |
| GET | `shippinginfo/owner/pending` · `/approved` · `/delivering` · `/delivered` · `/completed` | Owner | Đơn của nhà hàng theo trạng thái |
| POST | `shippinginfo/{id}/approve` | Owner | Pending → Approved |
| POST | `shippinginfo/{id}/deliver` | Owner | Approved → Delivering |
| POST | `shippinginfo/{id}/setdelivered` | Owner | Delivering → Delivered |

### 4.2. Mô hình dữ liệu (DTO trong `ApiService.kt`)

```
UserInfo        { name, phoneNumber, role, pfpUrl? }
Restaurant      { id, name, cldnrUrl?, address? }
Address         { name, longitude, latitude }
FoodCategory    { id, name }
FoodItemResponse{ id, foodName, description?, soldAmount, available, price,
                  foodCategory, restaurant, cldnrUrl? }
FoodItemNearByResponse { foodId, name, rating{avgRating, number},
                  distanceInKm, distanceInTime, imgUrl?, soldAmount, restaurantName }
CartItem        { restaurant, orderDetails: [ShippingInfoDetail], totalAmount* }
ShippingInfoDetail { foodItem: FoodItemResponse, amount }
ShippingInfo    { id, orderTime, arrivedTime, totalPrice, userNote, restaurant,
                  status, paymentMethod, address, shippingInfoDetails, user: UserInfo }
RatingFood      { userName, userPfp?, star, comment? }
AverageRating   { number, avgRating }
Notification    { id, title, content, dateTime, isRead }
```
\* Trong code `CartItem.totalAmount` được map với tên JSON `"to talAmount"` (có dấu cách) nên rất có thể luôn nhận giá trị 0 – xem mục 7.

Quan hệ (suy luận từ DTO): `User 1–n ShippingInfo`, `Restaurant 1–n FoodItem`, `FoodItem n–1 FoodCategory`, `ShippingInfo 1–n ShippingInfoDetail n–1 FoodItem`, `ShippingInfo 1–1 Rating`, `User(Owner) 1–1 Restaurant`, `User 1–n Notification`, `User 1–n DeviceToken`.

### 4.3. Vòng đời trạng thái đơn hàng

```
           Owner approve       Owner deliver        Owner setdelivered     User setcompleted
 Pending ───────────────► Approved ───────────► Delivering ───────────► Delivered ──────────────► Completed
 (khách vừa đặt)                                                                      │
                                                                                      └─► User đánh giá (rating)
```

Mỗi lần chuyển trạng thái, backend (suy luận) tạo bản ghi `Notification` và đẩy FCM tới thiết bị của bên liên quan; app nhận qua `PushNotificationService` và hiển thị notification hệ thống, danh sách đọc lại qua `GET users/notifications`.

---

## 5. Use cases và luồng chi tiết

Phần này chia làm hai nhóm:
* **5A. Use case đã có trong app (UC01–UC11):** gom lại từ bản trước, bỏ các UC quá nhỏ hoặc trùng lặp, và nhấn vào các điểm kỹ thuật nổi bật.
* **5B. Use case đề xuất mở rộng (UC12–UC15):** **chưa có trong code**, dùng để định hướng phát triển hoặc trình bày hướng mở rộng. Mỗi UC ghi rõ cần làm thêm gì ở app và backend.

Bảng tổng hợp:

| UC | Tên | Tác nhân | Trạng thái | Điểm nổi bật |
|---|---|---|---|---|
| UC01 | Đăng ký xác thực SĐT bằng OTP | Khách, Chủ quán | Đã có | Firebase Phone Auth trước khi tạo tài khoản |
| UC02 | Đăng nhập, phân quyền và đăng ký thiết bị nhận push | Khách, Chủ quán | Đã có | JWT, điều hướng theo role, FCM device token |
| UC03 | Khám phá món theo vị trí, độ bán chạy, đánh giá và tìm kiếm | Khách | Đã có | Gợi ý theo GPS (km, phút), phân trang vô hạn |
| UC04 | Xem chi tiết món và giỏ hàng nhiều nhà hàng | Khách | Đã có | Giỏ tự tách theo nhà hàng |
| UC05 | Đặt đơn với địa chỉ chọn trên bản đồ | Khách | Đã có | HERE Maps, reverse geocoding tiếng Việt |
| UC06 | Thanh toán online qua ZaloPay | Khách | Đã có | Ký HMAC-SHA256, deep link quay lại app |
| UC07 | Theo dõi đơn và xác nhận đã nhận hàng | Khách | Đã có | 5 trạng thái, phân trang theo tab |
| UC08 | Đánh giá đơn hàng | Khách | Đã có | Đánh giá hiện ở món và ở trang chủ quán |
| UC09 | Xử lý đơn và đồng bộ trạng thái hai phía qua push | Chủ quán, Khách | Đã có | Máy trạng thái đơn + thông báo FCM |
| UC10 | Quản lý thực đơn kèm upload ảnh | Chủ quán | Đã có | Upload ảnh multipart lên Cloudinary |
| UC11 | Xem đánh giá của khách | Chủ quán | Đã có | |
| UC12 | Theo dõi tài xế trên bản đồ theo thời gian thực | Khách, Chủ quán | Đề xuất | Vị trí live + ETA bằng HERE Routing |
| UC13 | Dashboard doanh thu cho chủ quán | Chủ quán | Đề xuất | Biểu đồ doanh thu, món bán chạy, giờ cao điểm |
| UC14 | Hủy đơn và hoàn tiền ZaloPay an toàn | Khách, Chủ quán | Đề xuất | Callback server-side, chuyển khóa ZaloPay về backend |
| UC15 | Đặt lại đơn cũ chỉ với một chạm | Khách | Đề xuất | Tái tạo giỏ từ lịch sử, kiểm tra món còn bán |

Những UC của bản trước đã bỏ hoặc gộp:
* "Tìm kiếm món ăn" gộp vào **UC03**, "Quản lý giỏ hàng" gộp vào **UC04**.
* "Chọn địa chỉ trên bản đồ" gộp vào **UC05** vì nó chỉ là một bước của việc đặt đơn.
* "Xem chi tiết đơn và xác nhận đã nhận hàng" gộp vào **UC07**.
* "Thông báo" gộp vào **UC09**, vì thông báo chỉ có ý nghĩa khi gắn với việc đơn đổi trạng thái.
* "Tài khoản" (đổi avatar, nút test thanh toán) bỏ khỏi danh sách UC. Đăng xuất được đưa vào **UC02**; đổi avatar chỉ còn là chức năng phụ.

---

### 5A. Use case đã có trong app

### UC01 – Đăng ký xác thực số điện thoại bằng OTP
**Tác nhân:** Khách, Chủ quán. **Màn hình:** `AuthScreen` → tab "Đăng ký" (`RegisterForm.kt`).
**Điểm nổi bật:** số điện thoại phải được xác minh bằng SMS OTP (Firebase) trước khi backend tạo tài khoản, nên hạn chế được tài khoản ảo.

1. Người dùng nhập Họ tên, SĐT, Mật khẩu, Nhập lại mật khẩu, chọn vai trò ("Khách hàng" = `User` hoặc "Chủ cửa hàng" = `Owner`).
2. Bấm **Đăng ký** → `AuthViewModel.sendVerificationCode(activity)`: chuẩn hóa SĐT thành `+84...`, gọi Firebase `PhoneAuthProvider.verifyPhoneNumber` (timeout 60s).
3. Firebase gửi SMS; `onCodeSent` lưu `verificationId`, `otpSent = true` → form hiện ô nhập OTP.
4. Người dùng nhập OTP, bấm **Xác thực** → `verifyOtp(code)` → `signInWithCredential`.
5. Firebase xác thực thành công → `onRegisterClick()`: kiểm tra không trống và mật khẩu khớp, rồi gọi `POST users/register {phoneNumber, password, name, role}`.
6. Thành công → Toast "Đăng ký thành công", chuyển sang tab Đăng nhập. Thất bại (OTP sai, SĐT đã tồn tại, mật khẩu không khớp) → Toast "Đăng ký thất bại".

### UC02 – Đăng nhập, phân quyền theo vai trò và đăng ký thiết bị nhận push
**Tác nhân:** Khách, Chủ quán.
**Điểm nổi bật:** một app phục vụ hai vai trò; sau khi đăng nhập, thiết bị được gắn với tài khoản để nhận thông báo đẩy.

1. Tab "Đăng nhập": nhập SĐT, mật khẩu, bấm **Đăng nhập** → `onLoginClick()`, `loginState = LOADING`.
2. `POST users/login` → nhận `accessToken` (JWT) → lưu vào DataStore (`auth_token`).
3. Lấy FCM token của máy → `POST users/device-token {deviceToken}` để backend biết gửi push tới thiết bị nào.
4. `GET users/info` → lấy `role`.
5. Điều hướng: `User` → `UserScaffold`; `Owner`/`Admin` → `SellerScaffold`.
6. Lỗi: HTTP 400 → "Thông tin đăng nhập không chính xác"; lỗi khác → `NETWORK_ERROR`.
7. **Đăng xuất** (màn Tài khoản): `DELETE users/device-token?deviceToken=` (ngừng nhận push trên máy này) → xóa token → về màn đăng nhập.

### UC03 – Khám phá món theo vị trí, độ bán chạy, đánh giá và tìm kiếm
**Tác nhân:** Khách. **Màn hình:** `HomeScreen`, `searchScreen`.
**Điểm nổi bật:** gợi ý món gần người dùng kèm khoảng cách và thời gian giao ước tính; danh sách cuộn vô hạn nhờ `DefaultPaginator`.

1. App xin quyền vị trí; khi được cấp → `LocationManager.getLocation()` (FusedLocation) → `foodViewModel.location`.
2. Ba tab gợi ý, mỗi tab có paginator riêng (10 món/trang):
   * **Gần bạn:** `GET fooditems/recommended/bylocation?latitude&longitude` → card hiện "x km · ~y phút";
   * **Bán chạy:** `GET fooditems/recommended/bysoldamount`;
   * **Đánh giá tốt:** `GET fooditems/recommended/byrating`.
3. Cuộn tới cuối → tải trang kế; dừng khi trang trả về rỗng (`endReached`).
4. **Tìm kiếm:** bấm ô tìm kiếm → `SearchResultScreen` → nhập từ khóa → `GET fooditems?nameContains=<từ khóa>&isAvailableOnly=true`.
5. Bấm vào một món ở bất kỳ danh sách nào → `DetailFoodItem/{id}` (UC04).

### UC04 – Xem chi tiết món và giỏ hàng nhiều nhà hàng
**Tác nhân:** Khách. **Màn hình:** `DetailFoodScreen`, `CartScreen`.
**Điểm nổi bật:** người dùng có thể thêm món từ nhiều quán; giỏ hàng tự tách thành từng nhóm theo nhà hàng, mỗi nhóm sẽ thành một đơn riêng.

1. Màn chi tiết gọi song song `GET fooditems/{id}`, `GET fooditems/{id}/ratings/summary` (điểm trung bình, số lượt) và `GET fooditems/{id}/ratings` (bình luận).
2. **Thêm vào giỏ** → `POST cart?foodItemId=<id>&amount=0` → Toast kết quả.
3. Tab "Giỏ hàng" → `GET cart` → danh sách nhóm theo nhà hàng, mỗi nhóm có các món (xN) và tổng tiền.
4. **Xóa đơn hàng** (cả nhóm) → `DELETE cart/ordered?restaurantId=`.
5. **Chi tiết** một nhóm → `ConfirmOrder/{restaurantId}` (UC05).

### UC05 – Đặt đơn với địa chỉ chọn trên bản đồ
**Tác nhân:** Khách. **Màn hình:** `ConfirmOrderScreen`, `MapScreen`.
**Điểm nổi bật:** địa chỉ giao hàng lấy từ bản đồ HERE (tọa độ thật + địa chỉ tiếng Việt), nên backend tính được khoảng cách và quán biết chính xác nơi giao.

1. `GET cart/{restaurantId}` → hiện các món của quán; chỉnh số lượng bằng −/+ → `POST cart?foodItemId&amount=<số mới>` rồi tải lại.
2. Nhập ghi chú cho quán (`userNote`).
3. Bấm **Địa chỉ nhận hàng** → `MapScreen`:
   1. bản đồ đưa camera tới vị trí hiện tại;
   2. người dùng chạm lên bản đồ để đặt marker;
   3. `MapViewModel.updateMapLocation` → HERE `SearchEngine.searchByCoordinates` (`VI_VN`) → `Address(name, latitude, longitude)`;
   4. quay lại, địa chỉ hiện trên màn xác nhận (`MapViewModel` được chia sẻ giữa hai màn).
4. Chọn phương thức: **Tiền mặt** hoặc **ZaloPay**.
5. Bấm **Xác nhận**:
   * chưa có địa chỉ → "Vui lòng chọn địa chỉ nhận hàng";
   * Tiền mặt → `createOrder()` ngay;
   * ZaloPay → UC06, chỉ khi thanh toán thành công mới `createOrder()`.
6. `createOrder()`: `POST shippinginfo/order {restaurantId, shippingInfoDetails[{foodItemId, amount}], userNote, paymentMethod, address}` → `DELETE cart/ordered?restaurantId=` → chuyển tới `Orders`. Đơn mới ở trạng thái `Pending` và chủ quán được thông báo (UC09).

### UC06 – Thanh toán online qua ZaloPay
**Tác nhân:** Khách. **Hệ thống ngoài:** ZaloPay (sandbox).
**Điểm nổi bật:** tích hợp cổng thanh toán thật: ký HMAC-SHA256, mở app ZaloPay, nhận kết quả qua deep link.

1. `CreateOrder.createOrder(amount)` dựng `app_id`, `app_trans_id` (theo ngày giờ), `app_user`, `app_time`, `amount`, `embed_data`, `item`, `bank_code=zalopayapp`, `description` và `mac = HMAC_SHA256(MAC_KEY, "app_id|app_trans_id|app_user|amount|app_time|embed_data|item")`.
2. `POST https://sb-openapi.zalopay.vn/v2/create` → nhận `zp_trans_token`. `return_code != 1` → báo lỗi, dừng.
3. `ZaloPaySDK.payOrder(activity, zp_trans_token, "demozpdk://app", listener)` mở app ZaloPay để người dùng xác nhận.
4. ZaloPay trả về app qua deep link `demozpdk://app` → `MainActivity.onNewIntent` → `ZaloPaySDK.onResult(intent)`.
5. `onPaymentSucceeded` → tạo đơn (UC05 bước 6); `onPaymentCanceled` / `onPaymentError` → Toast, không tạo đơn.

> Hiện bước tạo giao dịch và khóa `MAC_KEY` nằm trong app. UC14 đề xuất chuyển phần này về backend.

### UC07 – Theo dõi đơn và xác nhận đã nhận hàng
**Tác nhân:** Khách. **Màn hình:** `OrderScreen`, `DetailOrderScreen`.

1. Tab "Đơn hàng" có 5 tab, mỗi tab một paginator: **Chờ xác nhận** (`shippinginfo/pending`), **Đang giao** (`/delivering`), **Đã giao** (`/delivered`), **Đã hoàn thành** (`/completed`), **Lịch sử** (`shippinginfo`).
2. Bấm một đơn chưa hoàn thành → `DetailOrder/{id}` → `GET shippinginfo/detail/{id}`: trạng thái (màu theo status), quán, món, tổng tiền, địa chỉ, thanh toán.
3. Nếu đơn đang `Delivered` → nút **Xác nhận** → `POST shippinginfo/{id}/setcompleted` → đơn chuyển `Completed`.
4. Bấm một đơn `Completed` → chuyển sang đánh giá (UC08).

### UC08 – Đánh giá đơn hàng
**Tác nhân:** Khách. **Màn hình:** `CommentScreen`.

1. `GET shippinginfo/detail/{id}` để hiện lại đơn.
2. Chọn số sao, nhập bình luận → **Gửi** → `POST shippinginfo/{id}/rating {star, comment}` → về Home.
3. Đánh giá được dùng lại ở chi tiết món (`fooditems/{id}/ratings`), ở tab "Đánh giá tốt" (UC03) và ở màn đánh giá của chủ quán (UC11).

### UC09 – Chủ quán xử lý đơn và đồng bộ trạng thái hai phía qua push
**Tác nhân:** Chủ quán (chính), Khách (nhận thông báo). **Màn hình:** `SellerManager`, `SellerDealDetail`, `NotificationScreen`, `SellerNotificationContent`.
**Điểm nổi bật:** đây là luồng "xương sống" nối hai vai trò: mỗi bước chủ quán bấm sẽ đổi trạng thái đơn trên server và báo cho khách qua thông báo đẩy.

1. Khách đặt đơn (UC05) → backend tạo đơn `Pending` và gửi FCM tới thiết bị của chủ quán (suy luận).
2. Chủ quán mở "Quản lý đơn": `loadAllDeals()` gọi `shippinginfo/owner/{pending|approved|delivering|delivered|completed}`, mỗi đơn hiện tên khách, SĐT, avatar, tổng tiền, ghi chú, địa chỉ, phương thức thanh toán.
3. Bấm một đơn → `SellerDealDetail` → nút chuyển bước kế tiếp (`updateDealToNextStatus`):
   * `Pending` → `POST shippinginfo/{id}/approve` (nhận đơn);
   * `Approved` → `POST shippinginfo/{id}/deliver` (bắt đầu giao);
   * `Delivering` → `POST shippinginfo/{id}/setdelivered` (đã giao).
4. Sau mỗi bước, app tải lại 5 tab; backend gửi FCM tới khách (suy luận). `PushNotificationService` hiện notification hệ thống ngay cả khi app đang ở nền.
5. Trong app, cả hai phía xem lại thông báo bằng `GET users/notifications`; bấm một thông báo → `GET users/notifications/{id}` (đánh dấu đã đọc) và mở chi tiết.
6. Bước cuối `Delivered → Completed` do **khách** xác nhận (UC07).

### UC10 – Quản lý thực đơn kèm upload ảnh
**Tác nhân:** Chủ quán. **Màn hình:** `SellerHome`, `AddProductScreen`, `EditProductScreen`.

1. Tải món của quán: `GET fooditems?restaurantId=<id>&isAvailableOnly=false`.
2. **Thêm món:** chọn ảnh trong máy → `POST images/custom/food` (multipart) → nhận URL ảnh (Cloudinary) → nhập tên, giá, mô tả, còn hàng → `POST fooditems {restaurantId, name, description, categoryName, price, imgUrl}` → tải lại danh sách.
3. **Sửa món / tạm hết hàng:** đổi thông tin hoặc ảnh → `PUT fooditems/{id} {name, description, categoryName, price, soldAmount, available, imgUrl}`. Món `available = false` sẽ không còn hiện với khách (vì khách tìm với `isAvailableOnly=true`).

### UC11 – Chủ quán xem đánh giá của khách
**Tác nhân:** Chủ quán. **Màn hình:** `SellerRatedScreen`.

`GET restaurants/{restaurantId}/ratings` → danh sách tên khách, avatar, số sao, bình luận cho các đơn của quán.

---

### 5B. Use case đề xuất mở rộng (chưa có trong code)

### UC12 – Theo dõi tài xế trên bản đồ theo thời gian thực
**Tác nhân:** Khách, Chủ quán (hoặc tài xế). **Vì sao ấn tượng:** đây là tính năng đặc trưng của các app như GrabFood/ShopeeFood, và app đã có sẵn HERE SDK, vị trí GPS và push.

1. Khi đơn chuyển `Delivering` (UC09), app phía người giao bắt đầu gửi vị trí định kỳ (ví dụ 5 giây/lần): `POST shippinginfo/{id}/location {latitude, longitude}`.
2. Backend lưu vị trí mới nhất và đẩy tới khách qua WebSocket/SignalR (hoặc khách gọi `GET shippinginfo/{id}/location` định kỳ).
3. Màn chi tiết đơn của khách hiện bản đồ HERE với marker quán, marker địa chỉ nhận và marker tài xế di chuyển.
4. App dùng HERE `RoutingEngine` tính tuyến đường và **ETA** từ vị trí tài xế tới địa chỉ nhận, cập nhật "Còn khoảng x phút".
5. Khi tài xế vào bán kính khoảng 200 m → backend gửi push "Tài xế sắp tới".
6. Bấm `setdelivered` → ngừng chia sẻ vị trí.

**Cần làm thêm:** endpoint vị trí + kênh realtime ở backend; màn bản đồ theo dõi đơn ở app; quyền vị trí nền cho người giao.

### UC13 – Dashboard doanh thu cho chủ quán
**Tác nhân:** Chủ quán. **Vì sao ấn tượng:** biến dữ liệu đơn hàng sẵn có thành số liệu kinh doanh, rất hợp để demo bằng biểu đồ.

1. Thêm tab "Thống kê" trong `SellerScaffold`, chọn khoảng thời gian (hôm nay / 7 ngày / 30 ngày).
2. App gọi `GET restaurants/{id}/statistics?from&to`; backend tổng hợp từ các đơn `Completed`.
3. Hiển thị:
   * thẻ tổng: doanh thu, số đơn, giá trị đơn trung bình, điểm đánh giá trung bình;
   * biểu đồ đường doanh thu theo ngày;
   * top 5 món bán chạy (từ `soldAmount` và `shippingInfoDetails`);
   * biểu đồ cột số đơn theo giờ để thấy giờ cao điểm;
   * tỉ lệ đơn bị hủy (khi có UC14).
4. Bấm một món trong top → mở màn sửa món (UC10).

**Cần làm thêm:** endpoint thống kê ở backend (query gom nhóm theo ngày/giờ/món); màn biểu đồ ở app. Nên làm cùng lúc với việc lấy đúng `restaurantId` từ `GET users/ownedrestaurant` (hiện đang gán cứng `sellerId = 1`).

### UC14 – Hủy đơn và hoàn tiền ZaloPay an toàn
**Tác nhân:** Khách, Chủ quán, hệ thống ZaloPay. **Vì sao ấn tượng:** hoàn thiện vòng đời thanh toán và sửa một điểm yếu bảo mật hiện tại (khóa ZaloPay nằm trong app).

1. **Chuyển tạo giao dịch về backend:** app gọi `POST payments/zalopay/create {restaurantId}`; backend tính tiền từ giỏ, ký MAC bằng khóa giữ trên server rồi trả `zp_trans_token`. App vẫn dùng `ZaloPaySDK.payOrder` như UC06.
2. **Xác nhận bằng callback:** ZaloPay gọi `callback_url` của backend; backend kiểm tra MAC, đánh dấu đơn "đã thanh toán". Như vậy đơn chỉ được tạo/ghi nhận thanh toán khi tiền thật sự đã trừ, không phụ thuộc vào app.
3. **Khách hủy đơn:** khi đơn còn `Pending`, khách bấm **Hủy đơn** và chọn lý do → `POST shippinginfo/{id}/cancel`.
4. **Chủ quán từ chối đơn:** ở `Pending`, chủ quán bấm **Từ chối** → `POST shippinginfo/{id}/reject {reason}`.
5. Nếu đơn đã thanh toán ZaloPay → backend gọi API hoàn tiền của ZaloPay (`/v2/refund`), lưu trạng thái hoàn tiền.
6. Đơn chuyển sang trạng thái mới `Cancelled`; hai phía nhận push; tab "Lịch sử" hiện đơn đã hủy kèm lý do và tình trạng hoàn tiền.

**Cần làm thêm:** trạng thái `Cancelled` và các endpoint trên ở backend; nút hủy/từ chối ở app; xóa `MAC_KEY` khỏi `Constant/AppInfo.java`.

### UC15 – Đặt lại đơn cũ chỉ với một chạm
**Tác nhân:** Khách. **Vì sao ấn tượng:** tiện lợi rõ rệt khi demo, và tận dụng gần như toàn bộ API đã có.

1. Ở tab "Lịch sử" hoặc màn chi tiết đơn `Completed`, bấm **Đặt lại**.
2. App đọc `shippingInfoDetails` của đơn cũ; với từng món gọi `GET fooditems/{id}` để kiểm tra `available` và giá hiện tại.
3. Món còn bán → `POST cart?foodItemId&amount=<số lượng cũ>`; món đã ngừng bán hoặc đổi giá → hiện danh sách cảnh báo cho người dùng.
4. Chuyển thẳng tới `ConfirmOrder/{restaurantId}` với địa chỉ của đơn cũ điền sẵn (lấy từ `ShippingInfo.address`), người dùng chỉ cần bấm **Xác nhận** (UC05).

**Cần làm thêm:** chỉ cần sửa app (nút + logic), có thể thêm endpoint `POST shippinginfo/{id}/reorder` ở backend để làm việc này trong một lần gọi.


---

## 6. Sequence tóm tắt luồng chính (đặt đơn từ đầu đến cuối)

```
Khách            App (Android)                    Backend API                 Chủ quán (App)
 │ đăng nhập ───► POST users/login ─────────────► JWT
 │                POST users/device-token ──────► lưu FCM token
 │ chọn món ────► POST cart?foodItemId ─────────► giỏ theo nhà hàng
 │ xác nhận ────► (ZaloPay sandbox nếu chọn)
 │                POST shippinginfo/order ──────► tạo đơn Pending ──(FCM)──► thông báo đơn mới
 │                DELETE cart/ordered                                       │
 │                                                ◄── POST {id}/approve ─────┤ duyệt
 │ ◄──(FCM)───────────────────────────────────── Approved                   │
 │                                                ◄── POST {id}/deliver ─────┤ giao
 │ ◄──(FCM)───────────────────────────────────── Delivering                 │
 │                                                ◄── POST {id}/setdelivered ┘ đã giao
 │ xác nhận ────► POST {id}/setcompleted ───────► Completed
 │ đánh giá ────► POST {id}/rating ─────────────► Rating ───────────────────► SellerRated
```
(Phần FCM giữa các bước là suy luận từ việc app đăng ký device token và có màn thông báo.)

---

## 7. Ghi chú / hạn chế phát hiện trong code

Các điểm dưới đây chỉ ghi nhận, **không sửa code**:

1. **ID nhà hàng bị gán cứng:** `SellerHomeViewModel`, `SellerManagerViewModel`, `SellerRatedViewModel` đều được tạo với `sellerId = 1` trong `MainActivity.kt`. API `GET users/ownedrestaurant` đã có nhưng chưa dùng, nên mọi chủ quán đều thấy sản phẩm/đánh giá của nhà hàng id 1. (Đơn hàng của chủ quán thì lấy theo token qua `shippinginfo/owner/...` nên không bị ảnh hưởng.)
2. **JWT gán cứng:** `SellerNotificationViewModel` dùng một token Owner viết thẳng trong code (đã hết hạn) thay cho `getToken()`, nên thông báo của chủ quán có thể không tải được.
3. **Khóa ZaloPay nằm trong app:** `Constant/AppInfo.java` chứa `APP_ID` và `MAC_KEY` (sandbox). Với môi trường thật, việc tạo đơn và ký HMAC nên chuyển sang backend.
4. **Sai tên trường JSON:** `CartItem.totalAmount` dùng `@SerializedName("to talAmount")` (có dấu cách) → tổng tiền giỏ/đơn có thể luôn là 0, ảnh hưởng cả số tiền gửi sang ZaloPay.
5. **paymentMethod:** chọn ZaloPay nhưng gửi `"Momo"` lên backend.
6. **Thêm/sửa món:** `description` và `categoryName` bị gán cố định ("Thêm từ app"/"Cập nhật từ app", "Đồ ăn") thay vì lấy từ form.
7. **Không có auto-login:** app luôn mở màn đăng nhập dù đã lưu token.
8. **StrictMode `permitAll`** ở `MainActivity` để gọi mạng ZaloPay trên main thread.
9. `NotiViewModel.onNotificationClicked` gọi API bên trong `map {}` và không đổi `isRead` thực sự trong list (kết quả `copy` bị bỏ).
10. `uploadFooditem` (`images/fooditem`) thiếu annotation `@Multipart`; hiện không được dùng.
11. `network_security_config.xml` cho phép cleartext tới `192.168.67.9` (IP backend local cũ), trong khi BASE_URL hiện tại là ngrok HTTPS.
12. Hilt, Room được khai báo dependency nhưng không sử dụng.
