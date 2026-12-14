package app.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
 * Integration tests for US-002 (sign in with email and password), calling POST /api/auth/sign-in
 * (and, to check the session it grants, GET /api/me and GET /api/shelves) through MockMvc. One test
 * per reviewed test case.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us002SignInIT {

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

  @Test
  void testTc014SignInWithCorrectCredentialsEstablishesASession() throws Exception {
    String email = "luis@example.com";
    String pw = "Str0ngP@ss1";
    signUp(email, pw);

    MvcResult signInResult =
        mockMvc
            .perform(
                post("/api/auth/sign-in")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(credentialsJson(email, pw)))
            .andExpect(status().is2xxSuccessful())
            .andReturn();
    String token = extractToken(signInResult);

    mockMvc
        .perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().is2xxSuccessful())
        .andExpect(content().string(containsStringIgnoringCase(email)));

    mockMvc
        .perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().is2xxSuccessful());
  }

  @Test
  void testTc016SignInWithCorrectEmailButWrongPasswordIsRejected() throws Exception {
    String email = "luis2@example.com";
    String realPw = "Str0ngP@ss1";
    String wrongPw = "WrongP@ssw0rd9";
    signUp(email, realPw);

    mockMvc
        .perform(
            post("/api/auth/sign-in")
                .contentType(MediaType.APPLICATION_JSON)
                .content(credentialsJson(email, wrongPw)))
        .andExpect(status().is4xxClientError())
        .andExpect(content().string(containsStringIgnoringCase("invalid")));
  }

  @Test
  void testTc017SignInWithAnUnregisteredEmailIsRejectedWithTheSameGenericError() throws Exception {
    String registeredEmail = "luis3@example.com";
    String realPw = "Str0ngP@ss1";
    String wrongPw = "WrongP@ssw0rd9";
    signUp(registeredEmail, realPw);

    MvcResult wrongPasswordResult =
        mockMvc
            .perform(
                post("/api/auth/sign-in")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(credentialsJson(registeredEmail, wrongPw)))
            .andExpect(status().is4xxClientError())
            .andReturn();

    String unregisteredEmail = "nouser@example.com";
    MvcResult unregisteredEmailResult =
        mockMvc
            .perform(
                post("/api/auth/sign-in")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(credentialsJson(unregisteredEmail, wrongPw)))
            .andExpect(status().is4xxClientError())
            .andReturn();

    assertThat(unregisteredEmailResult.getResponse().getStatus())
        .as("same status as the wrong-password case")
        .isEqualTo(wrongPasswordResult.getResponse().getStatus());
    assertThat(unregisteredEmailResult.getResponse().getContentAsString())
        .as("the same generic invalid-credentials message, word for word")
        .isEqualTo(wrongPasswordResult.getResponse().getContentAsString());
  }
}
