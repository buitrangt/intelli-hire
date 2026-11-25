# Thiết kế lại frontend IntelliHire

> Đây là tài liệu thiết kế chính thức cho frontend IntelliHire. Dùng tài liệu này khi triển khai hoặc rà soát giao diện.

IntelliHire là ứng dụng luyện phỏng vấn. Giao diện desktop tổ chức công việc theo ba bước: chuẩn bị CV và mô tả công việc, luyện câu hỏi hoặc phỏng vấn thử, xem kết quả để chọn nội dung cần cải thiện. Tài liệu này là đặc tả giao diện đích cho ứng dụng Angular hiện có.

## 1. Hướng thiết kế

Dùng nền trắng, bề mặt trắng và chữ xám đậm. Xanh ngọc `#34BFA6` làm điểm nhấn cho nút chính, liên kết, mục điều hướng đang chọn và biểu đồ. Bố cục lấy cảm hứng từ bộ ảnh tham khảo ở cách tổ chức sidebar, card và form. Ngôn ngữ hình ảnh của IntelliHire dựa trên wordmark hiện có, chữ tiếng Việt và các thông tin người dùng cần để ra quyết định trên từng trang.

- **Trang làm việc** dùng header gọn, một hành động chính ở cấp trang nếu luồng có bước tiếp theo, và nội dung căn theo cùng lưới.
- **Phòng phỏng vấn** dành phần lớn không gian cho câu hỏi và ô trả lời. Tiến độ và trạng thái kết nối nằm sát vùng làm bài.
- **Quản trị** ưu tiên bộ lọc, bảng và trạng thái kiểm duyệt. Dữ liệu có mật độ cao hơn thư viện CV và phòng phỏng vấn.

## 2. Bố cục desktop

### Khung làm việc

~~~text
┌───────────────────────┬───────────────────────────────────────────────────┐
│ IntelliHire           │ Vị trí hiện tại                      Tài khoản ▾ │
│                       ├───────────────────────────────────────────────────┤
│ Chuẩn bị              │ Tiêu đề trang                      Hành động chính│
│  Thư viện CV          │ Mô tả ngắn khi cần                                │
│  Mô tả công việc      │                                                   │
│                       │ Bộ lọc hoặc thanh điều hướng trong trang          │
│ Luyện tập             │                                                   │
│  Ngân hàng câu hỏi    │ Card, bảng, biểu đồ hoặc form theo từng màn hình    │
│  Câu hỏi đã gửi       │                                                   │
│  Phỏng vấn            │                                                   │
│  Báo cáo              │                                                   │
└───────────────────────┴───────────────────────────────────────────────────┘
~~~

- **Sidebar** rộng `248px`, nền trắng, đặt wordmark ở đầu. Mỗi mục cao `44px`, icon `20px`, cách nhãn `12px`. Mục hiện tại dùng nền xanh ngọc nhạt, chữ xanh đậm và một vạch xanh ngọc. Mục cha vẫn được tô khi mở trang con. Khi mở **Câu hỏi đã gửi**, chỉ tô mục đó.
- **Thanh trên** cao `64px`, nền trắng, viền dưới mảnh. Bên trái hiện vị trí hiện tại. Bên phải là menu tài khoản gồm **Hồ sơ**, **Bảo mật** và **Đăng xuất**.
- **Vùng nội dung** có lề ngang `32px`, cách đầu `24px`, rộng tối đa `1440px` kể cả lề trong. Dùng lưới 12 cột, khoảng cách `24px`. Thư viện CV hiển thị ba card mỗi hàng khi đủ chỗ và hai card ở cửa sổ desktop hẹp. Form tập trung rộng tối đa `720px`, nội dung đọc dài hoặc làm bài rộng tối đa `880px`.
- **Header trang** đặt tiêu đề và mô tả bên trái, hành động chính bên phải. Trang chi tiết có liên kết quay về danh sách hoặc trang cha theo luồng. Bảng rộng cuộn ngang trong vùng bảng.
- **Điều hướng quản trị** dùng sidebar với nhóm **Quản trị**, gồm **Tài khoản** và **Câu hỏi**. Mục Câu hỏi có badge khi có câu chờ duyệt. Sau đăng nhập, người dùng vào `/home` (Hôm nay) và quản trị viên vào `/admin/accounts`. Người chưa đăng nhập vào `/` thấy trang giới thiệu.

