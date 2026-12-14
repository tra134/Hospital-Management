# Hướng dẫn deploy công khai (Render + Vercel + Supabase)

Mô hình: backend Spring Boot chạy trên **Render** (gói free, Docker), web (Expo web export) chạy trên **Vercel**, database vẫn là **Supabase** hiện có. Cấu hình backend nằm trong `render.yaml` ở gốc repo.

## 0. Quyết định về profile (đọc trước)

Đăng nhập demo (`POST /api/auth/demo-login`) chỉ hoạt động khi profile **không phải** `prod` và `APP_DEMO_ENABLED=true`. Vì cần demo login khi phỏng vấn, backend chạy với profile **`demo`** (`backend/src/main/resources/application-demo.yml`): giữ các biện pháp như prod (không log SQL, không trả stack trace, log INFO) nhưng demo login dùng được. `render.yaml` đã đặt `SPRING_PROFILES_ACTIVE=demo` và `APP_DEMO_ENABLED=true`. Sau buổi phỏng vấn nên tắt (mục 8).

## 1. Kết nối Supabase

Trong Supabase: Project Settings, Database, Connection string.

- Dùng **Session pooler** (cổng **5432**) hoặc Direct connection. **Không** dùng Transaction pooler (cổng 6543): đã gặp lỗi `prepared statement "S_2" already exists`. Nếu buộc dùng cổng 6543, thêm `?prepareThreshold=0` vào cuối `DB_URL`.
- Direct connection của Supabase chỉ có IPv6; nếu không kết nối được thì dùng Session pooler (IPv4).
- Dạng JDBC: `DB_URL=jdbc:postgresql://<host>:5432/postgres`. Với pooler, `DB_USERNAME` có dạng `postgres.<project-ref>`.
- Giữ pool nhỏ: `DB_POOL_SIZE=5` (đã đặt trong `render.yaml`).

## 2. Tạo service trên Render (Blueprint)

1. Đẩy code (có `render.yaml`) lên GitHub.
2. dashboard.render.com, **New, Blueprint**, chọn repo, chọn nhánh `main`.
3. Render đọc `render.yaml` và hiện form nhập các biến `sync: false` (secret). Nhập ở bước này (mục 3), rồi **Apply**.
4. Render build Dockerfile `backend/Dockerfile` (context `backend/`). Mỗi lần push lên nhánh đã liên kết sẽ tự deploy lại (`autoDeployTrigger: commit`).

Tên service là `hospital-management-api` nên URL là `https://hospital-management-api.onrender.com`. Nếu tên đã bị lấy, Render cấp subdomain khác: khi đó sửa `SERVER_CALLBACK_URL` (Environment của service) thành `https://<subdomain-thật>.onrender.com/api` và `EXPO_PUBLIC_API_URL` trên Vercel (mục 5), rồi redeploy cả hai.

## 3. Nhập secret

Secret cần nhập (không có giá trị trong repo): `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `SECURITY_SECRET_PASSWORD`, `SECURITY_SECRET_HASH`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM_ADDRESS`, `CLOUDINARY_URL`, `VNPAY_TMN_CODE`, `VNPAY_SECRET_KEY`, `MOMO_PARTNER_CODE`, `MOMO_ACCESS_KEY`, `MOMO_SECRET_KEY`, `ASSISTANT_LLM_API_KEY`, `FCM_TOKEN`.

Cách 1: tự gõ từng giá trị trong form Blueprint.

Cách 2: nhập hàng loạt từ `.env` (service, Environment, Add variable, **Import from .env**). Không đưa thẳng `backend/.env` vì nó có các dòng không được dùng. Tạo file đã lọc ngoài repo:

```bash
grep -E '^[A-Z_]+=' backend/.env \
  | grep -v -E '^(SERVER_CALLBACK_URL|APP_FRONTEND_URL|CORS_ALLOWED_ORIGINS|FIREBASE_CREDENTIALS_PATH)=' \
  > /tmp/render-secrets.env
```

Bộ lọc giữ lại tên viết hoa và bỏ:
- tên chữ thường có dấu chấm (`payment.vnpay.*`, `payment.momo.*`, `firebase.enabled`): đó là thuộc tính Spring, không phải biến môi trường nên không dùng được. Nếu khóa VNPay/MoMo chỉ có ở dạng đó, tự đặt lại bằng tên viết hoa: `VNPAY_TMN_CODE`, `VNPAY_SECRET_KEY`, `MOMO_PARTNER_CODE`, `MOMO_ACCESS_KEY`, `MOMO_SECRET_KEY`;
- `SERVER_CALLBACK_URL`, `APP_FRONTEND_URL`, `CORS_ALLOWED_ORIGINS` (giá trị localhost): đã có giá trị đúng trong `render.yaml`;
- `FIREBASE_CREDENTIALS_PATH`: trỏ tới file không có trong image. Để `FIREBASE_ENABLED=false` (mặc định).

