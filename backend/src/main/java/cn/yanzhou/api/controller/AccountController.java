package cn.yanzhou.api.controller;

import cn.yanzhou.api.security.SessionAccountResolver;
import cn.yanzhou.application.command.*;
import cn.yanzhou.application.dto.*;
import cn.yanzhou.application.service.*;
import cn.yanzhou.domain.model.*;
import jakarta.servlet.http.HttpSession;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class AccountController {
  private final AccountService accounts;
  private final SessionAccountResolver sessions;

  public AccountController(AccountService accounts, SessionAccountResolver sessions) {
    this.accounts = accounts;
    this.sessions = sessions;
  }

  @PostMapping
  public void manage(HttpSession session, @RequestBody List<UserCommand> commands) {
    accounts.manage(sessions.require(session), commands);
  }
}