### Khung xác thực

Bố cục hai cột. Cột minh hoạ bên trái khoảng 42% chiều rộng, dùng ảnh luyện phỏng vấn hiện có. Cột phải chứa wordmark và form rộng tối đa `420px`. Các trang xác minh email và xử lý đăng nhập OAuth dùng cùng khung để hiển thị tiến trình, kết quả và hành động tiếp theo.

## 3. Màu, typography và khoảng cách

| Vai trò | Giá trị | Áp dụng |
|---|---|---|
| Nền workspace | `#FFFFFF` | Vùng ngoài card |
| Bề mặt chính | `#FFFFFF` | Card, bảng, ô nhập, thanh trên, sidebar và dialog |
| Bề mặt phụ | `#F7F9F9` / `#F0F2F4` | Dải xen kẽ, tiêu đề bảng và khối phụ |
| Điều hướng đang chọn | `#DEF5F0` | Nền xanh ngọc nhạt, kèm vạch xanh ngọc |
| Chữ | `#202830` | Tiêu đề và nội dung chính |
| Điểm nhấn | `#34BFA6` | Vạch điều hướng, tiến độ và biểu đồ. Chữ nhấn trên nền sáng dùng `#16796A` để đủ tương phản |
| Nút chính và hover | `#34BFA6` / `#2AA991` | Nền nút với chữ gần đen `#0F1714` (chữ trắng trên màu này không đủ tương phản) |
| Viền focus | `#34BFA6` | Vòng báo focus khi dùng bàn phím |
| Viền bề mặt | `#DBE0E5` | Viền card và đường phân cách |
| Viền trường nhập | `#808B94` | Viền nút phụ và ô nhập |

| Trạng thái | Nền | Chữ | Ví dụ |
|---|---|---|---|
| Thành công | `#E6F3ED` | `#235C46` | Hoàn thành, Đã duyệt |
| Đang xử lý | `#E9F2FA` | `#285577` | Đang phân tích, Đang chấm |
| Cần chú ý | `#F9F0DC` | `#6D4C15` | Chờ duyệt, Chờ kết nối lại |
| Lỗi | `#FAEAEA` | `#992F3E` | Thất bại, Bị từ chối, kèm viền nét đứt |
| Trung tính | `#F0F2F4` | `#505D68` | Bản nháp, Đã lưu trữ |

- **Chữ.** Dùng Space Grotesk cho giao diện, JetBrains Mono cho đoạn mã và chỉ số khi cần chữ số đồng đều. Tiêu đề trang `24/32px` weight 700, tiêu đề khối `20/28px` weight 600, tiêu đề card `16/24px` weight 600, nội dung `14/22px`, metadata `12/18px`. Nhãn viết theo kiểu câu và có đủ chiều cao cho dấu tiếng Việt.
- **Khoảng cách.** Dùng thang `4 / 8 / 12 / 16 / 24 / 32 / 48px`. Card padding `24px`, bán kính `16px`. Nút và ô nhập bo `10px`, dialog bo `16px`, badge dạng pill. Card dùng viền mảnh và bóng nhẹ. Dialog nổi rõ hơn nền trang.
- **Icon.** Dùng Material Icons đã có trong dự án. Icon hỗ trợ nhận diện hành động và trạng thái. Nút chỉ có icon phải có tên truy cập.

## 4. Đặc tả theo màn hình

Các đường dẫn dưới đây lấy từ cấu hình Angular Router của dự án. [Xem route gốc](../intelli-hire-uiux/intelli-hire-frontend/src/app/app.routes.ts).

