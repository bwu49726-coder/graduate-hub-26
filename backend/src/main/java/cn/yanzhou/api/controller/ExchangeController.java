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
@RequestMapping("/api")
public class ExchangeController {
  private final ExchangeService exchange;
  private final SessionAccountResolver sessions;

  public ExchangeController(ExchangeService exchange, SessionAccountResolver sessions) {
    this.exchange = exchange;
    this.sessions = sessions;
  }

  @GetMapping("/exchange/{kind}")
  public ExchangeResponse export(
      HttpSession session,
      @PathVariable String kind,
      @RequestParam(defaultValue = "0") long after,
      @RequestParam(defaultValue = "200") int limit) {
    return exchange.export(sessions.require(session), kind, after, limit);
  }

  @PostMapping("/deliver/{id}")
  public void deliver(HttpSession session, @PathVariable long id) {
    exchange.deliver(sessions.require(session), id);
  }
}
