# Danh mục REST

Đường dẫn qua Gateway với context mặc định. Các liên kết trỏ đến controller để tra tham số, DTO và mã phản hồi. Xem [quy tắc xác thực](jwt-contract.md) và [giao thức STOMP](05-thiet-ke-tich-hop.md). Các phương thức dùng chung đường dẫn được nhóm trên một dòng. Riêng `GET /api/health` của Question chỉ có ở cổng service, ngoài bảng định tuyến Gateway.

## auth

| Đường dẫn | Phương thức | Controller |
|---|---|---|
| `/api/v1/accounts/me/password` | GET | [AccountController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/account/adapter/web/AccountController.java) |
| `/api/v1/accounts/me/change-password` | POST | [AccountController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/account/adapter/web/AccountController.java) |
| `/api/v1/admin/accounts` | POST, GET | [AdminAccountController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/admin/adapter/web/AdminAccountController.java) |
| `/api/v1/admin/accounts/{accountId}` | PUT, DELETE, GET | [AdminAccountController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/admin/adapter/web/AdminAccountController.java) |
| `/api/v1/admin/accounts/usernames` | GET | [AdminAccountController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/admin/adapter/web/AdminAccountController.java) |
| `/api/v1/admin/accounts/{accountId}/status` | PATCH | [AdminAccountController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/admin/adapter/web/AdminAccountController.java) |
| `/api/v1/admin/accounts/{accountId}/roles` | GET, POST | [AdminAccountController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/admin/adapter/web/AdminAccountController.java) |
| `/api/v1/admin/accounts/{accountId}/roles/{roleId}` | DELETE | [AdminAccountController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/admin/adapter/web/AdminAccountController.java) |
| `/api/v1/admin/permissions` | GET | [AdminPermissionController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/admin/adapter/web/AdminPermissionController.java) |
| `/api/v1/admin/roles` | GET, POST | [AdminRoleController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/admin/adapter/web/AdminRoleController.java) |
| `/api/v1/admin/roles/permissions` | GET | [AdminRoleController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/admin/adapter/web/AdminRoleController.java) |
| `/api/v1/admin/roles/{roleId}` | PUT, DELETE | [AdminRoleController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/admin/adapter/web/AdminRoleController.java) |
| `/api/v1/admin/roles/{roleId}/permissions` | GET, PUT | [AdminRoleController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/admin/adapter/web/AdminRoleController.java) |
| `/api/v1/auth/register` | POST | [AuthController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/auth/adapter/web/AuthController.java) |
| `/api/v1/auth/resend-verification` | POST | [AuthController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/auth/adapter/web/AuthController.java) |
| `/api/v1/auth/login` | POST | [AuthController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/auth/adapter/web/AuthController.java) |
| `/api/v1/auth/refresh` | POST | [AuthController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/auth/adapter/web/AuthController.java) |
| `/api/v1/auth/forgot-password` | POST | [AuthController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/auth/adapter/web/AuthController.java) |
| `/api/v1/auth/reset-password` | POST | [AuthController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/auth/adapter/web/AuthController.java) |
| `/api/v1/auth/verify-email` | POST | [AuthController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/auth/adapter/web/AuthController.java) |
| `/api/v1/auth/logout` | POST | [AuthController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/auth/adapter/web/AuthController.java) |
| `/api/v1/auth/sessions` | GET | [SessionController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/auth/adapter/web/SessionController.java) |
| `/api/v1/auth/sessions/{sessionId}` | DELETE | [SessionController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/auth/adapter/web/SessionController.java) |
| `/api/v1/auth/logout-all` | POST | [SessionController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/auth/adapter/web/SessionController.java) |
| `/api/v1/oauth/providers` | GET | [OAuthController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/oauth/adapter/web/OAuthController.java) |
| `/api/v1/oauth/{provider}/authorize` | GET | [OAuthController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/oauth/adapter/web/OAuthController.java) |
| `/api/v1/oauth/{provider}/link/start` | POST | [OAuthController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/oauth/adapter/web/OAuthController.java) |
| `/api/v1/oauth/{provider}/callback` | POST | [OAuthController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/oauth/adapter/web/OAuthController.java) |
| `/api/v1/oauth/{provider}/link` | POST | [OAuthController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/oauth/adapter/web/OAuthController.java) |
| `/api/v1/oauth/{provider}/unlink` | DELETE | [OAuthController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/oauth/adapter/web/OAuthController.java) |
| `/api/v1/oauth/me/providers` | GET | [OAuthController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/oauth/adapter/web/OAuthController.java) |
| `/api/v1/profiles/me/avatar` | POST, GET | [ProfileController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/profile/adapter/web/ProfileController.java) |
| `/api/v1/profiles/me` | GET, PUT | [ProfileController](../intelli-hire-auth/src/main/java/org/intellihire/authservice/profile/adapter/web/ProfileController.java) |

## question

