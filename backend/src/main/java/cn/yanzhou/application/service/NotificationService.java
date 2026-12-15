package cn.yanzhou.application.service;

import static cn.yanzhou.domain.policy.Checks.*;

import cn.yanzhou.application.command.ReadMessageCommand;
import cn.yanzhou.application.port.in.NotificationUseCase;
import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.policy.*;
import cn.yanzhou.domain.port.*;
import cn.yanzhou.domain.service.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class NotificationService implements NotificationUseCase {
  private final NotificationRepository notifications;
  private final AccountDirectory accounts;

  public NotificationService(NotificationRepository notifications, AccountDirectory accounts) {
    this.notifications = notifications;
    this.accounts = accounts;
  }

  public void markRead(String actorLogin, ReadMessageCommand command) {
    Account actor = accounts.account(actorLogin);
    check(command.id() >= 0 && (command.seen() == 0 || command.seen() == 1), "消息状态无效");
    notifications.markRead(actor.login(), command.id(), command.seen() == 1);
  }
}
