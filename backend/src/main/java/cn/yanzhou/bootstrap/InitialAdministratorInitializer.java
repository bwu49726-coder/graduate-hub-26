package cn.yanzhou.bootstrap;

import cn.yanzhou.application.port.in.AccountUseCase;
import cn.yanzhou.domain.port.AccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class InitialAdministratorInitializer implements ApplicationRunner {
  private final AccountRepository accounts;
  private final AccountUseCase accountService;

  @Value("${INITIAL_PASSWORD}")
  private String password;

  public InitialAdministratorInitializer(AccountRepository accounts, AccountUseCase accountService) {
    this.accounts = accounts;
    this.accountService = accountService;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (accounts.users().isEmpty())
      accountService.createInitialAdministrator("admin", "系统管理员", "研究生院", password);
  }
}
