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
@RequestMapping("/api/workspace")
public class WorkspaceController {
  private final WorkspaceService workspace;
  private final SessionAccountResolver sessions;

  public WorkspaceController(WorkspaceService workspace, SessionAccountResolver sessions) {
    this.workspace = workspace;
    this.sessions = sessions;
  }

  @GetMapping
  public WorkspaceResponse get(HttpSession session) {
    return workspace.load(sessions.require(session));
  }
}