| Đường dẫn | Phương thức | Controller |
|---|---|---|
| `/api/v1/admin/questions` | GET | [AdminQuestionController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/AdminQuestionController.java) |
| `/api/v1/admin/questions/{id}` | GET, PUT | [AdminQuestionController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/AdminQuestionController.java) |
| `/api/v1/admin/questions/{id}/moderation-status` | PATCH | [AdminQuestionController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/AdminQuestionController.java) |
| `/api/v1/difficulties` | GET, POST | [DifficultyController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/DifficultyController.java) |
| `/api/v1/difficulties/{id}` | GET, PUT, DELETE | [DifficultyController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/DifficultyController.java) |
| `/api/v1/questions` | POST | [QuestionController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/QuestionController.java) |
| `/api/v1/questions/bulk` | POST | [QuestionController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/QuestionController.java) |
| `/api/v1/questions/generate` | POST | [QuestionController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/QuestionController.java) |
| `/api/v1/questions/search` | GET | [QuestionController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/QuestionController.java) |
| `/api/v1/questions/count` | GET | [QuestionController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/QuestionController.java) |
| `/api/v1/questions/random` | GET | [QuestionController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/QuestionController.java) |
| `/api/v1/questions/submitted` | GET | [QuestionController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/QuestionController.java) |
| `/api/v1/questions/{id}/submission` | DELETE | [QuestionController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/QuestionController.java) |
| `/api/v1/questions/{id}/moderation-status` | PATCH | [QuestionController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/QuestionController.java) |
| `/api/v1/questions/{id}` | GET, PUT, DELETE | [QuestionController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/QuestionController.java) |
| `/api/v1/questions/{id}/rubric` | POST, GET, PUT | [QuestionController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/QuestionController.java) |
| `/api/v1/study-articles` | GET, POST | [StudyArticleController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/StudyArticleController.java) |
| `/api/v1/study-articles/{id}` | GET, PUT, DELETE | [StudyArticleController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/StudyArticleController.java) |
| `/api/v1/tags` | GET, POST | [TagController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/TagController.java) |
| `/api/v1/tags/{id}` | PUT, DELETE | [TagController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/TagController.java) |
| `/api/v1/topics` | GET, POST | [TopicController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/TopicController.java) |
| `/api/v1/topics/tree` | GET | [TopicController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/TopicController.java) |
| `/api/v1/topics/{id}` | GET, PUT, DELETE | [TopicController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/TopicController.java) |
| `/api/v1/topics/{id}/questions` | GET | [TopicController](../intelli-hire-question/src/main/java/org/intellihirequestion/controller/TopicController.java) |

## resume

| Đường dẫn | Phương thức | Controller |
|---|---|---|
| `/api/v1/resumes/{resumeId}/profile` | GET | [CandidateProfileController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/CandidateProfileController.java) |
| `/api/v1/resumes/{resumeId}/contact` | GET, PUT | [ContactController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/ContactController.java) |
| `/api/v1/resumes/{resumeId}/educations` | GET, POST | [EducationController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/EducationController.java) |
| `/api/v1/resumes/{resumeId}/educations/{id}` | PUT, DELETE | [EducationController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/EducationController.java) |
| `/api/v1/resumes/{resumeId}/experiences` | GET, POST | [ExperienceController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/ExperienceController.java) |
| `/api/v1/resumes/{resumeId}/experiences/{id}` | PUT, DELETE | [ExperienceController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/ExperienceController.java) |
| `/api/v1/job-descriptions/{jobDescriptionId}/analyses` | POST, GET | [JdAnalysisController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/JdAnalysisController.java) |
| `/api/v1/resumes/{resumeId}/jd-analyses/completed` | GET | [JdAnalysisController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/JdAnalysisController.java) |
| `/api/v1/jd-analyses/{analysisId}` | GET | [JdAnalysisController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/JdAnalysisController.java) |
| `/api/v1/jd-analyses/{analysisId}/practice-profile` | GET | [JdAnalysisController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/JdAnalysisController.java) |
| `/api/v1/job-descriptions` | POST, GET | [JobDescriptionController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/JobDescriptionController.java) |
| `/api/v1/job-descriptions/upload` | POST | [JobDescriptionController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/JobDescriptionController.java) |
| `/api/v1/job-descriptions/{id}` | GET, PUT, DELETE | [JobDescriptionController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/JobDescriptionController.java) |
| `/api/v1/job-descriptions/{id}/reparse` | POST | [JobDescriptionController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/JobDescriptionController.java) |
| `/api/v1/parse-jobs` | POST | [ParseJobController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/ParseJobController.java) |
| `/api/v1/parse-jobs/{id}` | GET | [ParseJobController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/ParseJobController.java) |
| `/api/v1/parse-jobs/{id}/cancel` | PUT | [ParseJobController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/ParseJobController.java) |
| `/api/v1/resumes/{resumeId}/parse-job` | GET | [ParseJobController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/ParseJobController.java) |
| `/api/v1/resumes` | POST, GET | [ResumeController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/ResumeController.java) |
| `/api/v1/resumes/{id}` | GET, PUT, DELETE | [ResumeController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/ResumeController.java) |
| `/api/v1/resumes/{resumeId}/files` | POST, GET, DELETE | [ResumeFileController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/ResumeFileController.java) |
| `/api/v1/resumes/{resumeId}/files/download` | GET | [ResumeFileController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/ResumeFileController.java) |
| `/api/v1/resumes/{resumeId}/review` | GET | [ResumeReviewController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/ResumeReviewController.java) |
| `/api/v1/resumes/{resumeId}/review/generate` | POST | [ResumeReviewController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/ResumeReviewController.java) |
| `/api/v1/resumes/{resumeId}/skills` | GET, POST | [ResumeSkillController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/ResumeSkillController.java) |
| `/api/v1/resumes/{resumeId}/skills/{id}` | PUT, DELETE | [ResumeSkillController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/ResumeSkillController.java) |
| `/api/v1/skills` | GET | [SkillController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/SkillController.java) |
| `/api/v1/skills/search` | GET | [SkillController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/SkillController.java) |
| `/api/v1/skills/{id}` | GET | [SkillController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/SkillController.java) |
| `/api/v1/resumes/{resumeId}/skill-profile` | GET, PUT | [SkillProfileController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/SkillProfileController.java) |
| `/api/v1/resumes/{resumeId}/skill-profile/generate` | POST | [SkillProfileController](../intelli-hire-resume/src/main/java/org/intellihireresume/controller/SkillProfileController.java) |

