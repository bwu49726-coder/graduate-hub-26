package cn.yanzhou.domain;

import static org.mockito.Mockito.*;

import cn.yanzhou.domain.model.BusinessRecord;
import cn.yanzhou.domain.service.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class ApprovalEffectsTest {
  @Test
  void legacyRecheckWithoutOptionalResultDoesNotRewriteExam() {
    RecordOperations records = mock(RecordOperations.class);
    RecordReferences references = mock(RecordReferences.class);
    ScheduleConstraints schedule = mock(ScheduleConstraints.class);
    ApprovalEffects effects =
        new ApprovalEffects(records, references, schedule, mock(DegreeEligibility.class));
    BusinessRecord record =
        new BusinessRecord(
            1,
            "recheck",
            "candidate",
            Map.of("科目", "外语", "复核理由", "核验总分"),
            "待审核",
            List.of("A"),
            0,
            0,
            false,
            "",
            "");
    effects.apply(record, "admin", "确认原成绩");
    verifyNoInteractions(records, references, schedule);
  }
}
