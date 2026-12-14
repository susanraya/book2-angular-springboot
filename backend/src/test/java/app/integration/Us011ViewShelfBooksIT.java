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
 * Integration tests for US-011 (view a shelf's books newest-first), calling GET
 * /api/shelves/{shelfId}/books (and, to set up users, shelves and books, POST /api/auth/sign-up,
 * POST /api/auth/sign-in, POST /api/shelves, POST /api/shelves/{shelfId}/books and PATCH
 * /api/books/{bookId}/read) through MockMvc. One test per reviewed test case.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us011ViewShelfBooksIT {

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

  private static final Pattern READ_STATUS = Pattern.compile("\"read\"\\s*:\\s*(true|false)");

  private String extractField(String json, String field) {
    Matcher matcher = fieldPattern(field).matcher(json);
    assertThat(matcher.find()).as("a response containing field " + field + ": " + json).isTrue();
    return matcher.group(1);
  }

  /** Returns the read status (true/false) reported in the object following fromIndex. */
  private boolean readStatusAfter(String body, int fromIndex) {
    Matcher matcher = READ_STATUS.matcher(body);
    assertThat(matcher.find(fromIndex))
        .as("a read status reported at or after index " + fromIndex + ": " + body)
        .isTrue();
    return Boolean.parseBoolean(matcher.group(1));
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

  /** Adds a book with the given title and author to the given shelf, returning its book id. */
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

  /** Toggles the given book between read and not-read. */
  private void toggleRead(String token, String bookId) throws Exception {
    mockMvc
        .perform(
            patch("/api/books/" + bookId + "/read")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().is2xxSuccessful());
  }

  @Test
  void testTc040ShelfBooksListedNewestFirstWithTitleAuthorAndReadStatus() throws Exception {
    String token = freshUserToken("mara040");
    String shelfId = createShelf(token, "Sci-Fi Favorites");

    // b-1 'Dune' by Frank Herbert, added oldest, marked read
    String duneId = addBook(token, shelfId, "Dune", "Frank Herbert");
    toggleRead(token, duneId);

    // b-2 'Neuromancer' by William Gibson, added next, left not-read
    addBook(token, shelfId, "Neuromancer", "William Gibson");

    // b-3 'Foundation' by Isaac Asimov, added newest, left not-read
    addBook(token, shelfId, "Foundation", "Isaac Asimov");

    MvcResult listResult =
        mockMvc
            .perform(
                get("/api/shelves/" + shelfId + "/books")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andExpect(content().string(containsStringIgnoringCase("Foundation")))
            .andExpect(content().string(containsStringIgnoringCase("Isaac Asimov")))
            .andExpect(content().string(containsStringIgnoringCase("Neuromancer")))
            .andExpect(content().string(containsStringIgnoringCase("William Gibson")))
            .andExpect(content().string(containsStringIgnoringCase("Dune")))
            .andExpect(content().string(containsStringIgnoringCase("Frank Herbert")))
            .andReturn();

    String body = listResult.getResponse().getContentAsString();
    int foundationIndex = body.indexOf("Foundation");
    int neuromancerIndex = body.indexOf("Neuromancer");
    int duneIndex = body.indexOf("Dune");

    assertThat(foundationIndex)
        .as("Foundation (newest) listed before Neuromancer: " + body)
        .isGreaterThanOrEqualTo(0)
        .isLessThan(neuromancerIndex);
    assertThat(neuromancerIndex)
        .as("Neuromancer listed before Dune (oldest): " + body)
        .isLessThan(duneIndex);

    assertThat(readStatusAfter(body, foundationIndex))
        .as("Foundation reported not-read: " + body)
        .isFalse();
    assertThat(readStatusAfter(body, neuromancerIndex))
        .as("Neuromancer reported not-read: " + body)
        .isFalse();
    assertThat(readStatusAfter(body, duneIndex)).as("Dune reported read: " + body).isTrue();
  }

  @Test
  void testTc042EmptyShelfReturnsAnEmptyBookListWithoutError() throws Exception {
    String token = freshUserToken("nora042");
    String shelfId = createShelf(token, "Wishlist");

    MvcResult listResult =
        mockMvc
            .perform(
                get("/api/shelves/" + shelfId + "/books")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andReturn();

    String body = listResult.getResponse().getContentAsString();
    assertThat(body.trim()).as("an empty list of books, with no error: " + body).isEqualTo("[]");
  }
}