## interviews

| Đường dẫn | Phương thức | Controller |
|---|---|---|
| `/api/v1/interviews/sessions` | POST, GET | [InterviewRestController](../intelli-hire-interviews/src/main/java/org/intellihireinterview/controller/InterviewRestController.java) |
| `/api/v1/interviews/sessions/{sessionId}` | GET, DELETE | [InterviewRestController](../intelli-hire-interviews/src/main/java/org/intellihireinterview/controller/InterviewRestController.java) |
| `/api/v1/interviews/sessions/{sessionId}/end` | PUT | [InterviewRestController](../intelli-hire-interviews/src/main/java/org/intellihireinterview/controller/InterviewRestController.java) |
| `/api/v1/interviews/sessions/{sessionId}/answers` | POST | [InterviewRestController](../intelli-hire-interviews/src/main/java/org/intellihireinterview/controller/InterviewRestController.java) |

## grading

| Đường dẫn | Phương thức | Controller |
|---|---|---|
| `/api/v1/gradings` | POST | [GradingController](../intelli-hire-grading/src/main/java/org/intellihiregrading/controller/GradingController.java) |
| `/api/v1/gradings/answer` | POST | [GradingController](../intelli-hire-grading/src/main/java/org/intellihiregrading/controller/GradingController.java) |
| `/api/v1/gradings/{id}` | GET | [GradingController](../intelli-hire-grading/src/main/java/org/intellihiregrading/controller/GradingController.java) |
| `/api/v1/gradings/session/{sessionId}` | GET | [GradingController](../intelli-hire-grading/src/main/java/org/intellihiregrading/controller/GradingController.java) |
| `/api/v1/gradings/history/{userId}` | GET | [GradingController](../intelli-hire-grading/src/main/java/org/intellihiregrading/controller/GradingController.java) |
| `/api/v1/gradings/admin/all` | GET | [GradingController](../intelli-hire-grading/src/main/java/org/intellihiregrading/controller/GradingController.java) |

## report

| Đường dẫn | Phương thức | Controller |
|---|---|---|
| `/api/v1/reports` | POST | [ReportController](../intelli-hire-report/src/main/java/org/intellihirereport/controller/ReportController.java) |
| `/api/v1/reports/{id}` | PUT, GET | [ReportController](../intelli-hire-report/src/main/java/org/intellihirereport/controller/ReportController.java) |
| `/api/v1/reports/session/{sessionId}` | GET, DELETE | [ReportController](../intelli-hire-report/src/main/java/org/intellihirereport/controller/ReportController.java) |
| `/api/v1/reports/history/{userId}` | GET | [ReportController](../intelli-hire-report/src/main/java/org/intellihirereport/controller/ReportController.java) |
| `/api/v1/reports/stats/{userId}` | GET | [ReportController](../intelli-hire-report/src/main/java/org/intellihirereport/controller/ReportController.java) |
| `/api/v1/reports/progress/{userId}` | GET | [ReportController](../intelli-hire-report/src/main/java/org/intellihirereport/controller/ReportController.java) |
| `/api/v1/reports/progress/{userId}/{skillName}` | GET | [ReportController](../intelli-hire-report/src/main/java/org/intellihirereport/controller/ReportController.java) |
| `/api/v1/reports/{id}/regenerate` | POST | [ReportController](../intelli-hire-report/src/main/java/org/intellihirereport/controller/ReportController.java) |
| `/api/v1/reports/admin/all` | GET | [ReportController](../intelli-hire-report/src/main/java/org/intellihirereport/controller/ReportController.java) |
| `/api/v1/reports/admin/{id}` | GET | [ReportController](../intelli-hire-report/src/main/java/org/intellihirereport/controller/ReportController.java) |