| Màn hình | Route | Thứ tự nội dung và thao tác |
|---|---|---|
| Giới thiệu | `/` | Chỉ hiện khi chưa đăng nhập: hero, cách hoạt động, tính năng, câu hỏi mẫu theo vị trí, hỏi đáp, kêu gọi đăng ký. Nội dung tĩnh, số liệu chỉ là ví dụ. Người đã đăng nhập được chuyển tới `/home`. |
| Hôm nay | `/home` | Bước tiếp theo nổi bật (tiếp tục phiên đang dở, tạo CV hoặc tạo phiên mới) → bốn chỉ số (phiên đã chấm, điểm trung bình, CV đã lưu, chuỗi ngày luyện tập) → phiên gần đây và kỹ năng nên luyện tiếp. Dữ liệu lấy từ báo cáo, phiên phỏng vấn và CV hiện có. |
| Xác thực | `/auth/login`, `/auth/register`, `/auth/verify-email`, `/auth/forgot-password`, `/auth/reset-password`, `/auth/callback/:provider` | Tiêu đề → form hoặc trạng thái → hành động chính → liên kết chuyển bước. Đăng nhập qua nhà cung cấp OAuth hiển thị theo dữ liệu hiện có. |
| Thư viện CV | `/resumes` | Header với **Tạo CV** → lưới card. Mỗi card có tiêu đề dẫn tới chi tiết, trạng thái, điểm CV khi đã có đánh giá, thông tin cập nhật và thao tác liên quan. Khi chưa có CV, trình bày bước đầu tiên ngay trong khối rỗng. |
| Tạo, sửa và xem CV | `/resumes/create`, `/resumes/:id/edit`, `/resumes/:id` | Form tạo và sửa dùng khung tập trung. Trang chi tiết đặt tiêu đề, trạng thái và **Sửa CV** trên đầu. Tiếp theo là tệp và tiến độ xử lý, liên hệ, kinh nghiệm, học vấn, kỹ năng, hồ sơ kỹ năng và đánh giá CV. Hiện tải xuống, xử lý lại hoặc thử lại theo trạng thái tệp. |
| Mô tả công việc | `/job-descriptions`, `/job-descriptions/:id`, `/job-descriptions/practice/:analysisId` | Danh sách có form thêm bằng văn bản hoặc tệp. Trang chi tiết đặt thông tin JD và trạng thái đọc tệp trước khối chọn CV và **Phân tích**. Kết quả ưu tiên độ phù hợp, kỹ năng trùng và khoảng thiếu. **Luyện ngay** mở trang bộ câu hỏi theo JD khi có kết quả phân tích hợp lệ. |
| Ngân hàng câu hỏi | `/questions`, `/questions/overview`, `/questions/:id` | Danh sách đặt bộ lọc từ khoá, chủ đề, loại, độ khó và thẻ trước kết quả và phân trang. Card kết quả ưu tiên nội dung câu hỏi và phân loại. Trang chi tiết đặt câu hỏi trước lời giải và rubric khi dữ liệu có sẵn. Trang tổng quan gom lối vào các công cụ câu hỏi. |
| Tạo và theo dõi câu hỏi | `/questions/create`, `/questions/:id/edit`, `/questions/submitted` | Form chia theo nội dung, phân loại và các phần bổ sung đang có. Danh sách đã gửi làm nổi trạng thái và lý do từ chối. Hiển thị **Sửa** hoặc thao tác gửi lại theo quyền và trạng thái tương ứng. |
| Công cụ câu hỏi | `/questions/topics`, `/questions/tags`, `/questions/difficulties`, `/questions/articles`, `/questions/random-lab`, `/questions/bulk-import` | Các trang danh mục dùng danh sách hoặc cây chủ đề bên cạnh form. Bài học đặt bộ lọc trước nội dung. Công cụ tạo ngẫu nhiên hiển thị cấu hình trước kết quả. Nhập hàng loạt đặt dữ liệu đầu vào trước bản tổng kết và lỗi theo mục. |
| Danh sách và tạo phiên | `/interviews`, `/interviews/create` | Danh sách phiên ưu tiên trạng thái, chủ đề và hành động mở phiên hoặc xem chi tiết. Trang tạo đặt nguồn câu hỏi **Ngân hàng câu hỏi** hoặc **CV** trước các trường cấu hình tương ứng. |
| Phòng phỏng vấn | `/interviews/:id/room` | Phòng có tiến độ, thẻ câu hỏi, ô trả lời và **Gửi câu trả lời**. Tiến độ chia theo từng câu. Sau mỗi câu trả lời, phòng chấm ngay và hiện thẻ kết quả (điểm, nhận xét ngắn, câu trả lời mẫu gấp lại) rồi mới sang câu sau bằng **Câu tiếp theo**. Hành động **Kết thúc phiên** đặt xa nút gửi và mở xác nhận. `/interviews/:id/detail` chuyển thẳng tới báo cáo của phiên (`/reports/session/:id`). |
| Báo cáo | `/reports`, `/reports/history`, `/reports/:id` | Tổng quan có vòng điểm trung bình, KPI, kỹ năng nổi bật, kỹ năng cần cải thiện, tiến độ và **Xem lịch sử**. Lịch sử dùng bảng có trạng thái, thời gian và điểm. Chi tiết đặt điểm tổng trên đầu, tiếp theo là nhận xét, điểm theo kỹ năng và từng câu, lộ trình học nếu có dữ liệu. |
| Tài khoản cá nhân | `/account/profile`, `/account/security` | Hồ sơ chia thông tin cá nhân, liên kết và ảnh đại diện. Bảo mật trình bày từng nhóm thao tác theo component hiện có. Nút lưu đặt cạnh phần dữ liệu được cập nhật và phản hồi ngay trong phần đó. |
| Quản trị tài khoản | `/admin/accounts`, `/admin/accounts/:id` | Danh sách có tìm kiếm và trạng thái trước bảng. Chi tiết trình bày thông tin tài khoản, vai trò và thao tác theo quyền. Tên tài khoản xuất hiện trong nội dung xác nhận khi khoá hoặc mở khoá. |
| Kiểm duyệt câu hỏi | `/admin/questions` | Tab trạng thái → bộ lọc → bảng. Cột trạng thái nằm gần nội dung câu hỏi. **Duyệt**, **Từ chối**, **Lưu trữ** và **Khôi phục** hiển thị theo trạng thái. Form từ chối đặt trường lý do ngay trên nút xác nhận. |

