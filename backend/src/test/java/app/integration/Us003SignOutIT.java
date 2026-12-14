package app.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

/**
 * Integration tests for US-003 (sign out), calling POST /api/auth/sign-out (and, to check its
 * effect, POST /api/auth/sign-in, GET /api/me, GET /api/shelves and POST /api/shelves) through
 * MockMvc. One test per reviewed test case.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us003SignOutIT {

  @Autowired private MockMvc mockMvc;

  // No JSON library is on the test classpath here, and the token's field name is not fixed
  // by the API spec (a generic string map): the first quoted string value in the body is
  // taken as the opaque session token.
  private static final Pattern FIRST_STRING_VALUE =
      Pattern.compile("\"[^\"]*\"\\s*:\\s*\"([^\"]+)\"");

  // Hand-built, not a generic JSON library: the two fields' values in this story's cases
  // are plain emails and a fixed-ASCII password with no quote or backslash to escape.
  private String credentialsJson(String email, String pw) {
    return "{\"email\":\"" + email + "\",\"password\":\"" + pw + "\"}";
  }

  private String shelfJson(String name) {
    return "{\"name\":\"" + name + "\"}";
  }

  private void signUp(String email, String pw) throws Exception {
    mockMvc
        .perform(
            post("/api/auth/sign-up")
                .contentType(MediaType.APPLICATION_JSON)
                .content(credentialsJson(email, pw)))
        .andExpect(status().is2xxSuccessful());
  }

  private String extractFirstStringValue(MvcResult result) throws Exception {
    String body = result.getResponse().getContentAsString();
    Matcher matcher = FIRST_STRING_VALUE.matcher(body);
    assertThat(matcher.find()).as("a token-bearing response body: " + body).isTrue();
    String value = matcher.group(1);
    assertThat(value.length()).as("a plausible opaque value").isGreaterThanOrEqualTo(10);
    return value;
  }

  private String signIn(String email, String pw) throws Exception {
    MvcResult result =
        mockMvc
            .perform(
                post("/api/auth/sign-in")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(credentialsJson(email, pw)))
            .andExpect(status().is2xxSuccessful())
            .andReturn();
    return extractFirstStringValue(result);
  }

  // The shelf id is the only field named "id" (or "shelfId") in the generic string map that
  // POST /api/shelves returns; found by key rather than by position, since the token-style
  // first-string-value extractor cannot be relied on to pick the id over the name.
  private String extractShelfId(MvcResult result) throws Exception {
    String body = result.getResponse().getContentAsString();
    Matcher matcher = Pattern.compile("\"(?:shelfId|id)\"\\s*:\\s*\"([^\"]+)\"").matcher(body);
    assertThat(matcher.find()).as("a shelf id in the response body: " + body).isTrue();
    return matcher.group(1);
  }

  @Test
  void testTc008SignOutRevokesTheSessionToken() throws Exception {
    String email = "alice@example.com";
    String pw = "Passw0rd!";
    signUp(email, pw);
    String token = signIn(email, pw);

    mockMvc
        .perform(post("/api/auth/sign-out").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().is2xxSuccessful());

    mockMvc
        .perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void testTc010SigningOutTwiceWithTheSameTokenIsRejectedTheSecondTime() throws Exception {
    String email = "erin@example.com";
    String pw = "Passw0rd!";
    signUp(email, pw);
    String token = signIn(email, pw);

    mockMvc
        .perform(post("/api/auth/sign-out").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().is2xxSuccessful());

    mockMvc
        .perform(post("/api/auth/sign-out").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void testTc011ASessionThatHasBeenInactiveBeyondItsConfiguredLifetimeStopsWorking()
      throws Exception {
    // frank@example.com and the pre-expired token fixture expired-token-F1 are set up by the
    // developer (same case, same names) as a session already inactive beyond the server's
    // configured inactivity lifetime; this test only exercises it through the API.
    String expiredToken = "expired-token-F1";

    mockMvc
        .perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
        .andExpect(status().isUnauthorized());

    mockMvc
        .perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void testTc012ARevokedSessionCannotReachShelvesOrBooks() throws Exception {
    String email = "dave@example.com";
    String pw = "Passw0rd!";
    signUp(email, pw);
    String token = signIn(email, pw);

    MvcResult shelfResult =
        mockMvc
            .perform(
                post("/api/shelves")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(shelfJson("Dave's List")))
            .andExpect(status().is2xxSuccessful())
            .andReturn();
    String shelfId = extractShelfId(shelfResult);

    mockMvc
        .perform(post("/api/auth/sign-out").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().is2xxSuccessful());

    mockMvc
        .perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isUnauthorized());

    mockMvc
        .perform(
            get("/api/shelves/" + shelfId + "/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }
}
