package com.example.ecomerce;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

@SpringBootTest
class EcomerceApplicationTests {

	@Autowired
	private WebApplicationContext applicationContext;

	private MockMvc mockMvc;

	@BeforeEach
	void setUpMockMvc() {
		mockMvc = webAppContextSetup(applicationContext).apply(springSecurity()).build();
	}

	@Test
	void contextLoadsAndProductMutationsDistinguishUnauthenticatedAndForbiddenRequests() throws Exception {
		String invalidDiscountProduct = "{\"name\":\"Notebook\",\"description\":\"Paper notebook\","
				+ "\"price\":12.5,\"stock\":4,\"category_id\":1,"
				+ "\"manualDiscountPercentage\":101}";

		assertAllProductMutationStatuses(null, invalidDiscountProduct, 401);
		assertAllProductMutationStatuses("alice", invalidDiscountProduct, 403);

		mockMvc.perform(post("/api/products")
						.with(user("admin@impact.md").roles("ADMIN"))
						.contentType("application/json")
						.content(invalidDiscountProduct))
				.andExpect(status().isBadRequest());
		mockMvc.perform(put("/api/products/7")
						.with(user("admin@impact.md").roles("ADMIN"))
						.contentType("application/json")
						.content(invalidDiscountProduct))
				.andExpect(status().isBadRequest());
		mockMvc.perform(delete("/api/products/9223372036854775807")
						.with(user("admin@impact.md").roles("ADMIN")))
				.andExpect(status().isNotFound());
	}

	private void assertAllProductMutationStatuses(
			String username,
			String body,
			int expectedStatus) throws Exception {
		MockHttpServletRequestBuilder create = post("/api/products").contentType("application/json").content(body);
		MockHttpServletRequestBuilder update = put("/api/products/7").contentType("application/json").content(body);
		MockHttpServletRequestBuilder delete = delete("/api/products/7");
		if (username != null) {
			create.with(user(username).roles("USER"));
			update.with(user(username).roles("USER"));
			delete.with(user(username).roles("USER"));
		}

		mockMvc.perform(create).andExpect(status().is(expectedStatus));
		mockMvc.perform(update).andExpect(status().is(expectedStatus));
		mockMvc.perform(delete).andExpect(status().is(expectedStatus));
	}
}
