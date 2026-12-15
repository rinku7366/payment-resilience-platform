package com.payment.recovery1;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:payment_recovery",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"PAYMENT_VIEWER_PASSWORD=viewer-test-password",
		"PAYMENT_OPERATOR_PASSWORD=operator-test-password"
})
@AutoConfigureMockMvc
@Transactional
class Recovery1ApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void processesAndRetriesPaymentAndReturnsAttemptHistory() throws Exception {
		ApiSession operator = csrfSession("operator");
		String response = mockMvc.perform(operator.apply(post("/api/payments"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"amount\":10.00}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andReturn().getResponse().getContentAsString();
		Number id = JsonPath.read(response, "$.id");

		mockMvc.perform(operator.apply(patch("/api/payments/{id}/process", id))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"outcome\":\"BANK_SERVER_DOWN\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("FAILURE"));

		mockMvc.perform(get("/api/payments/status/FAILURE").headers(basicCredentials("viewer")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(id.intValue()));

		mockMvc.perform(operator.apply(patch("/api/payments/{id}/retry", id))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"outcome\":\"SUCCESS\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("SUCCESS"));

		mockMvc.perform(get("/api/payments/{id}/attempts", id).headers(basicCredentials("viewer")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].attemptNumber").value(1))
				.andExpect(jsonPath("$[0].outcome").value("BANK_SERVER_DOWN"))
				.andExpect(jsonPath("$[1].attemptNumber").value(2))
				.andExpect(jsonPath("$[1].outcome").value("SUCCESS"));

		mockMvc.perform(operator.apply(post("/api/payments/{id}/recovery-explanation", id)))
				.andExpect(status().isServiceUnavailable());
	}

	@Test
	void requiresCredentialsOperatorRoleAndCsrfToken() throws Exception {
		mockMvc.perform(get("/api/payments"))
				.andExpect(status().isUnauthorized())
				.andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE));

		mockMvc.perform(post("/api/payments").headers(basicCredentials("operator")))
				.andExpect(status().isForbidden());

		ApiSession viewer = csrfSession("viewer");
		mockMvc.perform(viewer.apply(post("/api/payments"))
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"amount\":10.00}"))
				.andExpect(status().isForbidden());
		mockMvc.perform(viewer.apply(post("/api/payments/1/recovery-explanation")))
				.andExpect(status().isForbidden());
	}

	private ApiSession csrfSession(String username) throws Exception {
		HttpHeaders credentials = basicCredentials(username);
		var result = mockMvc.perform(get("/api/csrf").headers(credentials))
				.andExpect(status().isOk())
				.andReturn();
		String response = result.getResponse().getContentAsString();
		return new ApiSession((MockHttpSession) result.getRequest().getSession(false),
				JsonPath.read(response, "$.headerName"), JsonPath.read(response, "$.token"));
	}

	private HttpHeaders basicCredentials(String username) {
		HttpHeaders credentials = new HttpHeaders();
		credentials.setBasicAuth(username, username + "-test-password");
		return credentials;
	}

	private record ApiSession(MockHttpSession session, String headerName, String token) {
		MockHttpServletRequestBuilder apply(MockHttpServletRequestBuilder request) {
			return request.session(session).header(headerName, token);
		}
	}

}
