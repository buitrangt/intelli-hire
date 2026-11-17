import { HttpErrorResponse } from '@angular/common/http';

/** Same limits as the resume service (JD_003 / JD_004). */
export const MAX_JD_TEXT = 30000;
export const MAX_JD_FILE_BYTES = 5 * 1024 * 1024;
export const ALLOWED_JD_EXTENSIONS = ['pdf', 'docx'];

/** Vietnamese message for the JD_00x / QUE_02x codes the backend returns ({ code } in the error body). */
export function describeJdError(err: HttpErrorResponse, fallback = 'Không thể lưu. Vui lòng thử lại.'): string {
  switch (err?.error?.code) {
    case 'JD_002': return 'JD chưa đọc xong. Hãy chờ hoặc đọc lại JD.';
    case 'JD_003': return 'Tệp không hợp lệ: chỉ nhận PDF hoặc DOCX tối đa 5MB và có chữ đọc được.';
    case 'JD_004': return 'Nội dung JD đang trống hoặc dài hơn 30000 ký tự.';
    case 'JD_005': return 'CV này chưa có nội dung. Hãy tải tệp CV lên và chờ đọc xong.';
    case 'JD_009': return 'JD đang được đọc, hãy thử lại sau ít phút.';
    case 'RES_001': return 'Không tìm thấy CV.';
    case 'QUE_025': return 'Không tìm thấy kết quả phân tích.';
    case 'QUE_026': return 'Phân tích chưa xong.';
    default: return fallback;
  }
}

/** CSS modifier for a 0-100 match score. */
export function scoreClass(score: number | null | undefined): string {
  if (score == null) return '';
  if (score >= 75) return 'score-good';
  if (score >= 50) return 'score-warn';
  return 'score-danger';
}
