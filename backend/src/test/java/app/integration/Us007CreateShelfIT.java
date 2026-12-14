package app.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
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
 * Integration tests for US-007 (create a shelf), calling POST /api/shelves and GET /api/shelves
 * (and, to sign in a fresh user each time, POST /api/auth/sign-up and POST /api/auth/sign-in)
 * through MockMvc. One test per reviewed test case.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us007CreateShelfIT {

  @Autowired private MockMvc mockMvc;

  // No JSON library is on the test classpath here, and the token's field name is not fixed
  // by the API spec (a generic string map): the first quoted string value in the body is
  // taken as the opaque session token.
  private static final Pattern FIRST_STRING_VALUE =
      Pattern.compile("\"[^\"]*\"\\s*:\\s*\"([^\"]+)\"");

  // A fresh, run-time-generated secret for every signed-up user in this class: never a
  // literal password.
  private String freshSecret() {
    return "Pw-" + UUID.randomUUID();
  }

  // Hand-built, not a generic JSON library: every field value used by this story's cases is
  // a plain email, run-time secret or fixed-ASCII shelf name with no quote or backslash to
  // escape.
  private String credentialsJson(String email, String secret) {
    return "{\"email\":\"" + email + "\",\"password\":\"" + secret + "\"}";
  }

  private String nameJson(String name) {
    return "{\"name\":\"" + name + "\"}";
  }

  private void signUp(String email, String secret) throws Exception {
    mockMvc
        .perform(
            post("/api/auth/sign-up")
                .contentType(MediaType.APPLICATION_JSON)
                .content(credentialsJson(email, secret)))
        .andExpect(status().is2xxSuccessful());
  }

  private String signIn(String email, String secret) throws Exception {
    MvcResult result =
        mockMvc
            .perform(
                post("/api/auth/sign-in")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(credentialsJson(email, secret)))
            .andExpect(status().is2xxSuccessful())
            .andReturn();
    String body = result.getResponse().getContentAsString();
    Matcher matcher = FIRST_STRING_VALUE.matcher(body);
    assertThat(matcher.find()).as("a token-bearing response body: " + body).isTrue();
    return matcher.group(1);
  }

  /** Signs up and signs in a fresh "Maria"-like user for a given case, returning her token. */
  private String freshUserToken(String emailSuffix) throws Exception {
    String email = "maria" + emailSuffix + "@example.com";
    String secret = freshSecret();
    signUp(email, secret);
    return signIn(email, secret);
  }

  @Test
  void testTc060CreateShelfWithUniqueNameSucceeds() throws Exception {
    String token = freshUserToken("060");

    mockMvc
        .perform(
            post("/api/shelves")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(nameJson("To Read")))
        .andExpect(status().is2xxSuccessful())
        .andExpect(content().string(containsStringIgnoringCase("To Read")));

    MvcResult listResult =
        mockMvc
            .perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andExpect(content().string(containsStringIgnoringCase("To Read")))
            .andReturn();

    String body = listResult.getResponse().getContentAsString();
    int occurrences = body.split("To Read", -1).length - 1;
    assertThat(occurrences).as("exactly one shelf named \"To Read\" listed").isEqualTo(1);
  }

  @Test
  void testTc062DuplicateShelfNameIsRejected() throws Exception {
    String token = freshUserToken("062");

    mockMvc
        .perform(
            post("/api/shelves")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(nameJson("To Read")))
        .andExpect(status().is2xxSuccessful());

    mockMvc
        .perform(
            post("/api/shelves")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(nameJson("To Read")))
        .andExpect(status().isConflict())
        .andExpect(content().string(containsStringIgnoringCase("taken")));

    MvcResult listResult =
        mockMvc
            .perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andExpect(content().string(containsStringIgnoringCase("To Read")))
            .andReturn();

    String body = listResult.getResponse().getContentAsString();
    int occurrences = body.split("To Read", -1).length - 1;
    assertThat(occurrences)
        .as("still only one shelf named \"To Read\", no new one added")
        .isEqualTo(1);
  }

  @Test
  void testTc064EmptyShelfNameIsRejected() throws Exception {
    String token = freshUserToken("064");

    mockMvc
        .perform(
            post("/api/shelves")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(nameJson("")))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(containsStringIgnoringCase("name")));
  }

  @Test
  void testTc065ShelfNameOver100CharactersIsRejected() throws Exception {
    String token = freshUserToken("065");
    String tooLongName = "A".repeat(101);

    mockMvc
        .perform(
            post("/api/shelves")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(nameJson(tooLongName)))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(containsStringIgnoringCase("name")));
  }
}
