package cn.yanzhou.domain;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.policy.RecordAccess;
import cn.yanzhou.domain.port.*;
import cn.yanzhou.domain.service.*;
import cn.yanzhou.domain.service.rules.AdmissionsRules;
import java.util.*;
import org.junit.jupiter.api.Test;

class AdmissionsPolicyTest {
  private final Account admin = new Account("admin", "管理员", "A", "招生办", true);
  private final Account examiner = new Account("examiner", "考务员", "P", "招生办", true);
  private final Account candidate = new Account("candidate", "考生", "C", "", true);
  private final AccountRepository accounts = mock(AccountRepository.class);
  private final CatalogRepository catalog = mock(CatalogRepository.class);
  private final RecordRepository records = mock(RecordRepository.class);
  private final RecordOperations operations = mock(RecordOperations.class);
  private final RecordReferences refs = new RecordReferences(operations);

  private RecordAccess access(Account actor) {
    when(accounts.users()).thenReturn(List.of(admin, examiner, candidate));
    when(records.records("course")).thenReturn(List.of());
    when(records.configurations()).thenReturn(List.of());
    when(catalog.module(anyString()))
        .thenAnswer(
            invocation ->
                new ModuleDefinition(
                    "招生管理", invocation.getArgument(0), "业务", "", "", "A", List.of()));
    when(operations.module(anyString()))
        .thenAnswer(
            invocation ->
                new ModuleDefinition(
                    "招生管理", invocation.getArgument(0), "业务", "", "", "A", List.of()));
    when(operations.records(anyString())).thenReturn(List.of());
    return new RecordAccess(records, catalog, accounts, actor);
  }

  private BusinessRecord record(String kind, String owner, String state, Map<String, String> data) {
    return new BusinessRecord(
        1, kind, owner, new HashMap<>(data), state, List.of("A"), 0, 0, false, "", "");
  }

  @Test
  void candidateMayNotMaintainExamScoreOrResultRows() {
    var candidateAccess = access(candidate);
    var exam = new AdmissionsRules(operations, refs);
    assertFalse(candidateAccess.manages("exam"));
    assertFalse(candidateAccess.create(catalog.module("exam")));
    assertFalse(candidateAccess.manages("result"));
    assertFalse(candidateAccess.create(catalog.module("result")));
    var examData =
        new HashMap<String, String>(
            Map.of("总分", "392", "政治", "74", "外语", "80", "业务课一", "115", "业务课二", "123"));
    assertThrows(
        RuntimeException.class,
        () -> exam.validate(candidateAccess, "exam", "candidate", examData, 0));
    assertThrows(
        RuntimeException.class,
        () ->
            exam.validate(
                candidateAccess, "result", "candidate", new HashMap<>(Map.of("复试成绩", "80")), 0));
    assertThrows(
        RuntimeException.class,
        () ->
            exam.validate(
                candidateAccess, "offer", "candidate", new HashMap<>(Map.of("状态", "复试通过")), 0));
    assertThrows(
        RuntimeException.class,
        () ->
            exam.validate(
                candidateAccess, "recheck", "candidate", new HashMap<>(Map.of("复核后成绩", "95")), 0));
  }

  @Test
  void publishedResultCreatesCandidateOwnedOfferEntry() {
    var effects =
        new ApprovalEffects(
            operations, refs, mock(ScheduleConstraints.class), mock(DegreeEligibility.class));
    var result =
        record(
            "result",
            "candidate",
            "已通过",
            Map.of("结果", "通过", "姓名", "考生", "报考专业", "计算机", "年度", "2026"));
    effects.apply(result, "admin", "");
    verify(operations)
        .insert(
            eq("offer"),
            eq("candidate"),
            argThat(data -> data.get("状态").equals("复试通过")),
            anyList(),
            eq("admin"));
  }

  @Test
  void examinerMayRecheckButOnlyAdministratorMayPublishFinalExamResult() {
    when(accounts.users()).thenReturn(List.of(admin, examiner, candidate));
    when(records.records("course")).thenReturn(List.of());
    when(records.configurations()).thenReturn(List.of());
    when(catalog.module(anyString()))
        .thenAnswer(
            call -> {
              String kind = call.getArgument(0);
              return new ModuleDefinition(
                  "招生管理",
                  kind,
                  "业务",
                  Set.of("recheck", "exam", "result", "offer", "interview", "mail", "notice")
                          .contains(kind)
                      ? "C"
                      : "",
                  "C",
                  "A",
                  List.of());
            });
    RecordAccess staff = access(examiner), applicant = access(candidate);
    assertFalse(applicant.canMaintainAdmissionsCatalog());
    var rules = new AdmissionsRules(operations, refs);
    assertThrows(
        RuntimeException.class, () -> rules.validate(applicant, "exam", "candidate", Map.of(), 0));
    assertThrows(
        RuntimeException.class,
        () ->
            rules.validate(
                applicant, "result", "candidate", new HashMap<>(Map.of("复试成绩", "82")), 0));
    assertThrows(
        RuntimeException.class,
        () -> rules.validate(staff, "result", "candidate", new HashMap<>(Map.of("复试成绩", "82")), 0));
    assertDoesNotThrow(
        () ->
            rules.validate(
                access(admin), "result", "candidate", new HashMap<>(Map.of("复试成绩", "82")), 0));
  }

