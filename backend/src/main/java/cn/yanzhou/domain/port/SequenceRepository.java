package cn.yanzhou.domain.port;

import cn.yanzhou.domain.model.*;
import java.util.*;

public interface SequenceRepository {
  String number(String key, String prefix, int first, int width);
}
