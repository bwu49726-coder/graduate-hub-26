package cn.yanzhou;

import static cn.yanzhou.Graduate.*;
import static cn.yanzhou.Workflows.*;
import java.util.*;
import java.util.stream.*;
import java.time.*;
import org.springframework.stereotype.Service;

@Service
class Academic {
 final Store s; final Workflows w;
 Academic(Store s,Workflows w){this.s=s;this.w=w;}
 int schedule(String actor){
  var rooms=s.records("room").stream().filter(e->e.val("可排课").equals("是")).sorted(Comparator.comparingDouble(e->num(e.val("容量")))).toList();
  var courses=s.records("course");int count=0;
  for(var c:courses){if(!c.val("教室").isBlank()&&!c.val("星期").isBlank()&&!c.val("节次").isBlank())continue;
   var d=new HashMap<>(c.data());
   search:for(String slot:List.of("1-2","3-4","5-6","7-8","9-10"))for(String day:List.of("周一","周二","周三","周四","周五"))for(var room:rooms){
    if(num(c.val("容量"))>num(room.val("容量")))continue;
    d.put("星期",day);d.put("节次",slot);d.put("教室",room.val("教室"));
    if(courses.stream().anyMatch(r->r.id()!=c.id()&&overlap(r.data(),d)&&(r.val("教师").equals(c.val("教师"))||r.val("教室").equals(room.val("教室")))))continue;
    s.patch(c,d,actor);count++;break search;
   }
  }return count;
 }
 int batch(String op,Entry rule,List<Long> ids,String actor){
  if(op.equals("schedule"))return schedule(actor);int count=0;
  if(op.equals("archive")){
   for(var st:s.records("student"))if(ids.contains(st.id())){var d=new LinkedHashMap<>(st.data());d.put("类别",st.val("状态").equals("毕业")?"学历档案":"学籍表");d.put("档案内容",s.write(w.own("mark",st.owner()).stream().map(Entry::data).toList()));s.insert("archive",st.owner(),d,List.of(),actor);count++;}return count;
  }
  if(op.equals("snapshot")){
   var data=s.records("student").stream().map(Entry::data).toList();String date=LocalDate.now().toString();s.insert("snapshot",actor,Map.of("快照名称",date+" 学籍快照 · "+data.size()+" 人","统计日期",date,"数据",s.write(data)),List.of(),actor);return 1;
  }
  check(rule!=null&&rule.kind().equals("certRule")&&rule.valid(),"请先选择编号规则");String type=rule.val("类别"),batch=rule.val("批次");
  var certificates=s.records("certificate").stream().filter(e->type.equals(e.val("类别"))&&batch.equals(e.val("批次"))).toList();
  if(op.equals("sync")){
   String year=""+Year.now().getValue();for(var st:s.records("student")){
    if(certificates.stream().anyMatch(c->c.owner().equals(st.owner())))continue;
    boolean qualifies=switch(rule.val("数据来源")){
     case "毕业资格通过"->w.own("graduate",st.owner()).stream().anyMatch(e->e.val("毕业年份").equals(year));
     case "学位授予成功"->w.own("degree",st.owner()).stream().anyMatch(e->e.val("申请年度").equals(year));
     case "学位申请学生"->s.records("degree").stream().anyMatch(e->e.owner().equals(st.owner())&&active(e)&&e.val("申请年度").equals(year));
     case "评阅通过"->w.own("review",st.owner()).stream().anyMatch(e->e.val("结果").equals("通过"));
     default->year.equals(st.val("预计毕业年份"))&&st.val("状态").equals("在读");};
    if(!qualifies)continue;var d=new LinkedHashMap<String,String>();for(String f:List.of("姓名","账号","学号","专业","学院"))d.put(f,st.val(f));d.put("类别",type);d.put("批次",batch);d.put("状态","预发放");s.insert("certificate",st.owner(),d,List.of(),actor);count++;
   }
  }else if(op.equals("number")){
   Comparator<Entry> order=Comparator.comparing((Entry e)->e.val(rule.val("排序字段")),java.text.Collator.getInstance(Locale.CHINA)).thenComparing(e->e.val(rule.val("次排序字段"))).thenComparing(Entry::id);if(rule.val("顺序").equals("降序"))order=order.reversed();
   for(var c:certificates.stream().sorted(order).toList())if(c.val("证书编号").isBlank()&&(ids.isEmpty()||ids.contains(c.id()))){
    String prefix=rule.val("编号前缀").replace("{年}",""+Year.now().getValue());String no=s.number("cert-"+prefix,prefix,Integer.parseInt(rule.val("起始值")),Integer.parseInt(rule.val("流水位数")));w.unique("certificate",null,"证书编号",no,c.id());s.patch(c,Map.of("证书编号",no,"核对编号",rule.val("核对编号前缀")+no.substring(prefix.length())),actor);count++;
   }
  }else throw new IllegalArgumentException();return count;
 }
 List<Map<String,Object>> evaluations(Account actor){if(!actor.is("AT"))return List.of();var list=new ArrayList<Map<String,Object>>();var all=s.records("evaluation");for(var c:s.records("course"))if(actor.admin()||actor.login().equals(c.val("教师"))){var scores=all.stream().filter(r->r.val("课程").equals(c.val("课程代码"))).mapToDouble(r->num(r.val("评分"))).summaryStatistics();list.add(Map.of("课程",c.val("课程名称"),"学期",c.val("学期"),"教师",c.val("教师"),"评价人数",scores.getCount(),"平均评分",scores.getCount()>0?String.format("%.2f",scores.getAverage()):"暂无评价"));}return list;}
}
