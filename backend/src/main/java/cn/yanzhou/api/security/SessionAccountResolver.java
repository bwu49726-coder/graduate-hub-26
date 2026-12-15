package cn.yanzhou.api.security;

import cn.yanzhou.application.port.in.SessionUseCase;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

@Component
public class SessionAccountResolver {
  private final SessionUseCase accounts;

  public SessionAccountResolver(SessionUseCase accounts) {
    this.accounts = accounts;
  }

  public String require(HttpSession session) {
    return accounts.loginName((String) session.getAttribute("user"));
  }
}
