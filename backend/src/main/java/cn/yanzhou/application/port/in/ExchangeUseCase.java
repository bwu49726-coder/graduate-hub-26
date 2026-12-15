package cn.yanzhou.application.port.in;

import cn.yanzhou.application.dto.ExchangeResponse;

public interface ExchangeUseCase {
  ExchangeResponse export(String actorLogin, String kind, long after, int limit);

  void deliver(String actorLogin, long id);
}