  @Test
  void newlyCreatedApplicantsAlwaysBelongToAuthenticatedCandidate() {
    Account principal = new Account("candidate", "考生", "C", "", true);
    var recordOps = mock(RecordRepository.class);
    var catalogPort = mock(CatalogRepository.class);
    var accountsPort = mock(AccountRepository.class);
    when(accountsPort.find("candidate")).thenReturn(Optional.of(principal));
    when(accountsPort.users())
        .thenReturn(List.of(principal, new Account("other", "其他考生", "C", "", true)));
    when(accountsPort.find("other"))
        .thenReturn(Optional.of(new Account("other", "其他考生", "C", "", true)));
    when(recordOps.records("course")).thenReturn(List.of());
    when(recordOps.configurations()).thenReturn(List.of());
    when(recordOps.records("interview"))
        .thenReturn(
            List.of(
                new BusinessRecord(
                    2,
                    "interview",
                    "candidate",
                    Map.of("结果", "通过"),
                    "已通过",
                    List.of(),
                    0,
                    0,
                    false,
                    "",
                    "")));
    when(recordOps.records("quitInterview")).thenReturn(List.of());
    when(recordOps.insert(eq("interviewFile"), eq("candidate"), anyMap(), anyList()))
        .thenReturn(23L);
    AttachmentRepository attachmentPort = mock(AttachmentRepository.class);
    when(attachmentPort.canReference(eq("fake"), eq("candidate"), eq(false))).thenReturn(true);
    when(recordOps.get(23L, false))
        .thenReturn(
            new BusinessRecord(
                23,
                "interviewFile",
                "candidate",
                Map.of(),
                "待审核",
                List.of("A"),
                0,
                0,
                false,
                "",
                ""));
    ModuleDefinition interviewFileModule =
        new ModuleDefinition(
            "招生管理",
            "interviewFile",
            "复试材料",
            "C",
            "C",
            "A",
            List.of(
                new FieldDefinition("姓名", "textline", true),
                new FieldDefinition("账号", "user", true),
                new FieldDefinition("材料名称", "textline", true),
                new FieldDefinition("材料类别", "资格/其他", true),
                new FieldDefinition("说明", "text", false),
                new FieldDefinition("附件", "file", true)));
    when(catalogPort.module("interviewFile")).thenReturn(interviewFileModule);
    when(catalogPort.modules()).thenReturn(List.of(interviewFileModule));
    var access = new RecordAccess(recordOps, catalogPort, accountsPort, principal);
    var codec =
        new cn.yanzhou.infrastructure.serialization.JacksonDocumentCodec(
            new com.fasterxml.jackson.databind.ObjectMapper());
    var audit = mock(AuditRepository.class);
    var sequence = mock(SequenceRepository.class);
    var notifications = mock(NotificationRepository.class);
    var ops = new RecordOperations(recordOps, catalogPort, audit, sequence, codec);
    var references = new RecordReferences(ops);
    var directory = new AccountDirectory(accountsPort);
    var form =
        new cn.yanzhou.domain.service.FormValidationPolicy(
            ops, references, directory, attachmentPort);
    var admissions = new AdmissionsRules(ops, references);
    var workflow =
        new cn.yanzhou.domain.service.WorkflowService(
            ops,
            references,
            directory,
            audit,
            notifications,
            form,
            new cn.yanzhou.domain.service.RecordBusinessPolicy(
                ops, references, List.of(admissions)),
            new ApprovalRoutingPolicy(ops, references, directory, mock(DegreeEligibility.class)),
            new ApprovalEffects(
                ops, references, mock(ScheduleConstraints.class), mock(DegreeEligibility.class)));
    workflow.save(
        access,
        "interviewFile",
        new HashMap<>(
            Map.of(
                "姓名", "考生",
                "账号", "other",
                "材料名称", "证明",
                "材料类别", "其他",
                "说明", "",
                "附件", "fake:file")),
        null);
    verify(recordOps)
        .insert(
            eq("interviewFile"),
            eq("candidate"),
            argThat(data -> data.get("账号").equals("candidate") && data.get("姓名").equals("考生")),
            anyList());
  }
}
