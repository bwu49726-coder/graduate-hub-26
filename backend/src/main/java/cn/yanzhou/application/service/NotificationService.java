package cn.yanzhou.application.service;

import static cn.yanzhou.domain.policy.Checks.*;

import cn.yanzhou.application.command.ReadMessageCommand;
import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.policy.*;
import cn.yanzhou.domain.port.*;
import cn.yanzhou.domain.service.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class NotificationService {
  private final NotificationRepository notifications;

  public NotificationService(NotificationRepository notifications) {
    this.notifications = notifications;
  }

  public void markRead(Account actor, ReadMessageCommand command) {
    check(command.id() >= 0 && (command.seen() == 0 || command.seen() == 1), "消息状态无效");
    notifications.markRead(actor.login(), command.id(), command.seen() == 1);
  }
}