## 5. Thành phần và tương tác dùng chung

| Thành phần | Hành vi đích |
|---|---|
| Nút | Nút chính nền xanh ngọc, nút phụ có viền hoặc dạng text, thao tác xoá có viền nét đứt. Chiều cao mặc định `44px`. Khi đang gửi, giữ kích thước nút, hiện nhãn như **Đang lưu…** và chặn gửi lặp. |
| Form | Nhãn luôn hiển thị, lỗi đặt dưới trường tương ứng, nhóm trường theo tác vụ. Nút **Huỷ** và hành động chính ở cuối form. Với tệp tải lên, hiển thị định dạng và giới hạn dung lượng theo quy tắc của màn hình. |
| Card và bảng | Card dùng cho thông tin cần đọc theo từng mục như CV và kỹ năng. Bảng dùng cho danh sách tài khoản, phiên và lịch sử để dễ đối chiếu. Bảng có tiêu đề cột rõ, thao tác theo hàng và phân trang theo nguồn dữ liệu của trang. |
| Badge và tab | Badge gồm nhãn tiếng Việt và màu ngữ nghĩa. Tab hiện trạng thái chọn qua chữ và đường chỉ báo. Bộ lọc có nút đặt lại nếu hỗ trợ nhiều điều kiện. |
| Dialog | Xác nhận rộng tối đa `480px`. Tiêu đề nêu hành động, nội dung nêu đối tượng và hệ quả trực tiếp. Nút xác nhận có động từ cụ thể như **Xoá CV** hoặc **Kết thúc phiên**. Focus đi vào dialog khi mở và trở về nút mở khi đóng. |
| Tải, rỗng và lỗi | Khi tải lần đầu, dùng skeleton hoặc spinner theo bố cục. Trạng thái rỗng phân biệt chưa có dữ liệu với bộ lọc không có kết quả. Lỗi tải dùng thông báo ngay trong vùng nội dung và hiện **Thử lại** nếu thao tác có thể chạy lại. |
| Tác vụ bất đồng bộ | Dùng tiến trình có phần trăm khi API cung cấp, hoặc trạng thái đang xử lý khi chỉ có trạng thái. Nếu phân tích hoặc chấm điểm kéo dài, hiển thị tình trạng hiện tại và đường quay lại nơi người dùng có thể xem kết quả sau. |
| Khả năng truy cập | Điều hướng bàn phím theo thứ tự đọc. Mọi điều khiển có viền focus rõ, kể cả bên trong dialog. Nhãn và thông báo lỗi liên kết với điều khiển. Thông báo động quan trọng được công bố cho trình đọc màn hình. Mục tiêu tương phản chữ thường tối thiểu `4.5:1`. |