Mở file, đảm bảo `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` là chuỗi Supabase ở mục 1, import xong thì **xóa file ngay**: `rm /tmp/render-secrets.env`.

## 4. Kiểm tra backend sống

Xem log trên trang service, chờ dòng `Started ... in ... seconds`. Rồi:

```bash
curl -i https://hospital-management-api.onrender.com/api/auth/demo-login
```

`405` (demo bật) hoặc `404` (demo tắt) nghĩa là Spring đã chạy. `render.yaml` không đặt `healthCheckPath` vì API không có actuator và không có GET công khai nào trả 2xx mà không cần đăng nhập.

## 5. Deploy web lên Vercel

1. vercel.com, Add New, Project, import repo.
2. **Root Directory = `frontend`**. `frontend/vercel.json` đã có build command (`npx expo export --platform web`), output `dist` và rewrite mọi route về `/index.html`.
3. Environment Variables (nhúng lúc **build**, đổi thì phải redeploy):
   - `EXPO_PUBLIC_API_URL` = `https://hospital-management-api.onrender.com/api`
   - `EXPO_PUBLIC_DEMO_LOGIN` = `true`
4. Deploy. URL production hiện tại: `https://hospital-management-frontend-mu.vercel.app`.

## 6. CORS và callback

| Biến (Render) | Giá trị |
| --- | --- |
| `CORS_ALLOWED_ORIGINS` | `https://hospital-management-frontend-mu.vercel.app` (nhiều origin cách nhau bằng dấu phẩy, không có `/` cuối) |
| `APP_FRONTEND_URL` | `https://hospital-management-frontend-mu.vercel.app` (cổng thanh toán đưa người dùng về `/payment-success` hoặc `/payment-failed`) |
| `SERVER_CALLBACK_URL` | `https://hospital-management-api.onrender.com/api` (**phải có `/api`**) |

Đổi URL Vercel thì sửa hai biến đầu trong `render.yaml` (hoặc Environment của service) rồi deploy lại. Origin sai thì trình duyệt báo lỗi CORS.

## 7. VNPay và MoMo

Cập nhật trong trang sandbox của từng cổng nếu cổng yêu cầu đăng ký URL:

- VNPay IPN: `https://hospital-management-api.onrender.com/api/booking/callback/vnPay-ipn`
- VNPay return: `https://hospital-management-api.onrender.com/api/booking/callback/vnPay`
- MoMo notify (IPN): `https://hospital-management-api.onrender.com/api/booking/callback/momo`
- MoMo return về web: do `APP_FRONTEND_URL` quyết định.

Muốn demo mà không gọi MoMo thật: đặt `MOMO_MOCK=true`. Tùy chọn khác: `MOMO_ENDPOINT`, `VNPAY_PAY_URL`, `MAIL_HOST`, `MAIL_PORT`.

## 8. Sau phỏng vấn: tắt demo login (quan trọng)

**Cảnh báo:** khi demo login bật, ai có link cũng đăng nhập được bằng tài khoản Admin.

- Render: Environment, đặt `APP_DEMO_ENABLED=false`, và sửa cùng giá trị trong `render.yaml` để lần sau không bật lại nhầm. Để khóa hẳn, đặt `SPRING_PROFILES_ACTIVE=prod` (cần đủ secret, không có demo login).
- Vercel: Settings, Environment Variables, `EXPO_PUBLIC_DEMO_LOGIN=false`, rồi Redeploy.

## 9. Lưu ý gói free của Render

- Service **ngủ sau 15 phút không có request**; request đầu tiên sau đó đánh thức lại mất khoảng 1 phút, và Spring Boot trên CPU rất yếu của gói free có thể khởi động còn lâu hơn. Trước buổi demo hãy mở web trước vài phút.
- RAM 512 MB (vì vậy `JAVA_OPTS` trong `render.yaml` dùng `MaxRAMPercentage=60` và SerialGC); 750 giờ chạy miễn phí mỗi tháng cho cả workspace.
- Không có ổ đĩa lưu trữ: file ghi vào đĩa mất khi redeploy hoặc ngủ.
- Cổng gửi mail 25, 465, 587 bị chặn ở gói free, nên SMTP Gmail (587) có thể không gửi được email.
- Render có thể khởi động lại service bất cứ lúc nào.

## 10. Rollback

Render: trang service, tab Events/Deploys, chọn deploy cũ và Rollback, hoặc Manual Deploy chọn commit trước đó (gói free chỉ rollback được 2 bản gần nhất). Vercel: tab Deployments, chọn bản cũ, Promote to Production.

## 11. Gỡ app Fly.io cũ

Backend trước đây chạy trên Fly.io. Xóa app cũ để khỏi bị tính phí:

```bash
~/.fly/bin/flyctl apps destroy hospital-management
```
