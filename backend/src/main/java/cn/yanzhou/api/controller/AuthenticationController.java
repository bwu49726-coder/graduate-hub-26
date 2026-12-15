package cn.yanzhou.api.controller;

import cn.yanzhou.api.security.SessionAccountResolver;
import cn.yanzhou.application.command.*;
import cn.yanzhou.application.dto.*;
import cn.yanzhou.application.service.*;
import cn.yanzhou.domain.model.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AuthenticationController {
  private final AccountService accounts;
  private final SessionAccountResolver sessions;
  private final boolean demo;

  public AuthenticationController(
      AccountService accounts,
      SessionAccountResolver sessions,
      @Value("${DEMO:false}") boolean demo) {
    this.accounts = accounts;
    this.sessions = sessions;
    this.demo = demo;
  }

  @GetMapping("/info")
  public Map<String, Boolean> info() {
    return Map.of("demo", demo);
  }

  @PostMapping("/login")
  public Account login(HttpServletRequest request, @RequestBody LoginCommand command) {
    Account account = accounts.login(command);
    request.getSession(true);
    request.changeSessionId();
    request.getSession().setAttribute("user", account.login());
    return account;
  }

  @PostMapping("/logout")
  public void logout(HttpSession session) {
    session.invalidate();
  }

  @PostMapping("/password")
  public void password(HttpSession session, @RequestBody PasswordCommand command) {
    accounts.changePassword(sessions.require(session), command);
    session.invalidate();
  }
}
