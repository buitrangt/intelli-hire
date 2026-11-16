import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { JdPracticeService } from './jd-practice.service';
import { PracticeQuestion } from '../../../core/models/job-description.model';

describe('JdPracticeService (question-service contract)', () => {
  let service: JdPracticeService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(JdPracticeService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('generate posts jdAnalysisId, count and language (no resumeId) and unwraps the questions', () => {
    let questions: PracticeQuestion[] = [];
    service.generate({ jdAnalysisId: 'a1', count: 5, language: 'vi' }).subscribe(q => (questions = q));

    const req = httpMock.expectOne('/api/v1/questions/generate');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ jdAnalysisId: 'a1', count: 5, language: 'vi' });
    expect('resumeId' in req.request.body).toBeFalse();
    req.flush({
      success: true,
      data: [{ questionText: 'How do Kafka consumer groups rebalance?', questionType: 'technical', skill: 'Kafka', fallback: false }]
    });
    expect(questions.length).toBe(1);
    expect(questions[0].skill).toBe('Kafka');
  });

  it('keeps the fallback flag and rubric hints of bank questions', () => {
    let questions: PracticeQuestion[] = [];
    service.generate({ jdAnalysisId: 'a1', count: 1 }).subscribe(q => (questions = q));

    const req = httpMock.expectOne('/api/v1/questions/generate');
    expect(req.request.body.language).toBeUndefined();
    req.flush({
      success: true,
      data: [{ questionId: 'q1', questionText: 'Bank Q', questionType: 'technical', skill: 'Kafka',
               hints: ['Think about offsets'], keywords: ['offset'], fallback: true }]
    });
    expect(questions[0].fallback).toBeTrue();
    expect(questions[0].hints).toEqual(['Think about offsets']);
  });
});
