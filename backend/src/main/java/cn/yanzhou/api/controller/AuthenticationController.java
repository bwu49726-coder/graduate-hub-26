package cn.yanzhou.api.controller;

import cn.yanzhou.api.security.SessionAccountResolver;
import cn.yanzhou.application.command.*;
import cn.yanzhou.application.port.in.*;
import cn.yanzhou.application.dto.UserView;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class AuthenticationController {
  private final AccountUseCase accounts;
  private final SessionAccountResolver sessions;

  public AuthenticationController(AccountUseCase accounts, SessionAccountResolver sessions) {
    this.accounts = accounts;
    this.sessions = sessions;
  }

  @PostMapping("/login")
  public UserView login(HttpServletRequest request, @RequestBody LoginCommand command) {
    UserView user = accounts.login(command);
    request.getSession(true);
    request.changeSessionId();
    request.getSession().setAttribute("user", user.login());
    return user;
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
