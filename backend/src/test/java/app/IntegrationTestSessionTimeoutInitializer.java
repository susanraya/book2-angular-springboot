package app;

import java.util.Map;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Configures the integration test suite's shared Spring context with a short session inactivity
 * lifetime (AC-009): {@code SESSION_INACTIVITY_TIMEOUT_SECONDS=2}, so Us005SessionExpiryIT's test
 * cases can exercise a session's expiry within a few real seconds, as their test cases describe,
 * instead of waiting out the production default of an hour. Runs during context preparation, before
 * any bean (in particular {@code AuthService}, whose constructor reads this value) is created, and
 * at the highest property-source precedence, so it is never shadowed by an ambient OS environment
 * variable of the same name.
 *
 * <p>Registered in {@code src/test/resources/META-INF/spring.factories}, so {@code
 * SpringApplication} picks it up for every test that boots the full context, the same way it would
 * for a production run.
 */
public class IntegrationTestSessionTimeoutInitializer
    implements ApplicationContextInitializer<ConfigurableApplicationContext> {

  @Override
  public void initialize(ConfigurableApplicationContext applicationContext) {
    ConfigurableEnvironment environment = applicationContext.getEnvironment();
    environment
        .getPropertySources()
        .addFirst(
            new MapPropertySource(
                "integrationTestSessionTimeout",
                Map.of("SESSION_INACTIVITY_TIMEOUT_SECONDS", "2")));
  }
}
