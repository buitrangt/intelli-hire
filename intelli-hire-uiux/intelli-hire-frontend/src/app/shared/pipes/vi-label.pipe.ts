// src/app/shared/pipes/vi-label.pipe.ts
import { Pipe, PipeTransform } from '@angular/core';

/**
 * Vietnamese display label for an enum/status code coming from the API.
 * Display only: keep the raw value for CSS classes, comparisons and requests.
 * Unknown codes are returned unchanged so new backend values still show something.
 * Usage: {{ session.status | viLabel }}, or {{ r.status | viLabel:'report' }} where a code means
 * something different in that context (a PENDING report is being graded, not awaiting moderation).
 */
const VI_LABELS: Record<string, string> = {
  // generic / filters
  ALL: 'Tất cả',
  // account
  ACTIVE: 'Đang hoạt động',
  INACTIVE: 'Ngừng hoạt động',
  LOCKED: 'Đã khóa',
  DELETED: 'Đã xoá',
  // moderation / question
  PENDING: 'Chờ duyệt',
  APPROVED: 'Đã duyệt',
  REJECTED: 'Bị từ chối',
  ARCHIVED: 'Đã lưu trữ',
  TECHNICAL: 'Kỹ thuật',
  CODING: 'Lập trình',
  BEHAVIORAL: 'Hành vi',
  // session / report / job
  CREATED: 'Mới tạo',
  IN_PROGRESS: 'Đang diễn ra',
  COMPLETED: 'Hoàn thành',
  EXPIRED: 'Hết hạn',
  FAILED: 'Thất bại',
  CANCELED: 'Đã huỷ',
  QUEUED: 'Đang chờ',
  RUNNING: 'Đang chạy',
  PROCESSING: 'Đang xử lý',
  SUCCEEDED: 'Thành công',
  ERROR: 'Lỗi',
  // difficulty / level
  EASY: 'Dễ',
  MEDIUM: 'Trung bình',
  HARD: 'Khó',
  INTERN: 'Intern',
  JUNIOR: 'Junior',
  MID: 'Mid',
  SENIOR: 'Senior',
  LEAD: 'Lead',
  BEGINNER: 'Cơ bản',
  INTERMEDIATE: 'Trung cấp',
  ADVANCED: 'Nâng cao',
  EXPERT: 'Chuyên gia',
  // CV review claim check (CV claim vs GitHub code)
  CONFIRMED: 'Đã xác nhận',
  PARTLY: 'Một phần',
  NOT_FOUND: 'Không tìm thấy',
};

const CONTEXT_LABELS: Record<string, Record<string, string>> = {
  report: { PENDING: 'Đang chấm' },
  // job description: the AI parse of the JD text, and where the text came from
  jd: { UPLOADED: 'Chờ đọc', PARSING: 'Đang đọc', PARSED: 'Đã đọc', FAILED: 'Đọc lỗi', TEXT: 'Văn bản', FILE: 'Tệp' },
};

@Pipe({ name: 'viLabel', standalone: true })
export class ViLabelPipe implements PipeTransform {
  transform(value: string | null | undefined, context?: string): string {
    if (value == null || value === '') return '';
    const code = String(value).toUpperCase();
    const contextual = context ? CONTEXT_LABELS[context]?.[code] : undefined;
    return contextual ?? VI_LABELS[code] ?? String(value);
  }
}
