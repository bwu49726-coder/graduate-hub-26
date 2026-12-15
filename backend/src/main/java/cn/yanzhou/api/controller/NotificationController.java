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
@RequestMapping("/api/read")
public class NotificationController {
  private final NotificationService notifications;
  private final SessionAccountResolver sessions;

  public NotificationController(
      NotificationService notifications, SessionAccountResolver sessions) {
    this.notifications = notifications;
    this.sessions = sessions;
  }

  @PostMapping
  public void read(HttpSession session, @RequestBody ReadMessageCommand command) {
    notifications.markRead(sessions.require(session), command);
  }
}
