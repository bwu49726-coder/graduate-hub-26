package cn.yanzhou.application.port.in;

import cn.yanzhou.application.command.ReadMessageCommand;

public interface NotificationUseCase {
  void markRead(String actorLogin, ReadMessageCommand command);
}
