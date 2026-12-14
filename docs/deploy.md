# Hướng dẫn deploy công khai (Fly.io + Vercel + Supabase)

Mô hình: backend Spring Boot chạy trên **Fly.io**, web (Expo web export) chạy trên **Vercel**, database vẫn là **Supabase** hiện có. Tài liệu viết cho người mới, làm lần lượt từng bước.

Mọi lệnh `fly` chạy trong thư mục `backend/`, mọi lệnh `vercel`/build web chạy trong `frontend/`.

## 0. Quyết định về profile (đọc trước)

Đăng nhập demo (`POST /api/auth/demo-login`) chỉ hoạt động khi profile **không phải** `prod` và `APP_DEMO_ENABLED=true`. Vì bạn muốn demo login khi phỏng vấn, backend chạy với profile **`demo`** (file `backend/src/main/resources/application-demo.yml`): giữ các biện pháp như prod (không log SQL, không trả stack trace/chi tiết lỗi, log mức INFO) nhưng không phải `prod` nên demo login dùng được. `fly.toml` đã đặt `SPRING_PROFILES_ACTIVE=demo` và `APP_DEMO_ENABLED=true`.

Sau buổi phỏng vấn nên chuyển về `prod` (mục 9).

## 1. Cài flyctl và đăng nhập

```bash
curl -L https://fly.io/install.sh | sh
# thêm vào ~/.zshrc theo hướng dẫn in ra, ví dụ:
export FLYCTL_INSTALL="$HOME/.fly"
export PATH="$FLYCTL_INSTALL/bin:$PATH"

fly auth login        # mở trình duyệt, đăng nhập (cần thẻ thanh toán để tạo app)
```

## 2. Tạo app

```bash
cd backend
fly apps create hospital-management
```

Tên app phải duy nhất toàn cầu. Nếu bị trùng, đổi tên và sửa `app = "..."` cùng `SERVER_CALLBACK_URL` trong `backend/fly.toml` cho khớp (`https://<tên-app>.fly.dev/api`).

## 3. Kết nối Supabase

Trong Supabase: Project Settings, Database, Connection string.

- Nên dùng **Session pooler** (cổng **5432**) hoặc Direct connection. Không dùng Transaction pooler (cổng 6543) vì Hibernate/Hikari dùng prepared statement và `SET lock_timeout` theo phiên.
- Direct connection của Supabase chỉ có IPv6; Fly hỗ trợ IPv6 nhưng nếu lỗi kết nối thì chuyển sang Session pooler (IPv4).
- Dạng JDBC: `DB_URL=jdbc:postgresql://<host>:5432/postgres`. Với pooler, `DB_USERNAME` có dạng `postgres.<project-ref>`.
- Giữ pool nhỏ: `DB_POOL_SIZE=5` (đã đặt trong `fly.toml`). Gói Supabase miễn phí giới hạn số kết nối; một máy Fly với pool 10 có thể chiếm hết.

## 4. Đưa secret lên Fly (không in ra màn hình)

`backend/.env` phải ở dạng `KEY=VALUE`, mỗi dòng một biến, **không** có `export`, không có khoảng trắng quanh `=`. Dòng bắt đầu bằng `#` là comment.

```bash
cd backend
grep -v -E '^[a-z]|^(SERVER_CALLBACK_URL|APP_FRONTEND_URL|CORS_ALLOWED_ORIGINS|FIREBASE_CREDENTIALS_PATH)=' .env | fly secrets import
```

Lệnh này đọc file qua stdin, không in giá trị. Bộ lọc `grep` bỏ:
- các dòng tên chữ thường có dấu chấm (`payment.vnpay.*`, `payment.momo.*`, `firebase.enabled`): đó là tên thuộc tính Spring, không dùng làm tên secret trên Fly;
- `SERVER_CALLBACK_URL`, `APP_FRONTEND_URL`, `CORS_ALLOWED_ORIGINS` (giá trị localhost): secret của Fly **ghi đè** `[env]` trong `fly.toml`, nên chúng phải lấy từ `fly.toml`;
- `FIREBASE_CREDENTIALS_PATH`: trỏ tới file không có trong image.

Sau đó kiểm tra chỉ tên biến:

```bash
fly secrets list
```

Lưu ý:
- Nếu khóa VNPay/MoMo trong `.env` chỉ nằm ở dạng `payment.vnpay.*` / `payment.momo.*` (đã bị lọc), đặt lại bằng tên viết hoa, tự gõ giá trị trên máy: `fly secrets set VNPAY_TMN_CODE=... VNPAY_SECRET_KEY=... MOMO_PARTNER_CODE=... MOMO_ACCESS_KEY=... MOMO_SECRET_KEY=...`.
- Đặt lại `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` thành chuỗi Supabase ở mục 3 nếu `.env` đang trỏ chỗ khác.
- `FIREBASE_CREDENTIALS_PATH` trỏ tới file không có trong image. Để `FIREBASE_ENABLED=false` (mặc định); không cần file.

## 5. Deploy backend

```bash
cd backend
fly deploy
fly logs                      # xem log; chờ dòng "Started ... in ... seconds"
fly status
```

Lần đầu build mất vài phút. Kiểm tra backend sống: API không có actuator, nên mở

```bash
curl -i https://hospital-management.fly.dev/api/auth/demo-login
```

Trả `405` (demo bật) hoặc `404` (demo tắt) nghĩa là Spring đã chạy; `fly status` hiện check `passing` (TCP check cổng 8080). Máy mất 30-60 giây để khởi động nguội.

