# IntelliHire Frontend

Dùng Node 20 như CI. Chạy các lệnh từ thư mục chứa `package.json` sau khi [khởi động backend](../../DEPLOYMENT_GUIDE.md).

```bash
npm ci
npm start
```

Mở http://localhost:4200. [Dev proxy](proxy.conf.json) chuyển tiếp `/api` và `/ws` tới Gateway tại cổng 8080. Nếu đổi cổng Gateway, chỉnh cả hai target.

- Build như CI bằng `npm run build -- --configuration=production`.
- Chạy test Karma bằng `npm test -- --watch=false --browsers=ChromeHeadless` trên máy có Chrome.
- Tra [routing](src/app/app.routes.ts), [thiết kế frontend](../../docs/06-thiet-ke-frontend.md), [quy chuẩn UI](../../docs/design-fe.md) và [API](../../docs/api.md).
