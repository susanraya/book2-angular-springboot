package app.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import app.model.Session;
import app.model.SessionRepository;
import app.model.User;
import jakarta.servlet.FilterChain;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

class TokenAuthenticationFilterTest {

  private Session sessionWith(
      LocalDateTime lastActiveAt, LocalDateTime expiresAt, boolean revoked) {
    Session session = new Session();
    session.setToken("tok");
    session.setUser(new User());
    session.setCreatedAt(lastActiveAt);
    session.setLastActiveAt(lastActiveAt);
    session.setExpiresAt(expiresAt);
    session.setRevoked(revoked);
    return session;
  }

  @Test
  void testAc009RejectsASessionInactiveBeyondItsConfiguredLifetime() throws Exception {
    SessionRepository sessionRepository = Mockito.mock(SessionRepository.class);
    LocalDateTime longAgo = LocalDateTime.now().minusDays(1);
    when(sessionRepository.findByToken("tok"))
        .thenReturn(Optional.of(sessionWith(longAgo, longAgo.plusSeconds(2), false)));
    TokenAuthenticationFilter filter = new TokenAuthenticationFilter(sessionRepository);
    SecurityContextHolder.clearContext();

    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader("Authorization", "Bearer tok");
    FilterChain chain = Mockito.mock(FilterChain.class);

    filter.doFilter(request, new MockHttpServletResponse(), chain);

    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    verify(sessionRepository, Mockito.never()).save(any(Session.class));
  }

  @Test
  void testAc009SlidesTheExpiryForwardOnAnActiveSession() throws Exception {
    SessionRepository sessionRepository = Mockito.mock(SessionRepository.class);
    LocalDateTime now = LocalDateTime.now();
    Session session = sessionWith(now.minusSeconds(1), now.plusSeconds(1), false);
    when(sessionRepository.findByToken("tok")).thenReturn(Optional.of(session));
    when(sessionRepository.save(any(Session.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));
    TokenAuthenticationFilter filter = new TokenAuthenticationFilter(sessionRepository);
    SecurityContextHolder.clearContext();

    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader("Authorization", "Bearer tok");
    FilterChain chain = Mockito.mock(FilterChain.class);

    filter.doFilter(request, new MockHttpServletResponse(), chain);

    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
    ArgumentCaptor<Session> captor = ArgumentCaptor.forClass(Session.class);
    verify(sessionRepository).save(captor.capture());
    Session saved = captor.getValue();
    assertThat(saved.getExpiresAt()).isAfter(session.getLastActiveAt().plusSeconds(1));
  }

  @Test
  void testAc010RejectsARevokedSession() throws Exception {
    SessionRepository sessionRepository = Mockito.mock(SessionRepository.class);
    LocalDateTime now = LocalDateTime.now();
    when(sessionRepository.findByToken("tok"))
        .thenReturn(Optional.of(sessionWith(now, now.plusMinutes(60), true)));
    TokenAuthenticationFilter filter = new TokenAuthenticationFilter(sessionRepository);
    SecurityContextHolder.clearContext();

    MockHttpServletRequest request = new MockHttpServletRequest();
    request.addHeader("Authorization", "Bearer tok");
    FilterChain chain = Mockito.mock(FilterChain.class);

    filter.doFilter(request, new MockHttpServletResponse(), chain);

    assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
  }
}