## 6. Deploy web lên Vercel

1. Đẩy code lên GitHub (bạn tự push).
2. vercel.com, Add New, Project, import repo.
3. **Root Directory = `frontend`**. `frontend/vercel.json` đã có build command (`npx expo export --platform web`), output `dist`, và rewrite mọi route về `/index.html` (trừ `/_expo/*`, `/demo/*`, `/assets/*` được phục vụ như file thật).
4. Environment Variables (được nhúng lúc **build**, đổi thì phải redeploy):
   - `EXPO_PUBLIC_API_URL` = `https://hospital-management.fly.dev/api`
   - `EXPO_PUBLIC_DEMO_LOGIN` = `true`
5. Deploy. Ghi lại URL, ví dụ `https://hospital-demo.vercel.app`.

## 7. Nối web với backend (CORS và callback)

Sửa `backend/fly.toml` phần `[env]` (hoặc `fly secrets set`), thay URL Vercel thật:

| Biến | Giá trị |
| --- | --- |
| `CORS_ALLOWED_ORIGINS` | `https://hospital-demo.vercel.app` (nhiều origin cách nhau bằng dấu phẩy, không có dấu `/` cuối) |
| `APP_FRONTEND_URL` | `https://hospital-demo.vercel.app` (nơi cổng thanh toán đưa người dùng quay lại) |
| `SERVER_CALLBACK_URL` | `https://hospital-management.fly.dev/api` (**có `/api`**, code nối thêm `/booking/callback/...`) |

Rồi `fly deploy` lại. Origin sai thì trình duyệt báo lỗi CORS khi gọi API.

## 8. VNPay và MoMo

Cập nhật trong trang quản trị sandbox của từng cổng (nếu cổng yêu cầu đăng ký URL):

- VNPay IPN URL: `https://hospital-management.fly.dev/api/booking/callback/vnPay-ipn`
- VNPay return: `https://hospital-management.fly.dev/api/booking/callback/vnPay`
- MoMo notify (IPN): `https://hospital-management.fly.dev/api/booking/callback/momo`
- MoMo return về web: do `APP_FRONTEND_URL` quyết định (`/payment-success`, `/payment-failed`).

Khóa/endpoint (`VNPAY_*`, `MOMO_*`) nằm trong secrets. Nếu không muốn gọi MoMo thật khi demo, đặt `MOMO_MOCK=true`.

## 9. Sau phỏng vấn: tắt demo login (quan trọng)

**Cảnh báo:** khi demo login bật, bất kỳ ai có link đều đăng nhập được bằng tài khoản Admin. Chỉ bật trong thời gian cần thiết.

```bash
cd backend
fly secrets set APP_DEMO_ENABLED=false
```

Đồng thời sửa `APP_DEMO_ENABLED = "false"` trong `[env]` của `fly.toml` để hai nơi nhất quán (lần deploy sau không bật lại nhầm). Trên Vercel: Settings, Environment Variables, đặt `EXPO_PUBLIC_DEMO_LOGIN=false`, rồi Redeploy (biến được nhúng lúc build). Để khóa hẳn, đổi `SPRING_PROFILES_ACTIVE` sang `prod` (`fly secrets set SPRING_PROFILES_ACTIVE=prod`); profile prod yêu cầu đủ các biến secret và không có demo login.

## 10. Chi phí và tắt máy

- Cấu hình: 1 máy shared-cpu 1 vCPU, 1 GB RAM, vùng `sin`. `auto_stop_machines` tự dừng khi không có truy cập, nên chỉ tốn tiền lúc chạy (cỡ vài USD/tháng nếu chạy liên tục; xem fly.io/docs/about/pricing).
- Trước buổi demo, tránh khởi động nguội: `fly scale count 1` và đặt `min_machines_running = 1` trong `fly.toml`, `fly deploy`. Hoặc chỉ cần mở web trước vài phút.
- Dừng hẳn: `fly scale count 0` (bật lại `fly scale count 1`), hoặc xóa app: `fly apps destroy hospital-management`.

## 11. Rollback

```bash
fly releases                     # danh sách bản phát hành
fly releases --image             # xem image của từng bản
fly deploy --image registry.fly.io/hospital-management:deployment-XXXXXXXX
```

Vercel: tab Deployments, chọn bản cũ, Promote to Production.

## Danh sách biến môi trường

- **Fly secrets** (từ `backend/.env`): `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `SECURITY_SECRET_PASSWORD`, `SECURITY_SECRET_HASH`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM_ADDRESS`, `CLOUDINARY_URL`, `VNPAY_TMN_CODE`, `VNPAY_SECRET_KEY`, `MOMO_PARTNER_CODE`, `MOMO_ACCESS_KEY`, `MOMO_SECRET_KEY`, `ASSISTANT_LLM_API_KEY`, `FCM_TOKEN` (nếu dùng).
- **Fly env** (`fly.toml`, không bí mật): `SPRING_PROFILES_ACTIVE`, `APP_DEMO_ENABLED`, `DB_POOL_SIZE`, `SERVER_CALLBACK_URL`, `APP_FRONTEND_URL`, `CORS_ALLOWED_ORIGINS`. Tùy chọn: `MOMO_MOCK`, `MOMO_ENDPOINT`, `VNPAY_PAY_URL`, `MAIL_HOST`, `MAIL_PORT`.
- **Vercel env** (build time): `EXPO_PUBLIC_API_URL`, `EXPO_PUBLIC_DEMO_LOGIN`.