### Trạng thái của phòng phỏng vấn

| Trạng thái | Hiển thị và thao tác |
|---|---|
| Sẵn sàng | Tóm tắt phiên và nút **Bắt đầu phỏng vấn**. |
| Đang làm bài | Hiện câu hiện tại, tiến độ và ô trả lời. Giữ nội dung nhập khi gửi thất bại để người dùng có thể thử lại. Khi đã gửi, nút ghi **Đang chấm điểm…** và chặn gửi lặp. |
| Xem kết quả câu | Hiện điểm (màu theo mức), **Nhận xét** tối đa hai câu và **Xem câu trả lời mẫu** gấp sẵn, kèm nút **Câu tiếp theo** (câu cuối là **Xem kết quả**). Nếu chưa chấm được, báo rõ và vẫn cho đi tiếp; câu đó được chấm lại khi kết thúc phiên. Thẻ được công bố cho trình đọc màn hình. |
| Gián đoạn | Hiện thông báo kết nối trong vùng làm bài. Phản hồi kết nối lại hoặc các thao tác được hỗ trợ theo trạng thái phiên. |
| Đang chấm | Hiện thông báo đã kết thúc phần trả lời và đang chấm. Dùng trạng thái chờ theo dữ liệu phiên. |
| Hoàn thành | Nút **Xem kết quả** mở báo cáo của phiên. |

### Thuật ngữ giao diện tiếng Việt

Dùng tiếng Việt cho nhãn, thông báo, tooltip và tên truy cập. Dùng `viLabel` để hiển thị nhãn tiếng Việt cho mã trạng thái, độ khó và loại câu hỏi. Giữ nguyên mã API, dữ liệu người dùng, tên thương hiệu, khoá và đường dẫn. Dùng locale `vi` cho ngày và số.

