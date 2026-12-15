package cn.yanzhou.application.port.in;

import cn.yanzhou.application.dto.WorkspaceResponse;
import cn.yanzhou.application.dto.NotificationView;
import java.util.List;

public interface WorkspaceUseCase {
  WorkspaceResponse load(String actorLogin);

  List<NotificationView> messages(String actorLogin);
}
