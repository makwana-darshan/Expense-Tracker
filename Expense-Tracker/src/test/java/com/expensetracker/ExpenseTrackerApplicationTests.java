package com.expensetracker;

import static org.hamcrest.Matchers.is;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.expensetracker.dao.UserDao;
import com.expensetracker.entity.User;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
class ExpenseTrackerApplicationTests {

	@Autowired
	private WebApplicationContext context;

	@Autowired
	private UserDao userDao;

	@MockitoBean
	private JavaMailSender mailSender;

	private MockMvc mockMvc;
	private final ObjectMapper objectMapper = new ObjectMapper();

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
	}

	private record AuthSession(Long userId, String token) {
	}

	private AuthSession registerAndLogin(String fullName, String email, String password) throws Exception {
		String regBody = """
				{"fullName":"%s","email":"%s","password":"%s"}
				""".formatted(fullName, email, password);

		mockMvc.perform(post("/user/saveUser").contentType(MediaType.APPLICATION_JSON).content(regBody))
				.andExpect(status().isCreated());

		return login(email, password);
	}

	private AuthSession login(String email, String password) throws Exception {
		String loginBody = """
				{"email":"%s","password":"%s"}
				""".formatted(email, password);

		MvcResult res = mockMvc.perform(post("/user/login").contentType(MediaType.APPLICATION_JSON).content(loginBody))
				.andExpect(status().isOk())
				.andReturn();

		JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
		String token = root.path("data").path("token").asText();
		Long userId = root.path("data").path("user").path("id").asLong();
		return new AuthSession(userId, token);
	}

	@Test
	void contextLoads() {
	}

	@Test
	void publicFrontendRoutesAccessible() throws Exception {
		mockMvc.perform(get("/")).andExpect(status().isOk());
		mockMvc.perform(get("/expense-tracker")).andExpect(status().isOk());
		mockMvc.perform(get("/login")).andExpect(status().isOk());
	}

	@Test
	void reportEndpointsBlockCrossUserAccess() throws Exception {
		AuthSession alice = registerAndLogin("Alice Tester", "alice@test.com", "Pass@123");
		AuthSession bob = registerAndLogin("Bob Tester", "bob@test.com", "Pass@123");

		String expenseJson = """
				{"title":"Coffee","amount":120.00,"date":"2026-12-10","category":"FOOD","paymentMethod":"UPI"}
				""";
		mockMvc.perform(post("/expense/save/" + alice.userId())
				.header("Authorization", "Bearer " + alice.token())
				.contentType(MediaType.APPLICATION_JSON)
				.content(expenseJson))
				.andExpect(status().isCreated());

		// Bob cannot access Alice's reports
		mockMvc.perform(get("/report/total/" + alice.userId())
				.header("Authorization", "Bearer " + bob.token()))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/report/weekly/" + alice.userId())
				.header("Authorization", "Bearer " + bob.token()))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/report/monthly/" + alice.userId() + "/12/2026")
				.header("Authorization", "Bearer " + bob.token()))
				.andExpect(status().isForbidden());

		// Alice can access her own reports
		mockMvc.perform(get("/report/total/" + alice.userId())
				.header("Authorization", "Bearer " + alice.token()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data", is(120.0)));
	}

	@Test
	void updateExpenseEnforcesBeanValidationAndCategoryErrorIs400() throws Exception {
		AuthSession user = registerAndLogin("Charlie Tester", "charlie@test.com", "Pass@123");

		String validExpense = """
				{"title":"Lunch","amount":250.00,"date":"2026-12-10","category":"FOOD","paymentMethod":"CASH"}
				""";
		MvcResult created = mockMvc.perform(post("/expense/save/" + user.userId())
				.header("Authorization", "Bearer " + user.token())
				.contentType(MediaType.APPLICATION_JSON)
				.content(validExpense))
				.andExpect(status().isCreated())
				.andReturn();

		long expenseId = objectMapper.readTree(created.getResponse().getContentAsString())
				.path("data").path("id").asLong();

		// Invalid amount should return 400 Bad Request
		String invalidUpdate = """
				{"title":"","amount":-10,"date":"2026-12-10","category":"FOOD","paymentMethod":"CASH"}
				""";
		mockMvc.perform(put("/expense/update/" + expenseId)
				.header("Authorization", "Bearer " + user.token())
				.contentType(MediaType.APPLICATION_JSON)
				.content(invalidUpdate))
				.andExpect(status().isBadRequest());

		// Invalid category in report should return 400 instead of 500
		mockMvc.perform(get("/report/category/" + user.userId() + "/INVALID_CAT")
				.header("Authorization", "Bearer " + user.token()))
				.andExpect(status().isBadRequest());
	}

	@Test
	void adminCanDeleteUserWithExpensesAndMissingUserReturns404() throws Exception {
		AuthSession admin = login("admin@expensetracker.com", "Admin@1234");
		AuthSession victim = registerAndLogin("Dave Tester", "dave@test.com", "Pass@123");

		String expenseJson = """
				{"title":"Bus Ticket","amount":50.00,"date":"2026-12-10","category":"TRAVEL","paymentMethod":"CASH"}
				""";
		mockMvc.perform(post("/expense/save/" + victim.userId())
				.header("Authorization", "Bearer " + victim.token())
				.contentType(MediaType.APPLICATION_JSON)
				.content(expenseJson))
				.andExpect(status().isCreated());

		mockMvc.perform(delete("/admin/users/" + victim.userId())
				.header("Authorization", "Bearer " + admin.token()))
				.andExpect(status().isOk());

		mockMvc.perform(get("/admin/users/999999")
				.header("Authorization", "Bearer " + admin.token()))
				.andExpect(status().isNotFound());
	}

	@Test
	void disabledUserCannotLoginOrUseExistingJwt() throws Exception {
		AuthSession eve = registerAndLogin("Eve Tester", "eve@test.com", "Pass@123");
		User entity = userDao.getUserById(eve.userId());
		entity.setStatus(false);
		userDao.saveUser(entity);

		String loginBody = """
				{"email":"eve@test.com","password":"Pass@123"}
				""";
		mockMvc.perform(post("/user/login").contentType(MediaType.APPLICATION_JSON).content(loginBody))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/user/profile/" + eve.userId())
				.header("Authorization", "Bearer " + eve.token()))
				.andExpect(status().isForbidden());
	}
}
