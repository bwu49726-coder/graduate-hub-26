package cn.yanzhou.api.security;

import cn.yanzhou.application.service.AccountService;
import cn.yanzhou.domain.model.Account;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

@Component
public class SessionAccountResolver {
  private final AccountService accounts;

  public SessionAccountResolver(AccountService accounts) {
    this.accounts = accounts;
  }

  public Account require(HttpSession session) {
    return accounts.current((String) session.getAttribute("user"));
  }
}
