package app;

import org.springframework.core.Ordered;
import org.springframework.test.context.TestContext;
import org.springframework.test.context.support.AbstractTestExecutionListener;
import org.springframework.test.context.transaction.TestTransaction;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.DefaultTransactionDefinition;

/**
 * Runs every test that starts Spring inside one transaction, rolled back at its end, so no test
 * sees the rows another one made. A MockMvc request runs on the test's thread, so the services it
 * calls join that transaction. Rows the app saves when it starts (an {@code ApplicationRunner})
 * stay: they were saved before the test began. A test marked {@code @Transactional} keeps its own
 * transaction, and a test that starts no Spring is left alone.
 *
 * <p>Registered in {@code src/test/resources/META-INF/spring.factories}.
 */
public class RollbackEachTestListener extends AbstractTestExecutionListener {

  private static final String MANAGER = RollbackEachTestListener.class.getName() + ".manager";
  private static final String STATUS = RollbackEachTestListener.class.getName() + ".status";

  @Override
  public int getOrder() {
    // After Spring's own transaction listener, so a @Transactional test is seen as one.
    return Ordered.LOWEST_PRECEDENCE - 100;
  }

  @Override
  public void beforeTestMethod(TestContext context) {
    if (!context.hasApplicationContext() || TestTransaction.isActive()) {
      return;
    }
    PlatformTransactionManager manager =
        context
            .getApplicationContext()
            .getBeanProvider(PlatformTransactionManager.class)
            .getIfUnique();
    if (manager == null) {
      return;
    }
    context.setAttribute(MANAGER, manager);
    context.setAttribute(STATUS, manager.getTransaction(new DefaultTransactionDefinition()));
  }

  @Override
  public void afterTestMethod(TestContext context) {
    Object manager = context.removeAttribute(MANAGER);
    Object status = context.removeAttribute(STATUS);
    if (manager instanceof PlatformTransactionManager m && status instanceof TransactionStatus s) {
      m.rollback(s);
    }
  }
}
