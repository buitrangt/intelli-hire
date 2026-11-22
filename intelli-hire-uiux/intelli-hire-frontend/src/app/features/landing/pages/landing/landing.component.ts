import { Component, HostListener } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ThemeService } from '../../../../core/services/theme.service';

interface SampleQuestionGroup {
  role: string;
  questions: { text: string; check: string }[];
}

/** Public marketing page shown at "/" to visitors who are not signed in. All figures on it are illustrative. */
@Component({
  selector: 'app-landing',
  standalone: true,
  imports: [RouterLink],
  templateUrl: './landing.component.html',
  styleUrl: './landing.component.scss'
})
export class LandingComponent {
  scrolled = false;

  readonly roles = ['Phần mềm', 'Sản phẩm', 'Dữ liệu', 'Marketing', 'Kinh doanh', 'Thiết kế', 'Hỗ trợ khách hàng'];

  readonly samples: SampleQuestionGroup[] = [
    { role: 'Backend', questions: [
      { text: 'Kể về lần bạn tối ưu một truy vấn chậm.', check: 'bạn có đo lường trước khi sửa không.' },
      { text: 'Làm sao tránh race condition khi hai request cùng cập nhật một bản ghi?', check: 'hiểu biết về khoá và transaction.' },
      { text: 'Khi nào @Transactional không có tác dụng?', check: 'hiểu cơ chế proxy của Spring.' }
    ] },
    { role: 'Frontend', questions: [
      { text: 'Giải thích change detection trong Angular.', check: 'hiểu biết về hiệu năng render.' },
      { text: 'Bạn xử lý state dùng chung giữa nhiều component thế nào?', check: 'lý do bạn chọn giải pháp.' },
      { text: 'Làm sao giảm thời gian tải trang đầu?', check: 'cách bạn đo rồi mới tối ưu.' }
    ] },
    { role: 'Dữ liệu', questions: [
      { text: 'Bạn xử lý dữ liệu thiếu giá trị thế nào?', check: 'tư duy làm sạch dữ liệu.' },
      { text: 'Bạn chọn chỉ số đo thành công cho một tính năng ra sao?', check: 'khả năng gắn số liệu với mục tiêu.' },
      { text: 'Khi hai nguồn dữ liệu mâu thuẫn, bạn làm gì?', check: 'cách kiểm chứng và trao đổi.' }
    ] },
    { role: 'QA', questions: [
      { text: 'Bạn thiết kế test case cho chức năng đăng nhập thế nào?', check: 'độ bao phủ và các trường hợp biên.' },
      { text: 'Phát hiện lỗi nghiêm trọng sát ngày phát hành, bạn làm gì?', check: 'cách ưu tiên và trao đổi.' },
      { text: 'Khi nào nên tự động hoá kiểm thử?', check: 'khả năng cân nhắc chi phí.' }
    ] }
  ];
  selectedRole = this.samples[0];

  readonly faq = [
    { q: 'IntelliHire dành cho ai?', a: 'Sinh viên và người đi làm đang chuẩn bị phỏng vấn, nhất là các vị trí công nghệ.' },
    { q: 'Câu hỏi được tạo thế nào?', a: 'Kết hợp ngân hàng câu hỏi có sẵn với câu hỏi AI tạo từ CV và mô tả công việc của bạn.' },
    { q: 'Điểm được chấm ra sao?', a: 'Mỗi câu trả lời được chấm điểm kèm nhận xét, rồi gộp thành điểm theo kỹ năng và điểm tổng của phiên.' },
    { q: 'Dữ liệu CV có an toàn không?', a: 'CV chỉ hiển thị với tài khoản của bạn và bạn có thể xoá bất cứ lúc nào.' }
  ];

  constructor(public theme: ThemeService) {}

  @HostListener('window:scroll')
  onScroll(): void { this.scrolled = window.scrollY > 8; }

  scrollTo(id: string, event: Event): void {
    event.preventDefault();
    document.getElementById(id)?.scrollIntoView({ behavior: 'smooth' });
  }
}
