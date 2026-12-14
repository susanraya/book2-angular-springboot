package app.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Integration tests for US-001 (sign up with email and password), calling POST /api/auth/sign-up
 * (and, to check a new account can sign in, POST /api/auth/sign-in) through MockMvc. One test per
 * reviewed test case.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us001SignUpIT {

  @Autowired private MockMvc mockMvc;
  @Autowired private JdbcTemplate jdbcTemplate;

  // Hand-built, not a generic JSON library: the two fields' values in this story's cases
  // are plain emails, UUIDs and a fixed-ASCII password with no quote or backslash to escape.
  private String signUpJson(String email, String pw) {
    return "{\"email\":\"" + email + "\",\"password\":\"" + pw + "\"}";
  }

  // The schema is created by the backend's own entities (JPA, ddl-auto=update); this test
  // never reads that code, so it discovers the account table and its email/password-like
  // columns from the database's own catalog rather than guessing their names.
  private String[] findAccountTableAndEmailColumn() {
    List<Map<String, Object>> rows =
        jdbcTemplate.query(
            "SELECT table_name, column_name FROM information_schema.columns "
                + "WHERE lower(column_name) = 'email' "
                + "AND table_schema NOT IN ('information_schema', 'pg_catalog') "
                + "ORDER BY table_name",
            (rs, rowNum) -> Map.of("table_name", rs.getString(1), "column_name", rs.getString(2)));
    assertThat(rows).as("a table with an email column (the account table) must exist").isNotEmpty();
    Map<String, Object> row = rows.get(0);
    return new String[] {(String) row.get("table_name"), (String) row.get("column_name")};
  }

  private String findPasswordColumn(String table) {
    List<String> columns =
        jdbcTemplate.query(
            "SELECT column_name FROM information_schema.columns "
                + "WHERE table_name = ? AND lower(column_name) LIKE '%password%'",
            (rs, rowNum) -> rs.getString(1), table);
    assertThat(columns).as("the account table must have a password-like column").isNotEmpty();
    return columns.get(0);
  }

  private String storedPasswordValue(String email) {
    String[] tableAndEmailColumn = findAccountTableAndEmailColumn();
    String table = tableAndEmailColumn[0];
    String emailColumn = tableAndEmailColumn[1];
    String passwordColumn = findPasswordColumn(table);
    String sql =
        "SELECT \""
            + passwordColumn
            + "\" FROM \""
            + table
            + "\" WHERE lower(\""
            + emailColumn
            + "\") = lower(?)";
    List<String> values = jdbcTemplate.query(sql, (rs, rowNum) -> rs.getString(1), email);
    assertThat(values).as("a stored row for " + email).hasSize(1);
    return values.get(0);
  }

  @Test
  void testTc020SignUpCreatesAccountAndStoresHashedPassword() throws Exception {
    String email = "alice.new@example.com";
    String pw = "Str0ngP@ssw0rd!";

    mockMvc
        .perform(
            post("/api/auth/sign-up")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signUpJson(email, pw)))
        .andExpect(status().is2xxSuccessful());

    // The response body is a generic string map (the API spec gives it no fixed field
    // name for the token); a quoted value of reasonable length stands in for "a session
    // token" without depending on the name of its field.
    mockMvc
        .perform(
            post("/api/auth/sign-in")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signUpJson(email, pw)))
        .andExpect(status().is2xxSuccessful())
        .andExpect(content().string(matchesPattern("(?s).*\"[^\"]{10,}\".*")));

    String storedPassword = storedPasswordValue(email);
    assertThat(storedPassword).as("stored password value").isNotNull();
    assertThat(storedPassword).isNotEqualTo(pw);
    assertThat(storedPassword).doesNotContain(pw);
    assertThat(storedPassword)
        .as("a recognised hash format (bcrypt, argon2, or a long hex digest)")
        .matches("^(\\{\\w+\\})?\\$(2[aby]|argon2(id|i|d)?)\\$.*$|^[a-fA-F0-9]{40,}$");
  }

  @Test
  void testTc022SignUpRejectedForAlreadyRegisteredEmail() throws Exception {
    String email = "carol.existing@example.com";
    String firstPw = UUID.randomUUID().toString();
    String secondPw = UUID.randomUUID().toString();

    mockMvc
        .perform(
            post("/api/auth/sign-up")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signUpJson(email, firstPw)))
        .andExpect(status().is2xxSuccessful());

    mockMvc
        .perform(
            post("/api/auth/sign-up")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signUpJson(email, secondPw)))
        .andExpect(status().isConflict())
        .andExpect(content().string(containsStringIgnoringCase("already")));
  }

  @Test
  void testTc024SignUpRejectedWhenEmailIsMissing() throws Exception {
    String pw = UUID.randomUUID().toString();

    mockMvc
        .perform(
            post("/api/auth/sign-up")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signUpJson("", pw)))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(containsStringIgnoringCase("email")));
  }

  @Test
  void testTc025SignUpRejectedWhenPasswordIsMissing() throws Exception {
    String email = "emma.new@example.com";

    mockMvc
        .perform(
            post("/api/auth/sign-up")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signUpJson(email, "")))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(containsStringIgnoringCase("password")));
  }

  @Test
  void testTc026SignUpRejectedForInvalidEmailFormat() throws Exception {
    String email = "not-an-email";
    String pw = UUID.randomUUID().toString();

    mockMvc
        .perform(
            post("/api/auth/sign-up")
                .contentType(MediaType.APPLICATION_JSON)
                .content(signUpJson(email, pw)))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(containsStringIgnoringCase("email")));
  }
}
