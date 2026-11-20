export interface ResumeFile {
  id: string;
  resumeId: string;
  originalName: string;
  fileType: 'PDF' | 'DOCX';
  fileSizeBytes: number;
  createdAt: string;
}
