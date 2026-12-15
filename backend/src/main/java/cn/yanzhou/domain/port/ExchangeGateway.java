package cn.yanzhou.domain.port;

import cn.yanzhou.domain.model.*;
import java.util.*;

public interface ExchangeGateway {
  boolean configured();

  void deliver(BusinessRecord record);
}
