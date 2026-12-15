package cn.yanzhou.bootstrap;

import static cn.yanzhou.domain.policy.Checks.*;

import cn.yanzhou.application.service.AccountService;
import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.policy.*;
import cn.yanzhou.domain.port.*;
import cn.yanzhou.domain.service.*;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.*;

@Component
public class DemoDataInitializer implements ApplicationRunner {
  private final CatalogRepository catalog;
  private final RecordOperations records;
  private final RecordRepository repository;
  private final AccountRepository accounts;
  private final AccountService accountService;
  private final AuditRepository audit;
  private final NotificationRepository notifications;

  @Value("${INITIAL_PASSWORD}")
  private String password;

  @Value("${DEMO:false}")
  private boolean demo;

  public DemoDataInitializer(
      CatalogRepository catalog,
      RecordOperations records,
      RecordRepository repository,
      AccountRepository accounts,
      AccountService accountService,
      AuditRepository audit,
      NotificationRepository notifications) {
    this.catalog = catalog;
    this.records = records;
    this.repository = repository;
    this.accounts = accounts;
    this.accountService = accountService;
    this.audit = audit;
    this.notifications = notifications;
  }

  long add(String k, String owner, String flow, String... values) {
    var d = new LinkedHashMap<String, String>();
    var fields = catalog.module(k).fields();
    for (int i = 0; i < values.length; i++) d.put(fields.get(i).name(), values[i]);
    return records.insert(
        k,
        owner,
        d,
        flow.isBlank() ? List.of() : List.of(flow.split(">")),
        flow.isBlank() ? "admin" : owner);
  }

