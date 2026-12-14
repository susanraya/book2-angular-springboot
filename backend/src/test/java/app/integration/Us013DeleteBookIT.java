package app.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsStringIgnoringCase;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
 * Integration tests for US-013 (delete a book from a shelf), calling DELETE /api/books/{bookId}
 * (and, to set up users, shelves and books, POST /api/auth/sign-up, POST /api/auth/sign-in, POST
 * /api/shelves, POST /api/shelves/{shelfId}/books and GET /api/shelves/{shelfId}/books) through
 * MockMvc. One test per reviewed test case.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us013DeleteBookIT {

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

  /** Fills the given shelf with the given number of plain, numbered filler books. */
  private void fillShelfWithBooks(String token, String shelfId, int count) throws Exception {
    for (int i = 1; i <= count; i++) {
      addBook(token, shelfId, "Filler Book " + i, "Filler Author " + i);
    }
  }

  @Test
  void testTc085DeleteABookRemovesItFromTheShelf() throws Exception {
    String token = freshUserToken("alice085");
    String shelfId = createShelf(token, "Fiction");
    String duneId = addBook(token, shelfId, "Dune", "Frank Herbert");

    mockMvc
        .perform(
            delete("/api/books/" + duneId).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().is2xxSuccessful());

    MvcResult listResult =
        mockMvc
            .perform(
                get("/api/shelves/" + shelfId + "/books")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andExpect(
                content().string(org.hamcrest.Matchers.not(containsStringIgnoringCase("Dune"))))
            .andReturn();

    String body = listResult.getResponse().getContentAsString();
    int bookCount = body.split("\"title\"", -1).length - 1;
    assertThat(bookCount).as("the shelf now holds 0 books: " + body).isEqualTo(0);
  }

  @Test
  void testTc087DeletingAnAlreadyDeletedBookReportsNotFound() throws Exception {
    String token = freshUserToken("alice087");
    String shelfId = createShelf(token, "Fiction");
    String duneId = addBook(token, shelfId, "Dune", "Frank Herbert");

    mockMvc
        .perform(
            delete("/api/books/" + duneId).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().is2xxSuccessful());

    mockMvc
        .perform(
            delete("/api/books/" + duneId).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isNotFound());

    MvcResult listResult =
        mockMvc
            .perform(
                get("/api/shelves/" + shelfId + "/books")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andReturn();
    String body = listResult.getResponse().getContentAsString();
    int bookCount = body.split("\"title\"", -1).length - 1;
    assertThat(bookCount).as("the shelf remains unchanged with 0 books: " + body).isEqualTo(0);
  }

  @Test
  void testTc088DeletingAnotherUsersBookIsRejected() throws Exception {
    String aliceToken = freshUserToken("alice088");
    String shelfId = createShelf(aliceToken, "Classics");
    String hobbitId = addBook(aliceToken, shelfId, "The Hobbit", "J.R.R. Tolkien");

    String eveToken = freshUserToken("eve088");

    mockMvc
        .perform(
            delete("/api/books/" + hobbitId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + eveToken))
        .andExpect(status().isNotFound());

    MvcResult listResult =
        mockMvc
            .perform(
                get("/api/shelves/" + shelfId + "/books")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + aliceToken))
            .andExpect(status().is2xxSuccessful())
            .andExpect(content().string(containsStringIgnoringCase("The Hobbit")))
            .andReturn();

    String body = listResult.getResponse().getContentAsString();
    int bookCount = body.split("\"title\"", -1).length - 1;
    assertThat(bookCount).as("the shelf still holds exactly 1 book: " + body).isEqualTo(1);
  }

  @Test
  void testTc089DeletingABookFreesSpaceToAddANewOneOnAFullShelf() throws Exception {
    String token = freshUserToken("carol089");
    String shelfId = createShelf(token, "Full Shelf");
    String oldBookId = addBook(token, shelfId, "Old Book 1", "Author A");
    fillShelfWithBooks(token, shelfId, 49);

    mockMvc
        .perform(
            delete("/api/books/" + oldBookId).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().is2xxSuccessful());

    MvcResult afterDeleteList =
        mockMvc
            .perform(
                get("/api/shelves/" + shelfId + "/books")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andReturn();
    String afterDeleteBody = afterDeleteList.getResponse().getContentAsString();
    int afterDeleteCount = afterDeleteBody.split("\"title\"", -1).length - 1;
    assertThat(afterDeleteCount)
        .as("the shelf now holds 49 books: " + afterDeleteBody)
        .isEqualTo(49);

    mockMvc
        .perform(
            post("/api/shelves/" + shelfId + "/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson("The New Arrival", "Jane Doe")))
        .andExpect(status().is2xxSuccessful())
        .andExpect(content().string(containsStringIgnoringCase("The New Arrival")))
        .andExpect(content().string(containsStringIgnoringCase("\"read\":false")));

    MvcResult listResult =
        mockMvc
            .perform(
                get("/api/shelves/" + shelfId + "/books")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andExpect(content().string(containsStringIgnoringCase("The New Arrival")))
            .andExpect(
                content()
                    .string(org.hamcrest.Matchers.not(containsStringIgnoringCase("Old Book 1"))))
            .andReturn();

    String body = listResult.getResponse().getContentAsString();
    int bookCount = body.split("\"title\"", -1).length - 1;
    assertThat(bookCount).as("the shelf holds exactly 50 books: " + body).isEqualTo(50);
  }
}
