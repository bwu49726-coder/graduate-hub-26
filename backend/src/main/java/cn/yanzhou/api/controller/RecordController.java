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
public class RecordController {
  private final RecordCommandService commands;
  private final AcademicApplicationService academic;
  private final SessionAccountResolver sessions;

  public RecordController(
      RecordCommandService commands,
      AcademicApplicationService academic,
      SessionAccountResolver sessions) {
    this.commands = commands;
    this.academic = academic;
    this.sessions = sessions;
  }

  @PostMapping("/records")
  public List<Long> change(HttpSession session, @RequestBody List<RecordCommand> request) {
    return commands.execute(sessions.require(session), request);
  }

  @PostMapping("/batch")
  public int batch(HttpSession session, @RequestBody BatchCommand command) {
    return academic.execute(sessions.require(session), command);
  }

  @GetMapping("/history/{id}")
  public List<AuditEvent> history(HttpSession session, @PathVariable long id) {
    return commands.history(sessions.require(session), id);
  }
}