  @Transactional
  public void run(ApplicationArguments args) {
    if (!accounts.users().isEmpty()) return;
    accountService.create("admin", demo ? "林知远" : "系统管理员", "A", "研究生院", password);
    if (!demo) return;
    int y = Year.now().getValue();
    String year = "" + y, term = y + "–" + (y + 1) + " 学年第一学期", dept = "计算机学院", major = "计算机科学与技术";
    accountService.create("teacher", "陈明远", "T", dept, password);
    accountService.create("tutor2", "沈青禾", "T", dept, password);
    accountService.create("candidate", "李嘉言", "C", "", password);
    String[] offices = {"财务处", "保卫处", "图书馆", "机关党办"};
    for (int i = 0; i < 4; i++) {
      accountService.create("office" + i, offices[i] + "专员", "P", offices[i], password);
      add("clearRule", "admin", "", offices[i], "office" + i, "" + (i + 1));
    }
    add("semester", "admin", "", term, year + "-09-01", (y + 1) + "-01-24", "当前学期");
    add("department", "admin", "", dept, "CS", "学院", "陈明远");
    add("campus", "admin", "", "滨江校区", "大学路 1 号");
    add("building", "admin", "", "明理楼", "滨江校区", "6");
    add("room", "admin", "", "明理楼 302", "明理楼", "60", "是", "滨江校区");
    add("room", "admin", "", "明理楼 401", "明理楼", "48", "是", "滨江校区");
    add("major", "admin", "", major, "081200", dept, "3", "学术型");
    add("major", "admin", "", "软件工程", "083500", dept, "3", "学术型");
    add("tutor", "teacher", "", "陈明远", major, dept, "教授", "机器学习与视觉计算", "", "主要从事计算机视觉与机器学习研究。");
    add(
        "scheme",
        "admin",
        "",
        "计算机学术硕士培养方案",
        major,
        "" + (y - 2),
        "28",
        "高级算法设计、学术写作",
        "机器学习、分布式系统",
        "完成学术报告和专业实践，按时提交论文。");
    String[] subjects = {"高级算法设计", "学术写作", "机器学习", "分布式系统", "数据可视化", "计算机视觉"};
    for (int i = 0; i < subjects.length; i++)
      add(
          "course",
          "admin",
          "",
          subjects[i],
          "CS50" + i,
          term,
          i < 2 ? "必修" : "选修",
          i == 1 ? "2" : "3",
          i < 4 ? "teacher" : "tutor2",
          "40",
          "",
          "",
          "",
          "",
          i == 5 ? "" : "周" + "一二三四五".charAt(i),
          i == 5 ? "" : i % 2 == 0 ? "1-2" : "3-4",
          i == 5 ? "" : "明理楼 302",
          "48",
          "90",
          "1.2");
    String[] names = {
      "苏予安", "吴昊", "郑雨桐", "张嘉木", "许星河", "宋思源", "林晓月", "顾远舟", "陆闻笙", "周子墨", "王清越", "赵敏", "孙景行",
      "郭思齐", "方宁", "唐欣怡", "邓书言", "程一诺", "何舒", "杨启明", "杨帆", "刘予晨", "蔡一鸣", "马语桐"
    };
    for (int i = 0; i < names.length; i++) {
      String login = i == 0 ? "student" : "s" + i, grade = "" + (y - 2 + i % 3);
      accountService.create(login, names[i], "S", dept, password);
      add(
          "student",
          login,
          "",
          names[i],
          login,
          grade + "06" + String.format("%03d", i + 1),
          i % 4 == 3 ? "软件工程" : major,
          dept,
          grade,
          "研一班",
          "学术型",
          "在读",
          "未申请",
          "teacher",
          "" + (Integer.parseInt(grade) + 2));
      add("selection", login, "", "CS500");
      if (i % 2 == 0) add("selection", login, "", "CS501");
      if (i % 3 == 0) add("mark", login, "", "CS500", "" + login, "" + (95 - i));
    }
    add("dorm", "student", "", "苏予安", "student", "竹园 3 栋 502", "2", year + "-09-01", "入住");
    add(
        "candidate",
        "candidate",
        "",
        "李嘉言",
        "candidate",
        "YZ260001",
        major,
        "浙江",
        "非定向",
        "",
        "",
        year);
    add(
        "exam",
        "candidate",
        "",
        "李嘉言",
        "candidate",
        major,
        "浙江",
        "非定向",
        "392",
        "74",
        "80",
        "115",
        "123",
        year);
    add(
        "interview",
        "candidate",
        "",
        "李嘉言",
        "candidate",
        major,
        LocalDate.now().plusDays(12) + "T09:00",
        "明理楼 302");
    add(
        "guide",
        "admin",
        "",
        (y + 1) + " 年硕士研究生招生简章",
        "" + (y + 1),
        "请在报名截止前核对个人信息，按专业要求提交资格审查材料。");
    add("awardRule", "admin", "", "研究生国家奖学金", "国家奖学金", "5", "20000", "学业优秀，具有创新性科研成果。");
    add("awardRule", "admin", "", "优秀研究生", "评优", "8", "", "综合表现优秀。");
    add("job", "admin", "", "算法课程助教", "助教", dept, "3", "熟悉算法设计与程序开发。");
    add(
        "certRule",
        "admin",
        "",
        "硕士毕业证书 · " + year,
        "毕业证书",
        year,
        "预毕业学生",
        "BY{年}",
        "5",
        "1",
        "专业",
        "学号",
        "升序",
        "HD");
    add(
        "template",
        "admin",
        "",
        "标准毕业证书",
        "毕业证书",
        "兹证明 {姓名} 同学（学号 {学号}）已完成 {专业} 专业培养计划，成绩合格，准予毕业。\n\n证书编号：{证书编号}\n{学校名称}   {日期}",
        "学号");
    add(
        "post",
        "admin",
        "",
        "关于开展研究生中期考核工作的通知",
        "通知",
        "请各学院在本学期结束前组织中期考核。研究生请在线提交中期考核表及自我评定，导师审核后由学院复核。");
    add("post", "admin", "", "研究生学术活动学分认定办法", "规章制度", "参加学术报告后，请保留签到记录并提交活动报告，由导师和学院审核。");
    add("post", "admin", "", "关于下学期研究生选课安排的通知", "通知", "请在选课开放期间登录培养管理，核对课程时间、学分和选课对象后提交选课。");
    add("post", "admin", "", year + " 年研究生奖学金评审工作安排", "通告", "奖学金项目已开放，请通过研工管理提交申请，附个人科研成果和证明材料。");
    add("plan", "student", "T>A", "硕士研究生培养计划", term, "高级算法设计、学术写作", "5", "自然语言处理");
    add("proposal", "s4", "T>A", "面向多源数据的图学习方法", "机器学习", "图表示学习", "比较不同图结构特征。");
    add("scholarship", "s5", "T>A", "研究生国家奖学金", year, "学业成绩优异，参与校级科研项目。");
    add("mark", "s2", "A", "CS500", "s2", "91");
    add("selection", "s7", "A", "CS502");
    add("change", "s3", "A", "邮箱", "student@example.edu", "联系方式更新");
    add("recheck", "candidate", "A", "外语", "核验总分");
    add("achievement", "s8", "A", "视觉特征提取研究", "论文", LocalDate.now().toString(), "已录用");
    add("adjust", "teacher", "A", "CS503", "周三", "5-6", "明理楼 401", "跨学院教学安排");
    add("degree", "student", "A", "苏予安", major, "工学硕士", "异构图表示学习", year, "已确认");
    add("honor", "s1", "A", "优秀研究生", year, "参与学术交流与志愿服务");
    repository.arrangeDemoDates();
    audit.alignDemoDates();
    for (var e : repository.all())
      if (e.pending())
        notifications.notify(
            e.current().equals("T") ? "teacher" : "admin",
            e.id(),
            catalog.module(e.kind()).name() + " · 有一条新待办");
  }
}
