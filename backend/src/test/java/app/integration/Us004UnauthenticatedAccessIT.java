package app.integration;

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
 * Integration tests for US-004 (signed-out visitors see only the sign-in page), calling GET
 * /api/shelves, GET /api/shelves/{shelfId}/books and GET /api/me (and, to obtain and then revoke a
 * session token, POST /api/auth/sign-up, POST /api/auth/sign-in and POST /api/auth/sign-out)
 * through MockMvc, with no valid session, no session at all, or a made-up token. One test per
 * reviewed test case.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us004UnauthenticatedAccessIT {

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

  private String signIn(String email, String pw) throws Exception {
    MvcResult result =
        mockMvc
            .perform(
                post("/api/auth/sign-in")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(credentialsJson(email, pw)))
            .andExpect(status().is2xxSuccessful())
            .andReturn();
    String body = result.getResponse().getContentAsString();
    Matcher matcher = FIRST_STRING_VALUE.matcher(body);
    matcher.find();
    return matcher.group(1);
  }

  @Test
  void testTc001ShelvesListBlockedWithoutASession() throws Exception {
    mockMvc.perform(get("/api/shelves")).andExpect(status().isUnauthorized());
  }

  @Test
  void testTc002BooksListBlockedWithoutASession() throws Exception {
    mockMvc.perform(get("/api/shelves/S-1001/books")).andExpect(status().isUnauthorized());
  }

  @Test
  void testTc003SessionCheckFailsForASignedOutVisitor() throws Exception {
    mockMvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
  }

  @Test
  void testTc004ShelvesListBlockedAfterSignOutWithTheOldToken() throws Exception {
    String email = "dana@example.com";
    String pw = "Gr33nLeaf!2";
    signUp(email, pw);
    String token = signIn(email, pw);

    mockMvc
        .perform(post("/api/auth/sign-out").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().is2xxSuccessful());

    mockMvc
        .perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void testTc005ShelvesListBlockedWithAGarbageSessionToken() throws Exception {
    mockMvc
        .perform(
            get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer garbage-token-xyz123"))
        .andExpect(status().isUnauthorized());
  }
}
