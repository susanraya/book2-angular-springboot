package app.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
 * Integration tests for US-008 (rename a shelf), calling PATCH /api/shelves/{shelfId} (and, to set
 * up shelves and sign in users, POST /api/auth/sign-up, POST /api/auth/sign-in, POST /api/shelves
 * and GET /api/shelves) through MockMvc. One test per reviewed test case.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us008RenameShelfIT {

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

  /** Signs up and signs in a fresh user for a given case, returning her token. */
  private String freshUserToken(String emailLocalPart) throws Exception {
    String email = emailLocalPart + "@example.com";
    String secret = freshSecret();
    signUp(email, secret);
    return signIn(email, secret);
  }

  /** Creates a shelf with the given name for the given token's user, returning its shelf id. */
  private String createShelf(String token, String name) throws Exception {
    MvcResult result =
        mockMvc
            .perform(
                post("/api/shelves")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(nameJson(name)))
            .andExpect(status().is2xxSuccessful())
            .andReturn();
    String body = result.getResponse().getContentAsString();
    Matcher matcher = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(body);
    assertThat(matcher.find()).as("a shelf id-bearing response body: " + body).isTrue();
    return matcher.group(1);
  }

  @Test
  void testTc068RenameShelfToAUniqueNameSucceeds() throws Exception {
    String token = freshUserToken("alice.tc068");
    String shelfId = createShelf(token, "Books to read");

    mockMvc
        .perform(
            patch("/api/shelves/" + shelfId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(nameJson("Favourites")))
        .andExpect(status().is2xxSuccessful())
        .andExpect(content().string(containsStringIgnoringCase("Favourites")));

    MvcResult listResult =
        mockMvc
            .perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andExpect(content().string(containsStringIgnoringCase("Favourites")))
            .andReturn();

    String body = listResult.getResponse().getContentAsString();
    int occurrences = body.split("Favourites", -1).length - 1;
    assertThat(occurrences).as("exactly one shelf named \"Favourites\" listed").isEqualTo(1);
  }

  @Test
  void testTc070RenameAnotherUsersShelfIsRejectedAsNotFound() throws Exception {
    String tokenIan = freshUserToken("ian.tc070");
    String shelfIanId = createShelf(tokenIan, "Ian Shelf");

    String tokenHelen = freshUserToken("helen.tc070");

    mockMvc
        .perform(
            patch("/api/shelves/" + shelfIanId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenHelen)
                .contentType(MediaType.APPLICATION_JSON)
                .content(nameJson("Hacked")))
        .andExpect(status().isNotFound());

    MvcResult listResult =
        mockMvc
            .perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenIan))
            .andExpect(status().is2xxSuccessful())
            .andExpect(content().string(containsStringIgnoringCase("Ian Shelf")))
            .andReturn();

    String body = listResult.getResponse().getContentAsString();
    assertThat(body)
        .as("the shelf list must not contain the rejected name")
        .doesNotContainIgnoringCase("Hacked");
  }

  @Test
  void testTc071RenameShelfToANameAlreadyUsedByAnotherOfTheUsersShelvesIsRejected()
      throws Exception {
    String token = freshUserToken("carol.tc071");
    createShelf(token, "Favourites");
    String shelfToReadId = createShelf(token, "To read");

    mockMvc
        .perform(
            patch("/api/shelves/" + shelfToReadId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(nameJson("Favourites")))
        .andExpect(status().isConflict())
        .andExpect(content().string(containsStringIgnoringCase("taken")));

    MvcResult listResult =
        mockMvc
            .perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andExpect(content().string(containsStringIgnoringCase("Favourites")))
            .andExpect(content().string(containsStringIgnoringCase("To read")))
            .andReturn();

    String body = listResult.getResponse().getContentAsString();
    int favouritesOccurrences = body.split("Favourites", -1).length - 1;
    assertThat(favouritesOccurrences)
        .as("still only one shelf named \"Favourites\", no rename applied")
        .isEqualTo(1);
  }

  @Test
  void testTc073RenameShelfToAnEmptyNameIsRejected() throws Exception {
    String token = freshUserToken("eve.tc073");
    String shelfId = createShelf(token, "Notes");

    mockMvc
        .perform(
            patch("/api/shelves/" + shelfId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(nameJson("")))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(containsStringIgnoringCase("name")));

    MvcResult listResult =
        mockMvc
            .perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andExpect(content().string(containsStringIgnoringCase("Notes")))
            .andReturn();

    String body = listResult.getResponse().getContentAsString();
    int notesOccurrences = body.split("Notes", -1).length - 1;
    assertThat(notesOccurrences).as("the shelf is still named \"Notes\"").isEqualTo(1);
  }

  @Test
  void testTc074RenameShelfToANameLongerThan100CharactersIsRejected() throws Exception {
    String token = freshUserToken("frank.tc074");
    String shelfId = createShelf(token, "Travel");
    String tooLongName = "A".repeat(101);

    mockMvc
        .perform(
            patch("/api/shelves/" + shelfId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(nameJson(tooLongName)))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(containsStringIgnoringCase("name")));

    MvcResult listResult =
        mockMvc
            .perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andExpect(content().string(containsStringIgnoringCase("Travel")))
            .andReturn();

    String body = listResult.getResponse().getContentAsString();
    assertThat(body)
        .as("the shelf must not have been renamed to the over-length name")
        .doesNotContain(tooLongName);
  }
}
