package org.aibles.intellihireresume.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.dto.github.RepoSnapshot;
import org.aibles.intellihireresume.dto.response.ResumeReviewResponse;
import org.aibles.intellihireresume.entity.Resume;
import org.aibles.intellihireresume.entity.ResumeReview;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.aibles.intellihireresume.mapper.ResumeReviewMapper;
import org.aibles.intellihireresume.repository.ResumeRepository;
import org.aibles.intellihireresume.repository.ResumeReviewRepository;
import org.aibles.intellihireresume.service.ResumeReviewService;
import org.aibles.intellihireresume.service.ai.AiResumeReviewer;
import org.aibles.intellihireresume.service.github.GithubRepoReader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * generate() is deliberately not one transaction: the GitHub and AI calls take 10-40 s and must not hold a DB
 * connection; only the final upsert writes.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ResumeReviewServiceImpl implements ResumeReviewService {

    private final ResumeRepository resumeRepository;
    private final ResumeReviewRepository reviewRepository;
    private final GithubRepoReader githubRepoReader;
    private final AiResumeReviewer reviewer;
    private final ResumeReviewMapper reviewMapper;

    @Override
    @Transactional(readOnly = true)
    public ResumeReviewResponse get(String userId, String resumeId) {
        owned(userId, resumeId);
        return reviewRepository.findByResumeId(resumeId)
                .map(reviewMapper::toResponse)
                .orElseThrow(() -> new BaseException(ErrorCode.REVIEW_001));
    }

    @Override
    public ResumeReviewResponse generate(String userId, String resumeId) {
        String text = owned(userId, resumeId).getRawText();
        if (text == null || text.isBlank()) {
            throw new BaseException(ErrorCode.REVIEW_002);
        }
        long start = System.currentTimeMillis();
        List<RepoSnapshot> repos = githubRepoReader.readLinkedRepos(text);
        AiResumeReviewer.Result r = reviewer.review(text, repos);

        ResumeReview review = reviewRepository.findByResumeId(resumeId)
                .orElseGet(() -> ResumeReview.builder().resumeId(resumeId).build());
        review.setOverallScore(r.overallScore());
        review.setSections(r.sections());
        review.setStrengths(r.strengths());
        review.setWeaknesses(r.weaknesses());
        review.setPriorityActions(r.priorityActions());
        review.setClaimChecks(r.claimChecks());
        ResumeReview saved = reviewRepository.save(review);
        log.info("Reviewed resume {} in {} ms: score {}, {} GitHub repos, {} claim checks", resumeId,
                System.currentTimeMillis() - start, saved.getOverallScore(), repos.size(), r.claimChecks().size());
        return reviewMapper.toResponse(saved);
    }

    private Resume owned(String userId, String resumeId) {
        return resumeRepository.findByIdAndUserIdAndActiveTrue(resumeId, userId)
                .orElseThrow(() -> new BaseException(ErrorCode.RES_001));
    }
}
