package cn.yanzhou.domain.port;

import cn.yanzhou.domain.model.*;
import java.util.*;

public interface DocumentCodec {
  String write(Object value);
}
