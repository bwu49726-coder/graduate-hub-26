package cn.yanzhou.application.dto;

import java.util.*;

public record WorkspaceResponse(
    UserView me,
    List<ModuleView> modules,
    List<RecordView> rows,
    List<UserView> users,
    List<NotificationView> messages,
    List<Map<String, Object>> evaluations,
    boolean gateway,
    List<String> clearance) {}
