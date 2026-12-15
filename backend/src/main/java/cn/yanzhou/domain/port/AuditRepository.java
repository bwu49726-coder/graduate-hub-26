package cn.yanzhou.domain.port;

import cn.yanzhou.domain.model.*;
import java.util.*;

public interface AuditRepository {
  void event(long id, String actor, String action, String note);

  List<AuditEvent> history(long id);

  void alignDemoDates();
}