| English | Tiếng Việt |
|---|---|
| Resume / CV | CV |
| Resume Library | Thư viện CV |
| Question / Question Bank | Câu hỏi / Ngân hàng câu hỏi |
| Submitted questions | Câu hỏi đã gửi |
| Interview / Interview Session | Phỏng vấn / Phiên phỏng vấn |
| Mock interview | Phỏng vấn thử |
| Report / Dashboard / History | Báo cáo / Tổng quan / Lịch sử |
| Profile / Security / Account | Hồ sơ / Bảo mật / Tài khoản |
| Sign in / Sign up / Log out | Đăng nhập / Đăng ký / Đăng xuất |
| Password / Username | Mật khẩu / Tên đăng nhập |
| Save / Cancel / Delete / Edit / Update | Lưu / Huỷ / Xoá / Sửa / Cập nhật |
| Create / New X / Add | Tạo / Tạo X (or "X mới") / Thêm |
| Back / Back to X | Quay lại / Quay lại X |
| Search / Filter(s) / Apply / Reset | Tìm kiếm / Bộ lọc / Áp dụng / Đặt lại |
| Submit / Confirm / Approve / Reject | Gửi / Xác nhận / Duyệt / Từ chối |
| Loading... / Saving... | Đang tải... / Đang lưu... |
| No X yet / No results | Chưa có X / Không có kết quả |
| Topic / Difficulty / Tag / Type | Chủ đề / Độ khó / Thẻ / Loại |
| Easy / Medium / Hard | Dễ / Trung bình / Khó |
| Beginner / Intermediate / Advanced | Cơ bản / Trung cấp / Nâng cao |
| Status / Created / Updated / Actions | Trạng thái / Ngày tạo / Cập nhật lần cuối / Thao tác |
| Active / Inactive / Pending / Approved / Rejected | Đang hoạt động / Ngừng hoạt động / Chờ duyệt / Đã duyệt / Bị từ chối |
| Completed / In progress / Failed / Expired | Hoàn thành / Đang diễn ra / Thất bại / Hết hạn |
| Skills / Education / Experience / Contact | Kỹ năng / Học vấn / Kinh nghiệm / Liên hệ |
| Upload file | Tải tệp lên |
| Score / Average / Highest / Lowest | Điểm / Trung bình / Cao nhất / Thấp nhất |
| Answer / Feedback / Suggestion | Câu trả lời / Nhận xét / Gợi ý |
| Accounts / Roles / Moderation queue | Tài khoản / Vai trò / Hàng chờ duyệt |
| Study article | Bài học |
| Bulk import | Nhập hàng loạt |

## 6. Triển khai và nghiệm thu

1. Cập nhật token trong `src/styles/_variables.scss`, sau đó chuẩn hoá `_components.scss` và `_sections.scss`. Tận dụng các lớp `.page-container`, `.page-header`, `.btn-primary`, `.btn-ghost`, `.field-input` và `.table-card` đã có.
2. Cập nhật `MainLayout` và `AuthLayout`, rồi áp dụng bố cục lần lượt cho CV/JD, câu hỏi, phỏng vấn, báo cáo, tài khoản và quản trị. Dùng Angular Material/CDK hiện có cho điều khiển, menu và dialog phù hợp. Nguồn dữ liệu, điều hướng và quyền truy cập bám theo service, router và guard của dự án.
3. Kiểm tra ở độ rộng desktop `1024px`, `1280px` và `1440px`. Xác nhận sidebar chỉ ra đúng mục, header và thao tác chính luôn đọc được, bảng rộng cuộn trong khung và trang không phát sinh cuộn ngang.
4. Kiểm tra bằng bàn phím với menu tài khoản, bộ lọc, form và dialog. Đọc thử nội dung dài có dấu tiếng Việt, tiêu đề CV dài, câu hỏi dài và hàng bảng nhiều dữ liệu.
5. Chạy các luồng chính sau khi triển khai: tạo và mở CV, thêm và phân tích JD, luyện theo JD, tìm và gửi câu hỏi, tạo và hoàn thành phiên phỏng vấn, mở báo cáo, kiểm duyệt câu hỏi. Kiểm tra cả tải, rỗng, lỗi và thử lại với dữ liệu thật. Chạy build Angular trước khi bàn giao.

## 7. Giao diện sáng và tối

Người dùng đổi giao diện sáng hoặc tối trong menu tài khoản (và trên trang giới thiệu). Lựa chọn lưu trong trình duyệt, mặc định theo cài đặt hệ điều hành. Token màu của giao diện tối nằm trong khối `:root[data-theme='dark']` của `_variables.scss`.
