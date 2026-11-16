package org.aibles.intellihirequestion.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihirequestion.dto.resume.CandidateProfile;
import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.aibles.intellihirequestion.filter.MdcLoggingFilter;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/**
 * Reads the aggregated candidate profile from resume-service, forwarding the caller's X-User-Id so resume-service
 * enforces CV ownership (a CV of someone else answers 404, exactly like a missing one).
 */
@Slf4j
public class ResumeProfileClient {

    static final String PROFILE_PATH = "/api/v1/resumes/{resumeId}/profile";

    private final RestClient restClient;

    public ResumeProfileClient(RestClient restClient) {
        this.restClient = restClient;
    }

    /** QUE_024 when the resume is missing, not the caller's, or not parsed yet; QUE_023 for any other failure. */
    public CandidateProfile getProfile(String resumeId, String userId) {
        Envelope envelope;
        try {
            envelope = restClient.get()
                    .uri(PROFILE_PATH, resumeId)
                    .header(MdcLoggingFilter.USER_ID_HEADER, userId)
                    .retrieve()
                    .body(Envelope.class);
        } catch (RestClientResponseException e) {
            int status = e.getStatusCode().value();
            if (status == 404 || status == 403) {
                throw new BaseException(ErrorCode.QUE_024);
            }
            log.error("Resume service answered HTTP {} for resume {}", status, resumeId);
            throw new BaseException(ErrorCode.QUE_023);
        } catch (ResourceAccessException e) {
            log.error("Resume service unreachable: {}", e.getMessage());
            throw new BaseException(ErrorCode.QUE_023);
        } catch (RestClientException e) {
            log.error("Resume service answer could not be read: {}", e.getMessage());
            throw new BaseException(ErrorCode.QUE_023);
        }
        if (envelope == null || !envelope.success() || envelope.data() == null) {
            log.error("Resume service returned no profile for resume {}", resumeId);
            throw new BaseException(ErrorCode.QUE_023);
        }
        return envelope.data();
    }

    /** resume-service's BaseResponse wrapper. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Envelope(boolean success, CandidateProfile data) {
    }
}
