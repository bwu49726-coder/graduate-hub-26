package cn.yanzhou.domain;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.policy.RecordAccess;
import cn.yanzhou.domain.port.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class RecordAccessTest {
  private final Account student = new Account("student", "学生", "S", "学院", true);
  private final Account teacher = new Account("teacher", "教师", "T", "学院", true);
  private final RecordRepository records = mock(RecordRepository.class);
  private final CatalogRepository catalog = mock(CatalogRepository.class);
  private final AccountRepository accounts = mock(AccountRepository.class);

  private RecordAccess access(Account actor) {
    when(accounts.users()).thenReturn(List.of(student, teacher));
    when(records.records("course"))
        .thenReturn(
            List.of(record("course", "admin", "已生效", Map.of("课程代码", "CS500", "教师", "teacher"))));
    when(records.configurations()).thenReturn(List.of());
    when(catalog.module(anyString()))
        .thenAnswer(
            call ->
                new ModuleDefinition("培养", call.getArgument(0), "业务", "ST", "ST", "A", List.of()));
    return new RecordAccess(records, catalog, accounts, actor);
  }

  private BusinessRecord record(String kind, String owner, String state, Map<String, String> data) {
    return new BusinessRecord(
        1, kind, owner, new HashMap<>(data), state, List.of("A"), 0, 0, false, "", "");
  }

  @Test
  void unpublishedGradesStayWithTeacher() {
    BusinessRecord grade = record("mark", "student", "待审核", Map.of("课程", "CS500", "成绩", "88"));
    assertFalse(access(student).see(grade));
    assertTrue(access(teacher).see(grade));
    assertTrue(access(teacher).canWithdraw(grade));
  }

  @Test
  void returnedGradesCanBeCorrectedByTheirTeacher() {
    BusinessRecord grade = record("mark", "student", "已退回", Map.of("课程", "CS500", "成绩", "88"));
    assertTrue(access(teacher).edit(grade));
    assertFalse(access(student).see(grade));
  }

  @Test
  void preissuedCertificatesAreNotPublished() {
    assertFalse(access(student).see(record("certificate", "student", "已生效", Map.of("状态", "预发放"))));
    assertTrue(access(student).see(record("certificate", "student", "已生效", Map.of("状态", "已发放"))));
    assertFalse(access(student).see(record("certificate", "other", "已生效", Map.of("状态", "已发放"))));
  }

  @Test
  void teacherCanAccessOwnProfileAndAssignedClearance() {
    assertTrue(access(teacher).see(record("tutor", "teacher", "已生效", Map.of("姓名", "教师"))));
    BusinessRecord assigned =
        new BusinessRecord(
            2, "clearance", "student", Map.of(), "待审核", List.of("@teacher"), 0, 0, false, "", "");
    assertTrue(access(teacher).see(assigned));
    assertTrue(access(teacher).review(assigned));
  }

  @Test
  void candidateCannotSetScoreRecheckResult() {
    Account candidate = new Account("candidate", "考生", "C", "", true);
    RecordAccess policy = access(candidate);
    assertTrue(policy.hidden("recheck", "复核后成绩", true));
    assertFalse(policy.hidden("recheck", "复核后成绩", false));
  }

  @Test
  void candidateOnlySeesOwnRecheckAndInterviewMaterials() {
    Account candidate = new Account("candidate", "考生", "C", "", true);
    RecordAccess policy = access(candidate);
    assertTrue(policy.see(record("recheck", "candidate", "待审核", Map.of())));
    assertFalse(policy.see(record("recheck", "other", "已通过", Map.of())));
    assertTrue(policy.see(record("interviewFile", "candidate", "已通过", Map.of())));
    assertFalse(policy.see(record("interviewFile", "other", "已通过", Map.of())));
  }

  @Test
  void teachersCanReadDepartmentRosterWithoutBecomingAdvisor() {
    var data = new HashMap<String, String>();
    data.put("学院", "学院");
    assertTrue(access(teacher).see(record("student", "student", "已生效", data)));
    assertFalse(access(teacher).see(record("student", "other", "已生效", Map.of("学院", "其他学院"))));
  }

  @Test
  void ownCourseMarksArePublishedOnlyAfterApproval() {
    BusinessRecord published = record("mark", "student", "已通过", Map.of("课程", "CS500"));
    assertTrue(access(student).see(published));
  }
}
