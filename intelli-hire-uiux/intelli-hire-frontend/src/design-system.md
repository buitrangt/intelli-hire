# IntelliHire design system

IntelliHire uses an evergreen accent with a warm, light workspace and an alternate dark palette. Be Vietnam Pro covers display and body text and supports Vietnamese diacritics. JetBrains Mono is reserved for code and compact numerical counts.

The UI/UX Pro Max search for an enterprise hiring and interview workspace informed the hierarchy, contrast and density. IntelliHire uses its own green palette and section names.

## Layout

- On desktop, the sidebar groups CV and job descriptions under **Chuẩn bị**. The **Luyện tập** group contains the question bank, submitted questions, interviews and reports. Admins see their own navigation and pending-question count.
- At 900px and below, the sidebar is a disclosure in the top bar. The top bar also contains the theme toggle and account controls.
- A page header contains a heading, optional context and its primary action. A content grid displays CV cards and report metrics. Forms and other focused pages can use `.page-container--narrow`.
- The auth layout pairs an editorial image with the form on larger screens. Phones show the brand, the theme control and the form in one column.

## Tokens and states

| Role | Light | Dark | Token |
|---|---|---|---|
| Workspace | `#f6f7f2` | `#101a16` | `--bg-primary` |
| Card | `#ffffff` | `#192720` | `--bg-card` |
| Ink | `#192721` | `#eff7ed` | `--text-primary` |
| Accent text and focus | `#2c644a` | `#9bd3aa` | `--cyan` |
| Primary action | `#245d42` | `#286044` | `--accent-solid` |
| Active navigation | `#e4efe4` | `#254435` | `--cyan-glow` |
| Divider | `#dfe6dc` | `#324538` | `--border` |

Token values live in `src/styles/_variables.scss`. Existing names such as `--cyan` and `--magenta` resolve to the green palette. Use the surface, text and accent variables for reusable components and pair status chip surfaces with their matching ink variables. Use the warning, success and danger palettes for their corresponding states.

Use 8–10px radii for controls, 16px for cards and 22px for prominent panels. Keep 44px touch targets for primary actions and workspace navigation. A light palette is the initial choice. The boot script and `ThemeService` use the stored `ih-theme` preference when available.

## Shared components

| Pattern | Implementation |
|---|---|
| Primary and secondary actions | `.btn-primary`, `.btn-ghost` |
| Destructive action | `.btn-danger` with a confirmation for irreversible actions |
| Inputs | `.field-input`, `.field-select` and Angular Material form-field tokens |
| Data tables | `.table-card` with a labelled scroll region when columns exceed the available width |
| Page navigation | Links for destinations and buttons for disclosures or actions |
| Focus and motion | Visible keyboard focus and global reduced-motion support |
| Status feedback | Inline errors, named progress bars and announcements for async operations |

## Vietnamese interface

All visible text is **Vietnamese** (`<html lang="vi">`, Angular `LOCALE_ID` = `vi`, so date/number pipes format in Vietnamese).

**Translate:** text nodes, `placeholder`, `title`, `aria-label`, `alt`, `matTooltip`, button labels, empty states, validation
messages, confirm-dialog titles/messages, snackbar texts, and user-facing string literals in `.ts` files (error/success messages,
display-label maps such as `{ PENDING: 'Pending' }` → `{ PENDING: 'Chờ duyệt' }`).

**Never translate:** enum values, keys and anything sent to or compared with the API (`'PENDING'`, `'EASY'`, form control names,
route paths, query params, CSS classes); data coming from the backend; code identifiers; brand names (IntelliHire, OAuth, ATS, JD, CV);
`console.*` / thrown developer errors.

**Brand:** the IntelliHire wordmark only ("Intelli" in ink, "Hire" in accent). No letter-in-a-box logo: we have no logo, so do not fake one.

**Style:** natural Vietnamese, sentence case (only the first letter capitalised), short. Buttons are verbs ("Lưu", "Tạo CV").
Use "bạn" when addressing the user. Keep placeholders like `{{ count }}` intact. Mono uppercase labels are uppercased by CSS,
so write them normally ("Văn bản câu hỏi").

**Enum codes from the API** (status, difficulty, question type) are shown through the shared pipe
`src/app/shared/pipes/vi-label.pipe.ts`: `{{ s.status | viLabel }}` (or `viLabel:'report'` when a code means something else
in that screen). Never print a raw enum; add any new code to the pipe's map. Material paginator labels come from
`src/app/core/i18n/vi-paginator-intl.ts`. Dates use the `vi` locale (`'vi-VN'` for `toLocaleDateString`).

### Glossary (use these exact terms)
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

## Verification

- Verify light and dark themes at desktop, tablet and 375px mobile widths.
- Check the sidebar and account disclosures with the keyboard, including Escape and focus return.
- Verify form labels, linked errors and visible focus on controls.
- Run the Angular production build and smoke-test the changed routes.
