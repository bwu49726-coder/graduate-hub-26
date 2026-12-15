package cn.yanzhou.domain.service;

import static cn.yanzhou.domain.policy.Checks.*;
import static cn.yanzhou.domain.policy.RecordValues.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.port.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;

public class RecordReferences {
  private final RecordOperations records;

  public RecordReferences(RecordOperations records) {
    this.records = records;
  }

  public BusinessRecord find(String kind, String field, String value) {
    return records.records(kind).stream()
        .filter(record -> record.val(field).equals(value) && record.valid())
        .findFirst()
        .orElseThrow(() -> new IllegalArgumentException("missing " + kind));
  }

  public List<BusinessRecord> byOwner(String kind, String owner) {
    return records.records(kind).stream().filter(record -> record.owner().equals(owner)).toList();
  }

  public List<BusinessRecord> own(String kind, String owner) {
    return records.records(kind).stream()
        .filter(record -> record.owner().equals(owner) && record.valid())
        .toList();
  }

  public void unique(String kind, String owner, String field, String value, long id) {
    check(
        records.records(kind).stream()
            .noneMatch(
                record ->
                    record.id() != id
                        && active(record)
                        && (owner == null || record.owner().equals(owner))
                        && record.val(field).equals(value)),
        "已有相同记录，请勿重复提交：" + value);
  }
}
