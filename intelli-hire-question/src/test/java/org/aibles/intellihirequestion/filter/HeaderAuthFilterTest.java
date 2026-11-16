package org.aibles.intellihirequestion.filter;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

class HeaderAuthFilterTest {

    private final HeaderAuthFilter filter = new HeaderAuthFilter(new ObjectMapper().registerModule(new JavaTimeModule()));

    private static MockHttpServletRequest request(String method, String pathInApp) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, "/api" + pathInApp);
        request.setContextPath("/api");
        return request;
    }

    @Test
    void missingUserId_returns401WithCom002() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request("GET", "/v1/questions/search"), response, chain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("COM_002");
        assertThat(chain.getRequest()).isNull();
    }

    @Test
    void withUserId_passesThrough() throws Exception {
        MockHttpServletRequest request = request("GET", "/v1/questions/search");
        request.addHeader("X-User-Id", "u1");
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), chain);

        assertThat(chain.getRequest()).isNotNull();
    }

    @Test
    void publicPathsAndRandomGet_skipAuth() throws Exception {
        for (String path : new String[]{"/health", "/actuator/health", "/swagger-ui/index.html",
                "/v3/api-docs", HeaderAuthFilter.RANDOM_PATH}) {
            MockFilterChain chain = new MockFilterChain();
            filter.doFilter(request("GET", path), new MockHttpServletResponse(), chain);
            assertThat(chain.getRequest()).as(path).isNotNull();
        }
    }

    @Test
    void randomPath_onlyGetIsOpen() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request("POST", HeaderAuthFilter.RANDOM_PATH), response, new MockFilterChain());

        assertThat(response.getStatus()).isEqualTo(401);
    }
}
