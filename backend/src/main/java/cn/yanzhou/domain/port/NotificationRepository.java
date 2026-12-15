package cn.yanzhou.domain.port;

import cn.yanzhou.domain.model.*;
import java.util.*;

public interface NotificationRepository {
  void notify(String recipient, long id, String title);

  List<Notification> messages(String recipient);

  void markRead(String recipient, long id, boolean seen);
}
