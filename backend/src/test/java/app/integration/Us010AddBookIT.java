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
 * Integration tests for US-010 (add a book to a shelf), calling POST /api/shelves/{shelfId}/books
 * and GET /api/shelves/{shelfId}/books (and, to set up users and shelves, POST /api/auth/sign-up,
 * POST /api/auth/sign-in and POST /api/shelves) through MockMvc. One test per reviewed test case.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us010AddBookIT {

  @Autowired private MockMvc mockMvc;

  // No JSON library is on the test classpath here, and the token's / id's field name is not
  // fixed by the API spec (a generic string map): a named-field extractor pulls out the
  // quoted string value that follows a given field name, and the first-quoted-value
  // extractor is used when the field's own name is not fixed either.
  private static Pattern fieldPattern(String field) {
    return Pattern.compile("\"" + field + "\"\\s*:\\s*\"([^\"]+)\"");
  }

  private static final Pattern FIRST_STRING_VALUE =
      Pattern.compile("\"[^\"]*\"\\s*:\\s*\"([^\"]+)\"");

  private String extractField(String json, String field) {
    Matcher matcher = fieldPattern(field).matcher(json);
    assertThat(matcher.find()).as("a response containing field " + field + ": " + json).isTrue();
    return matcher.group(1);
  }

  // A fresh, run-time-generated secret for every signed-up user in this class: never a
  // literal password.
  private String freshSecret() {
    return "Pw-" + UUID.randomUUID();
  }

  // Hand-built, not a generic JSON library: every field value used by this story's cases is
  // a plain email, run-time secret or fixed-ASCII shelf/book name with no quote or backslash
  // to escape.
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
    return extractField(result.getResponse().getContentAsString(), "id");
  }

  /** Adds a book with the given title and author to the given shelf, expecting success. */
  private void addBookExpectingSuccess(String token, String shelfId, String title, String author)
      throws Exception {
    mockMvc
        .perform(
            post("/api/shelves/" + shelfId + "/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson(title, author)))
        .andExpect(status().is2xxSuccessful());
  }

  /** Fills the given shelf with the given number of plain, numbered filler books. */
  private void fillShelfWithBooks(String token, String shelfId, int count) throws Exception {
    for (int i = 1; i <= count; i++) {
      addBookExpectingSuccess(token, shelfId, "Filler Book " + i, "Filler Author " + i);
    }
  }

  @Test
  void testTc076AddABookWithTitleAndAuthorToANonFullShelf() throws Exception {
    String token = freshUserToken("alice076");
    String shelfId = createShelf(token, "Fantasy");

    mockMvc
        .perform(
            post("/api/shelves/" + shelfId + "/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson("The Hobbit", "J.R.R. Tolkien")))
        .andExpect(status().is2xxSuccessful())
        .andExpect(content().string(containsStringIgnoringCase("The Hobbit")))
        .andExpect(content().string(containsStringIgnoringCase("J.R.R. Tolkien")));

    MvcResult listResult =
        mockMvc
            .perform(
                get("/api/shelves/" + shelfId + "/books")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andExpect(content().string(containsStringIgnoringCase("The Hobbit")))
            .andExpect(content().string(containsStringIgnoringCase("J.R.R. Tolkien")))
            .andReturn();

    String body = listResult.getResponse().getContentAsString();
    int occurrences = body.split("The Hobbit", -1).length - 1;
    assertThat(occurrences).as("exactly one book titled \"The Hobbit\" listed").isEqualTo(1);
  }

  @Test
  void testTc078AddTheLastAllowedBookToReachTheShelfLimit() throws Exception {
    String token = freshUserToken("grace078");
    String shelfId = createShelf(token, "Almost Full");
    fillShelfWithBooks(token, shelfId, 49);

    mockMvc
        .perform(
            post("/api/shelves/" + shelfId + "/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson("Book 50", "Final Author")))
        .andExpect(status().is2xxSuccessful())
        .andExpect(content().string(containsStringIgnoringCase("Book 50")))
        .andExpect(content().string(containsStringIgnoringCase("Final Author")));

    MvcResult listResult =
        mockMvc
            .perform(
                get("/api/shelves/" + shelfId + "/books")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andExpect(content().string(containsStringIgnoringCase("Book 50")))
            .andReturn();

    String body = listResult.getResponse().getContentAsString();
    int bookCount = body.split("\"title\"", -1).length - 1;
    assertThat(bookCount).as("exactly 50 books listed on the shelf").isEqualTo(50);
  }

  @Test
  void testTc079RejectAddingABookToAShelfOwnedByAnotherUser() throws Exception {
    String irenesToken = freshUserToken("irene079");
    String shelfId = createShelf(irenesToken, "Private Reads");
    addBookExpectingSuccess(irenesToken, shelfId, "Already There", "Existing Author");

    String henrysToken = freshUserToken("henry079");

    mockMvc
        .perform(
            post("/api/shelves/" + shelfId + "/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + henrysToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson("Intruder Book", "Someone Else")))
        .andExpect(status().isNotFound())
        .andExpect(
            content().string(org.hamcrest.Matchers.not(containsStringIgnoringCase("permission"))));

    MvcResult listResult =
        mockMvc
            .perform(
                get("/api/shelves/" + shelfId + "/books")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + irenesToken))
            .andExpect(status().is2xxSuccessful())
            .andExpect(
                content()
                    .string(org.hamcrest.Matchers.not(containsStringIgnoringCase("Intruder Book"))))
            .andReturn();

    String body = listResult.getResponse().getContentAsString();
    int bookCount = body.split("\"title\"", -1).length - 1;
    assertThat(bookCount).as("the shelf still holds exactly 1 book").isEqualTo(1);
  }

  @Test
  void testTc080RejectAddingABookWithAMissingTitle() throws Exception {
    String token = freshUserToken("bob080");
    String shelfId = createShelf(token, "Mystery");
    fillShelfWithBooks(token, shelfId, 2);

    mockMvc
        .perform(
            post("/api/shelves/" + shelfId + "/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson("", "Agatha Christie")))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(containsStringIgnoringCase("title")))
        .andExpect(content().string(containsStringIgnoringCase("author")));

    MvcResult listResult =
        mockMvc
            .perform(
                get("/api/shelves/" + shelfId + "/books")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andReturn();
    String body = listResult.getResponse().getContentAsString();
    int bookCount = body.split("\"title\"", -1).length - 1;
    assertThat(bookCount).as("the shelf still holds exactly 2 books").isEqualTo(2);
  }

  @Test
  void testTc081RejectAddingABookWithAMissingAuthor() throws Exception {
    String token = freshUserToken("carol081");
    String shelfId = createShelf(token, "Classics");
    fillShelfWithBooks(token, shelfId, 5);

    mockMvc
        .perform(
            post("/api/shelves/" + shelfId + "/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson("1984", "")))
        .andExpect(status().isBadRequest())
        .andExpect(content().string(containsStringIgnoringCase("title")))
        .andExpect(content().string(containsStringIgnoringCase("author")));

    MvcResult listResult =
        mockMvc
            .perform(
                get("/api/shelves/" + shelfId + "/books")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andReturn();
    String body = listResult.getResponse().getContentAsString();
    int bookCount = body.split("\"title\"", -1).length - 1;
    assertThat(bookCount).as("the shelf still holds exactly 5 books").isEqualTo(5);
  }

  @Test
  void testTc083RejectAddingABookToAFullShelf() throws Exception {
    String token = freshUserToken("erin083");
    String shelfId = createShelf(token, "Full Shelf");
    fillShelfWithBooks(token, shelfId, 50);

    mockMvc
        .perform(
            post("/api/shelves/" + shelfId + "/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson("Book 51", "New Author")))
        .andExpect(status().isConflict())
        .andExpect(content().string(containsStringIgnoringCase("full")));

    MvcResult listResult =
        mockMvc
            .perform(
                get("/api/shelves/" + shelfId + "/books")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andExpect(
                content().string(org.hamcrest.Matchers.not(containsStringIgnoringCase("Book 51"))))
            .andReturn();
    String body = listResult.getResponse().getContentAsString();
    int bookCount = body.split("\"title\"", -1).length - 1;
    assertThat(bookCount).as("the shelf still holds exactly 50 books").isEqualTo(50);
  }
}
