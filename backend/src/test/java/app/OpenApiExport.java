package app;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Writes the API's OpenAPI document, the source of the frontend's typed API client.
 *
 * <p>Not a test: its name does not end in Test, so a test run never picks it up. The frontend's
 * {@code npm run gen:api} runs it on its own, from backend/: {@code sh mvnw -q test
 * -Dtest=OpenApiExport -Dsurefire.failIfNoSpecifiedTests=false
 * -Dopenapi.out=../frontend/src/api/openapi.json}.
 */
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiExport {

  @Autowired private MockMvc mockMvc;

  @Test
  void writesTheDocument() throws Exception {
    String document =
        mockMvc
            .perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    Path output = Path.of(System.getProperty("openapi.out", "openapi.json"));
    Path folder = output.toAbsolutePath().getParent();
    if (folder != null) {
      Files.createDirectories(folder);
    }
    Files.writeString(output, document);
  }
}
