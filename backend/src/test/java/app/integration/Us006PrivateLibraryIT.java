package app.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
 * Integration tests for US-006 (see only my own shelves and books), calling GET /api/shelves, GET
 * /api/shelves/{shelfId}/books, PATCH /api/shelves/{shelfId}, DELETE /api/shelves/{shelfId}, PATCH
 * /api/books/{bookId}/read and DELETE /api/books/{bookId} (and, to set up two users each with their
 * own shelf and book, POST /api/auth/sign-up, POST /api/auth/sign-in, POST /api/shelves and POST
 * /api/shelves/{shelfId}/books) through MockMvc. One test per reviewed test case.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us006PrivateLibraryIT {

  @Autowired private MockMvc mockMvc;

  // A fresh, run-time-generated secret for every signed-up user in this class: never a
  // literal password.
  private String freshSecret() {
    return "Pw-" + UUID.randomUUID();
  }

  // No JSON library is on the test classpath here, and the id field's exact shape is not
  // fixed by the API spec (a generic string map): a named-field extractor pulls out the
  // quoted string value that follows a given field name.
  private static Pattern fieldPattern(String field) {
    return Pattern.compile("\"" + field + "\"\\s*:\\s*\"([^\"]+)\"");
  }

  private String extractField(String json, String field) {
    Matcher matcher = fieldPattern(field).matcher(json);
    assertThat(matcher.find()).as("a response containing field " + field + ": " + json).isTrue();
    return matcher.group(1);
  }

  // Hand-built, not a generic JSON library: every field value used by this story's cases is
  // a plain name, email or fixed-ASCII secret with no quote or backslash to escape.
  private String credentialsJson(String email, String secret) {
    return "{\"email\":\"" + email + "\",\"password\":\"" + secret + "\"}";
  }

  private String nameJson(String name) {
    return "{\"name\":\"" + name + "\"}";
  }

  private String bookJson(String title, String author) {
    return "{\"title\":\"" + title + "\",\"author\":\"" + author + "\"}";
  }

  private void signUp(String email, String secret) throws Exception {
    mockMvc
        .perform(
            post("/api/auth/sign-up")
                .contentType(MediaType.APPLICATION_JSON)
                .content(credentialsJson(email, secret)))
        .andExpect(status().is2xxSuccessful());
  }

  // The session token's own field name is not fixed by the API spec either: the first
  // quoted string value in the sign-in response is taken as the opaque session token.
  private static final Pattern FIRST_STRING_VALUE =
      Pattern.compile("\"[^\"]*\"\\s*:\\s*\"([^\"]+)\"");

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
    return extractField(result.getResponse().getContentAsString(), "id");
  }

  private String addBook(String token, String shelfId, String title, String author)
      throws Exception {
    MvcResult result =
        mockMvc
            .perform(
                post("/api/shelves/" + shelfId + "/books")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(bookJson(title, author)))
            .andExpect(status().is2xxSuccessful())
            .andReturn();
    return extractField(result.getResponse().getContentAsString(), "id");
  }

  /** Alice and Bob, each with their own shelf and book, as set up by every case under C1. */
  private final class Fixture {
    final String aliceToken;
    final String bobToken;
    final String aliceShelfId;
    final String bobShelfId;
    final String bobBookId;

    Fixture(String emailSuffix) throws Exception {
      String aliceEmail = "alice" + emailSuffix + "@example.com";
      String bobEmail = "bob" + emailSuffix + "@example.com";
      String aliceSecret = freshSecret();
      String bobSecret = freshSecret();
      signUp(aliceEmail, aliceSecret);
      signUp(bobEmail, bobSecret);

      aliceToken = signIn(aliceEmail, aliceSecret);
      aliceShelfId = createShelf(aliceToken, "Sci-Fi");
      addBook(aliceToken, aliceShelfId, "Dune", "Frank Herbert");

      bobToken = signIn(bobEmail, bobSecret);
      bobShelfId = createShelf(bobToken, "Mystery");
      bobBookId = addBook(bobToken, bobShelfId, "Gone Girl", "Gillian Flynn");
    }
  }

  @Test
  void testTc029OwnShelvesAndBooksOnlyAreListed() throws Exception {
    Fixture fixture = new Fixture("029");

    mockMvc
        .perform(
            get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.aliceToken))
        .andExpect(status().is2xxSuccessful())
        .andExpect(content().string(containsString("Sci-Fi")))
        .andExpect(content().string(not(containsString("Mystery"))));

    mockMvc
        .perform(
            get("/api/shelves/" + fixture.aliceShelfId + "/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.aliceToken))
        .andExpect(status().is2xxSuccessful())
        .andExpect(content().string(containsString("Dune")))
        .andExpect(content().string(not(containsString("Gone Girl"))));
  }

  @Test
  void testTc031UserWithNoShelvesSeesAnEmptyListNotOtherUsersShelves() throws Exception {
    Fixture fixture = new Fixture("031");
    String carolEmail = "carol031@example.com";
    String carolSecret = freshSecret();
    signUp(carolEmail, carolSecret);
    String carolToken = signIn(carolEmail, carolSecret);

    MvcResult result =
        mockMvc
            .perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + carolToken))
            .andExpect(status().is2xxSuccessful())
            .andExpect(content().string(not(containsString("Sci-Fi"))))
            .andExpect(content().string(not(containsString("Mystery"))))
            .andReturn();

    String body = result.getResponse().getContentAsString();
    assertThat(body.replaceAll("\\s", ""))
        .as("an empty list or object, with no shelf of anyone's in it")
        .isIn("[]", "{}");

    // Silence unused-variable checks on the fixture's other fields: this case needs only
    // that Alice's and Bob's shelves exist and are not shown to Carol.
    assertThat(fixture.aliceShelfId).isNotBlank();
    assertThat(fixture.bobShelfId).isNotBlank();
  }

  @Test
  void testTc032RequestingAnotherUsersShelfReportsNotFound() throws Exception {
    Fixture fixture = new Fixture("032");

    mockMvc
        .perform(
            get("/api/shelves/" + fixture.bobShelfId + "/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.aliceToken))
        .andExpect(status().isNotFound())
        .andExpect(content().string(not(containsString("Gone Girl"))))
        .andExpect(content().string(not(containsString("Mystery"))));
  }

  @Test
  void testTc034RequestingAnotherUsersBookByItsIdentifierReportsNotFound() throws Exception {
    Fixture fixture = new Fixture("034");

    mockMvc
        .perform(
            patch("/api/books/" + fixture.bobBookId + "/read")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.aliceToken))
        .andExpect(status().isNotFound())
        .andExpect(content().string(not(containsString("Gone Girl"))))
        .andExpect(content().string(not(containsString("Gillian Flynn"))));
  }

  @Test
  void testTc035RenamingAnotherUsersShelfIsRejectedAsNotFound() throws Exception {
    Fixture fixture = new Fixture("035");

    mockMvc
        .perform(
            patch("/api/shelves/" + fixture.bobShelfId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(nameJson("Hijacked")))
        .andExpect(status().isNotFound());

    mockMvc
        .perform(
            get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.bobToken))
        .andExpect(status().is2xxSuccessful())
        .andExpect(content().string(containsString("Mystery")))
        .andExpect(content().string(not(containsString("Hijacked"))));
  }

  @Test
  void testTc036DeletingAnotherUsersShelfIsRejectedAsNotFound() throws Exception {
    Fixture fixture = new Fixture("036");

    mockMvc
        .perform(
            delete("/api/shelves/" + fixture.bobShelfId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.aliceToken))
        .andExpect(status().isNotFound());

    mockMvc
        .perform(
            get("/api/shelves/" + fixture.bobShelfId + "/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.bobToken))
        .andExpect(status().is2xxSuccessful())
        .andExpect(content().string(containsString("Gone Girl")));
  }

  @Test
  void testTc037TogglingAnotherUsersBookReadStatusIsRejectedAsNotFound() throws Exception {
    Fixture fixture = new Fixture("037");

    MvcResult before =
        mockMvc
            .perform(
                get("/api/shelves/" + fixture.bobShelfId + "/books")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.bobToken))
            .andExpect(status().is2xxSuccessful())
            .andReturn();

    mockMvc
        .perform(
            patch("/api/books/" + fixture.bobBookId + "/read")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.aliceToken))
        .andExpect(status().isNotFound());

    MvcResult after =
        mockMvc
            .perform(
                get("/api/shelves/" + fixture.bobShelfId + "/books")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.bobToken))
            .andExpect(status().is2xxSuccessful())
            .andExpect(content().string(containsString("Gone Girl")))
            .andReturn();

    assertThat(after.getResponse().getContentAsString())
        .as("Bob's book list, unchanged by Alice's rejected attempt")
        .isEqualTo(before.getResponse().getContentAsString());
  }

  @Test
  void testTc038DeletingAnotherUsersBookIsRejectedAsNotFound() throws Exception {
    Fixture fixture = new Fixture("038");

    mockMvc
        .perform(
            delete("/api/books/" + fixture.bobBookId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.aliceToken))
        .andExpect(status().isNotFound());

    mockMvc
        .perform(
            get("/api/shelves/" + fixture.bobShelfId + "/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + fixture.bobToken))
        .andExpect(status().is2xxSuccessful())
        .andExpect(content().string(containsString("Gone Girl")));
  }
}
