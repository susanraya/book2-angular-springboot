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
 * Integration tests for US-005 (sessions expire and end when the account is no longer active),
 * calling POST /api/auth/sign-in, POST /api/auth/sign-out, GET /api/me and GET /api/shelves through
 * MockMvc. The test environment configures the session inactivity lifetime to 2 seconds (same
 * configuration the Backend Developer sets up for this story's cases). One test per reviewed test
 * case.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us005SessionExpiryIT {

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

  private void signUp(String email, String pw) throws Exception {
    mockMvc
        .perform(
            post("/api/auth/sign-up")
                .contentType(MediaType.APPLICATION_JSON)
                .content(credentialsJson(email, pw)))
        .andExpect(status().is2xxSuccessful());
  }

  private String extractToken(MvcResult result) throws Exception {
    String body = result.getResponse().getContentAsString();
    Matcher matcher = FIRST_STRING_VALUE.matcher(body);
    assertThat(matcher.find()).as("a token-bearing response body: " + body).isTrue();
    String token = matcher.group(1);
    assertThat(token.length()).as("a plausible opaque token").isGreaterThanOrEqualTo(10);
    return token;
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
    return extractToken(result);
  }

  @Test
  void testTc049SessionRejectedAfterExceedingConfiguredInactivityLifetime() throws Exception {
    String email = "maria@example.com";
    String pw = "Secr3tPass1";
    signUp(email, pw);
    String token = signIn(email, pw);

    // The session inactivity lifetime is configured to 2 seconds for this test environment;
    // wait 3 seconds of inactivity so the lifetime has certainly elapsed before the next call.
    Thread.sleep(3000);

    mockMvc
        .perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isUnauthorized());

    mockMvc
        .perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void testTc050SessionRemainsValidWhenUsedWithinItsConfiguredLifetime() throws Exception {
    String email = "liu@example.com";
    String pw = "Str0ngPass9";
    signUp(email, pw);
    String token = signIn(email, pw);

    mockMvc
        .perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().is2xxSuccessful());
  }

  @Test
  void testTc052SigningOutImmediatelyRevokesTheSessionToken() throws Exception {
    String email = "tom@example.com";
    String pw = "Passw0rd2024";
    signUp(email, pw);
    String token = signIn(email, pw);

    mockMvc
        .perform(post("/api/auth/sign-out").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().is2xxSuccessful());

    mockMvc
        .perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isUnauthorized());

    mockMvc
        .perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }
}
