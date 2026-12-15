package cn.yanzhou.application.dto;

import cn.yanzhou.domain.model.*;
import java.util.*;

public record WorkspaceResponse(
    Account me,
    List<ModuleView> modules,
    List<RecordView> rows,
    List<Account> users,
    List<Notification> messages,
    List<Map<String, Object>> evaluations,
    boolean gateway,
    boolean demo,
    List<String> clearance) {}
