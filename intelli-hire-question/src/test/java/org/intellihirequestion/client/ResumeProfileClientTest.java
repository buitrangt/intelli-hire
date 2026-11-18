package org.aibles.intellihirequestion.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.aibles.intellihirequestion.exception.BaseException;
import org.aibles.intellihirequestion.exception.ErrorCode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ResumeProfileClientTest {

    private static final String URL = "http://resume/api/v1/resumes/r1/profile";

    private MockRestServiceServer server;
    private ResumeProfileClient client;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://resume");
        server = MockRestServiceServer.bindTo(builder).build();
        client = new ResumeProfileClient(builder.build());
    }

    @Test
    void getProfile_forwardsUserIdAndUnwrapsData() {
        server.expect(requestTo(URL)).andExpect(header("X-User-Id", "u1"))
                .andRespond(withSuccess("""
                        {"success":true,"data":{"resumeId":"r1","seniority":"INTERN","codeLevel":"INTERMEDIATE",
                         "topSkills":[{"name":"Unity","score":4.05}],
                         "experiences":[{"company":"X","type":"PERSONAL_PROJECT","startDate":"2024-06-01","current":false}],
                         "review":{"claimChecks":[{"claim":"c","verdict":"PARTLY"}]},"newField":1}}
                        """, MediaType.APPLICATION_JSON));

        var profile = client.getProfile("r1", "u1");

        assertThat(profile.seniority()).isEqualTo("INTERN");
        assertThat(profile.topSkills().get(0).name()).isEqualTo("Unity");
        assertThat(profile.review().claimChecks().get(0).verdict()).isEqualTo("PARTLY");
        server.verify();
    }

    @Test
    void getProfile_404_throwsQue024() {
        server.expect(requestTo(URL)).andRespond(withResourceNotFound());

        assertThatThrownBy(() -> client.getProfile("r1", "u1"))
                .isInstanceOf(BaseException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_024);
    }

    @Test
    void getProfile_5xx_throwsQue023() {
        server.expect(requestTo(URL)).andRespond(withServerError());

        assertThatThrownBy(() -> client.getProfile("r1", "u1"))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_023);
    }

    @Test
    void getProfile_unsuccessfulEnvelope_throwsQue023() {
        server.expect(requestTo(URL)).andRespond(withSuccess("{\"success\":false}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.getProfile("r1", "u1"))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_023);
    }

    @Test
    void getProfile_garbageBody_throwsQue023() {
        server.expect(requestTo(URL)).andRespond(withSuccess("<html>gateway</html>", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.getProfile("r1", "u1"))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_023);
    }

    private static final String PRACTICE_URL = "http://resume/api/v1/jd-analyses/a1/practice-profile";

    @Test
    void getPracticeProfile_forwardsUserIdAndReadsPlan() {
        server.expect(requestTo(PRACTICE_URL)).andExpect(header("X-User-Id", "u1"))
                .andRespond(withSuccess("""
                        {"success":true,"data":{"analysisId":"a1","jobTitle":"Backend","matchScore":62.5,
                         "requirements":{"seniority":"MID","mustHaveSkills":[{"name":"Java","minYears":2}]},
                         "practicePlan":[{"skill":"Kafka","topic":"Consumers","priority":1,"questionTypes":["technical"]}],
                         "candidate":{"resumeId":"r1","seniority":"JUNIOR"}}}
                        """, MediaType.APPLICATION_JSON));

        var profile = client.getPracticeProfile("a1", "u1");

        assertThat(profile.practicePlan().get(0).skill()).isEqualTo("Kafka");
        assertThat(profile.requirements().mustHaveSkills().get(0).minYears()).isEqualTo(2);
        assertThat(profile.candidate().seniority()).isEqualTo("JUNIOR");
        server.verify();
    }

    @Test
    void getPracticeProfile_404_throwsQue025() {
        server.expect(requestTo(PRACTICE_URL)).andRespond(withResourceNotFound());

        assertThatThrownBy(() -> client.getPracticeProfile("a1", "u1"))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_025);
    }

    @Test
    void getPracticeProfile_409_throwsQue026() {
        server.expect(requestTo(PRACTICE_URL)).andRespond(
                org.springframework.test.web.client.response.MockRestResponseCreators.withStatus(
                        org.springframework.http.HttpStatus.CONFLICT));

        assertThatThrownBy(() -> client.getPracticeProfile("a1", "u1"))
                .extracting("errorCode").isEqualTo(ErrorCode.QUE_026);
    }
}
