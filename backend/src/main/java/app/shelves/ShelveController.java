package app.shelves;

import app.api.ApiError;
import app.model.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Handlers for the signed-in user's shelves. */
@RestController
public class ShelveController {

  private final ShelveService shelveService;

  public ShelveController(ShelveService shelveService) {
    this.shelveService = shelveService;
  }

  /** List the signed-in user's shelves. */
  @Operation(operationId = "get_api_shelves", summary = "List the signed-in user's shelves.")
  @GetMapping("/api/shelves")
  public List<ShelveResponse> getApiShelves() {
    User owner = shelveService.currentUser();
    return shelveService.listShelves(owner);
  }

  /**
   * Create a shelf with a name up to 100 characters. Rejects empty/too-long names and duplicate
   * names for this user.
   */
  @Operation(
      operationId = "post_api_shelves",
      summary =
          "Create a shelf with a name up to 100 characters. Rejects empty/too-long names and"
              + " duplicate names for this user.")
  @ApiResponse(
      responseCode = "400",
      description = "The name is empty or longer than 100 characters.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @ApiResponse(
      responseCode = "409",
      description = "The user already has a shelf with this name.",
      content = @Content(schema = @Schema(implementation = ApiError.class)))
  @PostMapping("/api/shelves")
  public ShelveResponse postApiShelves(@Valid @RequestBody CreateShelveRequest body) {
    User owner = shelveService.currentUser();
    return shelveService.createShelf(owner, body.name());
  }
}
