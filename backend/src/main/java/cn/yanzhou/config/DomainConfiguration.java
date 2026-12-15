package cn.yanzhou.config;

import cn.yanzhou.domain.port.*;
import cn.yanzhou.domain.service.*;
import cn.yanzhou.domain.service.DegreeEligibility;
import cn.yanzhou.domain.service.rules.*;
import java.util.List;
import org.springframework.context.annotation.*;

@Configuration
public class DomainConfiguration {
  @Bean
  public RecordOperations recordOperations(
      RecordRepository records,
      CatalogRepository catalog,
      AuditRepository audit,
      SequenceRepository sequences,
      DocumentCodec codec) {
    return new RecordOperations(records, catalog, audit, sequences, codec);
  }

  @Bean
  public AccountDirectory accountDirectory(AccountRepository accounts) {
    return new AccountDirectory(accounts);
  }

  @Bean
  public RecordReferences recordReferences(RecordOperations records) {
    return new RecordReferences(records);
  }

  @Bean
  public FormValidationPolicy formValidation(
      RecordOperations records,
      RecordReferences references,
      AccountDirectory accounts,
      AttachmentRepository attachments) {
    return new FormValidationPolicy(records, references, accounts, attachments);
  }

  @Bean
  public DegreeEligibility degreeEligibility(
      RecordOperations records, RecordReferences references) {
    return new DegreeEligibility(records, references);
  }

  @Bean
  public ApprovalRoutingPolicy routing(
      RecordOperations records,
      RecordReferences references,
      AccountDirectory accounts,
      DegreeEligibility degreeEligibility) {
    return new ApprovalRoutingPolicy(records, references, accounts, degreeEligibility);
  }

  @Bean
  public ScheduleConstraints scheduleConstraints(
      RecordOperations records, RecordReferences references) {
    return new ScheduleConstraints(records, references);
  }

  @Bean
  public ConfigurationRules configurationRules(RecordOperations records) {
    return new ConfigurationRules(records);
  }

  @Bean
  public FacultyRules facultyRules(RecordOperations records) {
    return new FacultyRules(records);
  }

  @Bean
  public AdmissionsRules admissionsRules(RecordOperations records, RecordReferences references) {
    return new AdmissionsRules(records, references);
  }

  @Bean
  public DegreeRules degreeRules(RecordReferences references, DegreeEligibility eligibility) {
    return new DegreeRules(references, eligibility);
  }

  @Bean
  public EnrollmentRules enrollmentRules(
      RecordOperations records,
      RecordReferences references,
      AccountDirectory accounts,
      ScheduleConstraints schedule) {
    return new EnrollmentRules(records, references, accounts, schedule);
  }

  @Bean
  public EducationRules educationRules(
      RecordOperations records, RecordReferences references, ScheduleConstraints schedule) {
    return new EducationRules(records, references, schedule);
  }

  @Bean
  public StudentAffairsRules studentAffairsRules(RecordReferences references) {
    return new StudentAffairsRules(references);
  }

  @Bean
  public RecordBusinessPolicy businessRules(
      RecordOperations records, RecordReferences references, List<BusinessRule> policies) {
    return new RecordBusinessPolicy(records, references, policies);
  }

  @Bean
  public ApprovalEffects approvalEffects(
      RecordOperations records,
      RecordReferences references,
      ScheduleConstraints rules,
      DegreeEligibility degreeEligibility) {
    return new ApprovalEffects(records, references, rules, degreeEligibility);
  }

  @Bean
  public WorkflowService workflows(
      RecordOperations records,
      RecordReferences references,
      AccountDirectory accounts,
      AuditRepository audit,
      NotificationRepository notifications,
      FormValidationPolicy form,
      RecordBusinessPolicy rules,
      ApprovalRoutingPolicy routing,
      ApprovalEffects effects) {
    return new WorkflowService(
        records, references, accounts, audit, notifications, form, rules, routing, effects);
  }

  @Bean
  public AcademicService academicService(RecordOperations records, RecordReferences references) {
    return new AcademicService(records, references);
  }
}
