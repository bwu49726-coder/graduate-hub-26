package cn.yanzhou.domain.service;

import static cn.yanzhou.domain.policy.Checks.*;
import static cn.yanzhou.domain.policy.RecordValues.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.port.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;

public class RecordOperations {
  private final RecordRepository repository;
  private final CatalogRepository catalog;
  private final AuditRepository audit;
  private final SequenceRepository sequences;
  private final DocumentCodec codec;

  public RecordOperations(
      RecordRepository repository,
      CatalogRepository catalog,
      AuditRepository audit,
      SequenceRepository sequences,
      DocumentCodec codec) {
    this.repository = repository;
    this.catalog = catalog;
    this.audit = audit;
    this.sequences = sequences;
    this.codec = codec;
  }

  public List<BusinessRecord> records(String kind) {
    return repository.records(kind);
  }

  public List<BusinessRecord> all() {
    return repository.all();
  }

  public BusinessRecord get(long id, boolean lock) {
    return repository.get(id, lock);
  }

  public ModuleDefinition module(String key) {
    return catalog.module(key);
  }

  public Collection<ModuleDefinition> modules() {
    return catalog.modules();
  }

  public String write(Object data) {
    return codec.write(data);
  }

  public long insert(
      String kind, String owner, Map<String, String> data, List<String> flow, String actor) {
    long id = repository.insert(kind, owner, data, flow);
    audit.event(id, actor, flow.isEmpty() ? "新增" : "提交申请", "");
    return id;
  }

  public void update(
      BusinessRecord record, Map<String, String> data, String state, int stage, boolean removed) {
    repository.update(record, data, state, stage, removed);
  }

  public void replaceSteps(long id, List<String> steps) {
    repository.replaceSteps(id, steps);
  }

  public void patch(BusinessRecord record, Map<String, String> changes, String actor) {
    record.data().putAll(changes);
    repository.update(record, record.data(), record.state(), record.stage(), false);
    audit.event(record.id(), actor, "业务联动", String.join("、", changes.keySet()));
  }

  public String number(String key, String prefix, int first, int width) {
    return sequences.number(key, prefix, first, width);
  }
}
