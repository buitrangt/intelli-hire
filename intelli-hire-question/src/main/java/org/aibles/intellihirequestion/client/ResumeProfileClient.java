package org.aibles.intellihirequestion.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihirequestion.dto.resume.CandidateProfile;
import org.aibles.intellihirequestion.dto.resume.PracticeProfile;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.filter.MdcLoggingFilter;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Reads data from resume-service, forwarding the caller's X-User-Id so resume-service enforces ownership
 * (someone else's CV or JD analysis answers 404, exactly like a missing one).
 */
@Slf4j
public class ResumeProfileClient {

    static final String PROFILE_PATH = "/api/v1/resumes/{resumeId}/profile";
    static final String PRACTICE_PROFILE_PATH = "/api/v1/jd-analyses/{analysisId}/practice-profile";

    private final RestClient restClient;

    public ResumeProfileClient(RestClient restClient) {
        this.restClient = restClient;
    }

    /** QUE_024 when the resume is missing, not the caller's, or not parsed yet; QUE_023 for any other failure. */
    public CandidateProfile getProfile(String resumeId, String userId) {
        return fetch(PROFILE_PATH, resumeId, userId, new ParameterizedTypeReference<Envelope<CandidateProfile>>() {
        }, ErrorCode.QUE_024, ErrorCode.QUE_023);
    }

    /** QUE_025 when the analysis is missing or not the caller's, QUE_026 until it is COMPLETED, QUE_023 otherwise. */
    public PracticeProfile getPracticeProfile(String analysisId, String userId) {
        return fetch(PRACTICE_PROFILE_PATH, analysisId, userId,
                new ParameterizedTypeReference<Envelope<PracticeProfile>>() {
                }, ErrorCode.QUE_025, ErrorCode.QUE_026);
    }

    private <T> T fetch(String path, String id, String userId, ParameterizedTypeReference<Envelope<T>> type,
                        ErrorCode notFound, ErrorCode conflict) {
        Envelope<T> envelope;
        try {
            envelope = restClient.get()
                    .uri(path, id)
                    .header(MdcLoggingFilter.USER_ID_HEADER, userId)
                    .retrieve()
                    .body(type);
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            if (status == 404 || status == 403) {
                throw new BaseException(notFound);
            }
            if (status == 409) {
                throw new BaseException(conflict);
            }
            log.error("Resume service answered HTTP {} for {} {}", status, path, id);
            throw new BaseException(ErrorCode.QUE_023);
        } catch (ResourceAccessException e) {
            log.error("Resume service unreachable: {}", e.getMessage());
            throw new BaseException(ErrorCode.QUE_023);
        } catch (RestClientException e) {
            log.error("Resume service answer could not be read: {}", e.getMessage());
            throw new BaseException(ErrorCode.QUE_023);
        }
        if (envelope == null || !envelope.success() || envelope.data() == null) {
            log.error("Resume service returned no data for {} {}", path, id);
            throw new BaseException(ErrorCode.QUE_023);
        }
        return envelope.data();
    }

    /** resume-service's BaseResponse wrapper. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Envelope<T>(boolean success, T data) {
    }
}
