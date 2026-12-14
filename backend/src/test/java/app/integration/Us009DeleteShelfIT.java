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
 * Integration tests for US-009 (delete a shelf and its books), calling DELETE
 * /api/shelves/{shelfId} (and, to set up users, shelves and books, POST /api/auth/sign-up, POST
 * /api/auth/sign-in, POST /api/shelves, POST /api/shelves/{shelfId}/books and GET endpoints)
 * through MockMvc. One test per reviewed test case.
 */
@SpringBootTest
@AutoConfigureMockMvc
class Us009DeleteShelfIT {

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
    String body = result.getResponse().getContentAsString();
    Matcher matcher = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(body);
    assertThat(matcher.find()).as("a shelf id-bearing response body: " + body).isTrue();
    return matcher.group(1);
  }

  /** Adds a book with the given title and author to the given shelf for the given token's user. */
  private void addBook(String token, String shelfId, String title, String author) throws Exception {
    mockMvc
        .perform(
            post("/api/shelves/" + shelfId + "/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookJson(title, author)))
        .andExpect(status().is2xxSuccessful());
  }

  @Test
  void testTc054DeletingAShelfCascadesToDeleteItsBooks() throws Exception {
    String token = freshUserToken("mia.tc054");
    String shelfId = createShelf(token, "Sci-Fi Favorites");
    addBook(token, shelfId, "Dune", "Frank Herbert");
    addBook(token, shelfId, "Foundation", "Isaac Asimov");

    mockMvc
        .perform(
            delete("/api/shelves/" + shelfId).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().is2xxSuccessful());

    MvcResult listResult =
        mockMvc
            .perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andReturn();
    String listBody = listResult.getResponse().getContentAsString();
    assertThat(listBody)
        .as("the deleted shelf must no longer be listed")
        .doesNotContainIgnoringCase("Sci-Fi Favorites");

    mockMvc
        .perform(
            get("/api/shelves/" + shelfId + "/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isNotFound());
  }

  @Test
  void testTc056DeletingAnotherUsersShelfIsRejectedAndTheShelfRemainsIntact() throws Exception {
    String tokenPriya = freshUserToken("priya.tc056");
    String shelfId = createShelf(tokenPriya, "Classic Novels");
    addBook(tokenPriya, shelfId, "Pride and Prejudice", "Jane Austen");

    String tokenVictor = freshUserToken("victor.tc056");

    mockMvc
        .perform(
            delete("/api/shelves/" + shelfId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenVictor))
        .andExpect(status().isNotFound());

    MvcResult listResult =
        mockMvc
            .perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenPriya))
            .andExpect(status().is2xxSuccessful())
            .andExpect(content().string(containsStringIgnoringCase("Classic Novels")))
            .andReturn();
    assertThat(listResult.getResponse().getContentAsString())
        .as("the shelf must still be listed for its owner")
        .containsIgnoringCase("Classic Novels");

    mockMvc
        .perform(
            get("/api/shelves/" + shelfId + "/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenPriya))
        .andExpect(status().is2xxSuccessful())
        .andExpect(content().string(containsStringIgnoringCase("Pride and Prejudice")));
  }

  @Test
  void testTc057DeletingANonExistentOrAlreadyDeletedShelfReportsNotFoundWithNoSideEffects()
      throws Exception {
    String token = freshUserToken("sana.tc057");
    String shelfId = createShelf(token, "Cookbooks");
    addBook(token, shelfId, "Salt, Fat, Acid, Heat", "Samin Nosrat");

    mockMvc
        .perform(
            delete("/api/shelves/" + shelfId).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().is2xxSuccessful());

    mockMvc
        .perform(
            delete("/api/shelves/" + shelfId).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isNotFound());

    mockMvc
        .perform(
            delete("/api/shelves/shelf-902-never-existed")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isNotFound());

    MvcResult listResult =
        mockMvc
            .perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andReturn();
    assertThat(listResult.getResponse().getContentAsString())
        .as("the deleted shelf must no longer be listed")
        .doesNotContainIgnoringCase("Cookbooks");
  }

  @Test
  void testTc058DeletedShelfAndItsBooksAreAbsentWhileOtherShelvesRemain() throws Exception {
    String token = freshUserToken("nora.tc058");
    String shelfTravelId = createShelf(token, "Travel Logs");
    addBook(token, shelfTravelId, "Into the Wild", "Jon Krakauer");
    String shelfClassicsId = createShelf(token, "Classics");
    addBook(token, shelfClassicsId, "Moby Dick", "Herman Melville");

    mockMvc
        .perform(
            delete("/api/shelves/" + shelfTravelId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().is2xxSuccessful());

    MvcResult listResult =
        mockMvc
            .perform(get("/api/shelves").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
            .andExpect(status().is2xxSuccessful())
            .andExpect(content().string(containsStringIgnoringCase("Classics")))
            .andReturn();
    assertThat(listResult.getResponse().getContentAsString())
        .as("the deleted shelf must no longer be listed")
        .doesNotContainIgnoringCase("Travel Logs");

    mockMvc
        .perform(
            get("/api/shelves/" + shelfTravelId + "/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().isNotFound());

    mockMvc
        .perform(
            get("/api/shelves/" + shelfClassicsId + "/books")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
        .andExpect(status().is2xxSuccessful())
        .andExpect(content().string(containsStringIgnoringCase("Moby Dick")));
  }
}
