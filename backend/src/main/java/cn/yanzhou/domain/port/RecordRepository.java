package cn.yanzhou.domain.port;

import cn.yanzhou.domain.model.*;
import java.util.*;

public interface RecordRepository {
  List<BusinessRecord> records(String kind);

  List<BusinessRecord> all();

  List<BusinessRecord> configurations();

  BusinessRecord get(long id, boolean lock);

  long insert(String kind, String owner, Map<String, String> data, List<String> flow);

  void update(
      BusinessRecord record, Map<String, String> data, String state, int stage, boolean removed);

  void replaceSteps(long id, List<String> steps);

  void lockWrites();

  List<BusinessRecord> exchange(String kind, long after, int limit);

  void arrangeDemoDates();
}
