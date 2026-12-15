package cn.yanzhou;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.*;
import org.springframework.stereotype.Service;
import static cn.yanzhou.Graduate.*;

@Service
class Workflows {
 final Store s;
 Workflows(Store store){s=store;}
 static double num(String x){return x==null||x.isBlank()?0:Double.parseDouble(x);}
 static boolean active(Entry e){return e.valid()||e.pending();}
 static long days(String from,String to){long days=ChronoUnit.DAYS.between(LocalDate.parse(from),LocalDate.parse(to))+1;check(days>0,"结束日期不能早于开始日期");return days;}
 static void window(Entry r){String now=LocalDate.now().toString();check(now.compareTo(r.val("开始日期"))>=0&&(r.val("结束日期").isBlank()||now.compareTo(r.val("结束日期"))<=0),"不在开放时间内");}
 Entry find(String k,String field,String value){return s.records(k).stream().filter(e->e.val(field).equals(value)&&e.valid()).findFirst().orElseThrow(()->new IllegalArgumentException("missing "+k));}
 List<Entry> own(String k,String owner){return s.records(k).stream().filter(e->e.owner().equals(owner)&&e.valid()).toList();}
 void unique(String kind,String owner,String field,String value,long id){check(s.records(kind).stream().noneMatch(e->e.id()!=id&&active(e)&&(owner==null||e.owner().equals(owner))&&e.val(field).equals(value)),"已有相同记录，请勿重复提交："+value);}
 void validate(Access a,Module m,Map<String,String> d,Entry old){
  String k=m.key();Set<String> allowed=new HashSet<>();
  for(Field f:a.fields(m)){
   String name=f.name(),type=f.type();if(a.hidden(k,name,true))continue;allowed.add(name);String val=d.getOrDefault(name,"").trim();d.put(name,val);
   check(!f.required()||!val.isEmpty(),"请填写"+name);if(val.isBlank())continue;
   check(val.length()<=(type.equals("sign")?200000:type.equals("snapshot")?8000000:40000),name+"过长");
   if(type.contains("/"))check(Arrays.asList(type.split("/")).contains(val),"请选择有效的"+name);
   switch(type){
    case "num" -> check(Double.isFinite(num(val))&&num(val)>=0&&num(val)<=1000000000,"请填写有效的"+name);
    case "confirm" -> check(val.equals("已确认"),"请先确认");
    case "date" -> LocalDate.parse(val);
    case "datetime-local" -> LocalDateTime.parse(val);
    case "url" -> check(val.matches("https?://[^\\s]+"),"链接应以 https:// 或 http:// 开头");
    case "sign" -> check(val.startsWith("data:image/png;base64,")&&val.length()>150,"请手写签名");
    case "file" -> {for(String file:val.split(",")){String fid=file.split(":",2)[0];permit(s.db.queryForObject("SELECT count(*) FROM attachments WHERE id=? AND (uploader=? OR ?)",Integer.class,fid,a.actor.login(),a.actor.admin()||old!=null&&Arrays.asList(old.val(name).split(",")).contains(file))>0);}}
    case "kind" -> s.module(val);
    case "user","teacher","staff" -> {Account u=s.account(val);if(!type.equals("user"))check(type.equals("teacher")?u.is("T"):u.is("PATA"),"人员角色不匹配");}
    case "course" -> find("course","课程代码",val);
    case "room" -> find("room","教室",val);
    case "job" -> find("job","岗位名称",val);
    case "award","honor" -> {Entry rule=find("awardRule","名称",val);check(type.equals("honor")==rule.val("类型").equals("评优"),"项目类型不匹配");check(rule.val("截止日期").isEmpty()||rule.val("截止日期").compareTo(LocalDate.now().toString())>=0,"已超过申请截止日期");}
   }
  }
  d.keySet().retainAll(allowed);if(old!=null)old.data().forEach((name,value)->{if(!allowed.contains(name)&&a.hidden(k,name,true))d.put(name,value);});
  if(!d.getOrDefault("开始日期","").isEmpty()&&!d.getOrDefault("结束日期","").isEmpty()){long n=days(d.get("开始日期"),d.get("结束日期"));if(k.equals("leave"))d.put("天数",""+n);}
  if(k.equals("travel"))d.put("天数",""+days(d.get("离校日期"),d.get("返校日期")));
 }
 List<String> flow(Access a,Module m,String owner,Map<String,String> d){
  String k=m.key(),route=m.flow();Entry st=a.students.get(owner);
  if(k.equals("degree")){
   check(st!=null,"请先完善学籍");for(var r:s.records("degreeRule"))if(r.val("学生类型").equals(st.val("学生类型"))){window(r);
    double credits=own("mark",owner).stream().filter(e->num(e.val("成绩"))>=60).map(e->e.val("课程")).distinct().mapToDouble(code->num(find("course","课程代码",code).val("学分"))).sum();check(credits>=num(r.val("最低学分")),"已修学分不足，当前 "+credits+" 学分");check(!r.val("需答辩通过").equals("是")||!own("defense",owner).isEmpty(),"答辩尚未通过");route=r.val("流程").equals("管理员")?"A":"T>A";break;}
  }
  for(var r:a.config("route",k)){
   double n=num(d.get("天数"));if(n<num(r.val("最少天数"))||!r.val("最多天数").isBlank()&&n>num(r.val("最多天数")))continue;
   window(r);route=r.val("流程");check(!r.val("要求签名").equals("是")||!d.getOrDefault("签名","").isBlank(),"需要电子签名");check(!r.val("要求附件").equals("是")||!d.getOrDefault("附件","").isBlank(),"需要上传附件");break;
  }
  if(k.equals("clearance")){
   var list=s.records("clearRule").stream().sorted(Comparator.comparingDouble(e->num(e.val("顺序")))).map(r->"@"+r.val("审核人员")).toList();check(!list.isEmpty(),"请先为各离校部门指定审核人员");return list;
  }
  if(route.isBlank())return List.of();List<String> steps=new ArrayList<>();
  for(String step:route.split(">")){
   if(step.equals("T")){
    if(s.account(owner).is("T"))continue;
    if(k.equals("match"))step="@"+d.get("导师");else check(st!=null&&!st.val("导师").isBlank(),"尚未分配导师，请联系学院");
   }
   if(step.startsWith("@")){var reviewer=s.account(step.substring(1));check(reviewer.is("PAT")&&!reviewer.login().equals(owner),"请指定有效审核人员");}else check(step.equals("T")||step.equals("A"),"审核流程格式错误");steps.add(step);
  }
  check(!steps.isEmpty(),"未配置可用的审核环节");return steps;
 }
 void validateBusiness(Access a,String k,String owner,Map<String,String> d,long id){
  var user=a.actor;String code=d.get("课程");Entry st=a.students.get(owner);
  if(code!=null){Entry c=find("course","课程代码",code);s.get(c.id(),true);if(user.is("T")&&Set.of("mark","attendance","adjust").contains(k))permit(c.val("教师").equals(user.login()));}
  if(Set.of("exam","candidate","interview","offer","result","student","dorm","tutor").contains(k))unique(k,owner,"账号",d.getOrDefault("账号",""),id);
  switch(k){
   case "fields" -> {String key=d.get("业务"),name=d.get("字段名");check(name.matches("[\\p{L}0-9_（）-]{1,32}")&&!Set.of("__proto__","constructor","prototype","账号").contains(name),"字段名格式不支持");check(s.module(key).fields().stream().noneMatch(f->f.name().equals(name))&&a.config("fields",key).stream().noneMatch(e->e.id()!=id&&e.val("字段名").equals(name)),"字段已存在");if(d.get("类型").equals("选项"))check(d.get("选项值").contains("/"),"请用 / 分隔多个选项");}
   case "route" -> check(d.get("流程").matches("(A|T|@[\\w.-]+)(>(A|T|@[\\w.-]+))*"),"请使用 T>A 或 @账号>A 格式");
   case "student" -> {check(s.account(owner).is("S"),"请指定学生账号");if(d.get("学号").isBlank())d.put("学号",s.number("student-"+d.get("年级"),d.get("年级"),1,5));unique(k,null,"学号",d.get("学号"),id);}
   case "transfer" -> {if(d.get("异动类型").equals("转专业"))check(!d.get("目标专业").isBlank(),"请填写目标专业");}
   case "move" -> {if(d.get("类型").equals("调宿"))check(!d.get("目标宿舍").isBlank()&&!d.get("目标床位").isBlank(),"请指定目标宿舍和床位");}
   case "room" -> unique(k,null,"教室",d.get("教室"),id);
   case "dorm" -> checkBed(id,d.get("宿舍"),d.get("床位"));
   case "course" -> {unique(k,null,"课程代码",d.get("课程代码"),id);check(num(d.get("容量"))>0,"容量应为正数");if(!d.get("教室").isBlank())checkSlot(d,id);}
   case "selection" -> {unique(k,owner,"课程",code,id);Entry c=find("course","课程代码",code);window(c);check(st!=null&&st.val("状态").equals("在读"),"仅限在读学生选课");for(String f:List.of("专业","年级"))check(c.val("限定"+f).isBlank()||c.val("限定"+f).equals(st.val(f)),"不符合"+f+"限制");var existing=s.records(k).stream().filter(e->active(e)&&e.id()!=id).toList();check(existing.stream().filter(e->e.val("课程").equals(code)).count()<num(c.val("容量")),"名额已满");for(var e:existing)if(e.owner().equals(owner))check(!overlap(c.data(),find("course","课程代码",e.val("课程")).data()),"上课时间冲突");}
   case "mark","evaluation" -> {unique(k,owner,"课程",code,id);check(own("selection",owner).stream().anyMatch(e->e.val("课程").equals(code)),"选课尚未确认");if(k.equals("mark"))check(num(d.get("成绩"))<=100,"成绩应在 0–100 之间");}
   case "recheck" -> check(!own("exam",owner).isEmpty(),"暂无初试成绩");
   case "interviewFile","quitInterview" -> check(!own("interview",owner).isEmpty()&&own("quitInterview",owner).isEmpty(),"不在有效复试名单中");
   case "offerFile","quitOffer" -> check(own("offer",owner).stream().anyMatch(r->!r.val("状态").equals("未录取"))&&own("quitOffer",owner).isEmpty(),"不在有效拟录取名单中");
   case "match" -> {unique(k,owner,"账号","",id);if(d.get("模式").equals("按志愿互选"))check(!d.get("第二志愿").isEmpty()&&!d.get("导师").equals(d.get("第二志愿")),"请填写不同的第二志愿");}
   case "certificate" -> {if(!d.get("证书编号").isBlank())unique(k,null,"证书编号",d.get("证书编号"),id);if(d.get("状态").equals("已发放"))check(!d.get("证书编号").isBlank(),"请先编制证书编号");}
   case "scholarship","honor","assistant" -> {String key=k.equals("assistant")?"岗位":k.equals("honor")?"评优项目":"奖学金";unique(k,owner,key,d.get(key),id);}
   case "duplicate" -> check(num(d.get("重复率"))<=100,"重复率不得超过 100%");
  }
 }
 void checkBed(long id,String room,String bed){check(s.records("dorm").stream().noneMatch(e->e.id()!=id&&!e.val("状态").equals("退宿")&&room.equals(e.val("宿舍"))&&bed.equals(e.val("床位"))),"该床位已被分配");}
 static boolean overlap(Map<String,String> a,Map<String,String>b){return !a.getOrDefault("星期","").isEmpty()&&!a.getOrDefault("节次","").isEmpty()&&List.of("星期","节次","学期").stream().allMatch(k->Objects.equals(a.get(k),b.get(k)));}
 void checkSlot(Map<String,String>d,long id){var room=find("room","教室",d.get("教室"));check(room.val("可排课").equals("是")&&num(room.val("容量"))>=num(d.get("容量")),"教室不可排课或容量不足");for(var c:s.records("course"))if(c.id()!=id&&overlap(d,c.data()))check(!c.val("教师").equals(d.get("教师"))&&!c.val("教室").equals(d.get("教室")),"教室或教师时间冲突");}
 void apply(Entry e,String actor){String owner=e.owner();var d=e.data();switch(e.kind()){
  case "match","change","transfer","delay","rename" -> {
   if(e.kind().equals("rename")){for(var r:own("thesis",owner))if(r.val("论文题目").equals(e.val("原题目")))s.patch(r,Map.of("论文题目",e.val("新题目")),actor);break;}
   var st=own("student",owner).getFirst();Map<String,String> delta=switch(e.kind()){
    case "change"->Map.of(e.val("变更字段"),e.val("新内容"));case "delay"->Map.of("预计毕业年份",e.val("延期至").substring(0,4));case "match"->Map.of("导师",e.steps().getFirst().substring(1));default->e.val("异动类型").equals("转专业")?Map.of("专业",e.val("目标专业")):Map.of("状态",e.val("异动类型").equals("复学")?"在读":e.val("异动类型"));};s.patch(st,delta,actor);
  }
  case "move" -> {var list=own("dorm",owner);check(!list.isEmpty(),"请先分配宿舍");var dorm=list.getFirst();if(e.val("类型").equals("调宿")){checkBed(dorm.id(),e.val("目标宿舍"),e.val("目标床位"));s.patch(dorm,Map.of("宿舍",e.val("目标宿舍"),"床位",e.val("目标床位"),"状态","入住"),actor);}else s.patch(dorm,Map.of("状态","退宿"),actor);}
  case "open" -> {unique("course",null,"课程代码",e.val("课程代码"),0);var c=new HashMap<>(d);c.remove("开课理由");c.put("教师",owner);s.insert("course",actor,c,List.of(),actor);}
  case "adjust" -> {var c=find("course","课程代码",e.val("课程"));var delta=Map.of("星期",e.val("星期"),"节次",e.val("节次"),"教室",e.val("教室"));c.data().putAll(delta);checkSlot(c.data(),c.id());s.patch(c,delta,actor);}
  case "scholarship","honor","assistant" -> {boolean job=e.kind().equals("assistant");String f=job?"岗位":e.kind().equals("honor")?"评优项目":"奖学金";Entry rule=find(job?"job":"awardRule",job?"岗位名称":"名称",e.val(f));check(s.records(e.kind()).stream().filter(r->r.valid()&&r.val(f).equals(e.val(f))).count()<num(rule.val(job?"人数":"名额")),"已达到名额上限");}
 }}
 void remind(Entry e){if(!e.pending())return;String step=e.current();String title=s.module(e.kind()).name()+" · 有一条新待办";if(step.equals("A")){for(Account u:s.users())if(u.admin())s.notify(u.login(),e.id(),title);}else s.notify(step.equals("T")?own("student",e.owner()).getFirst().val("导师"):step.substring(1),e.id(),title);}
 long save(Access a,String kind,Map<String,String> input,Entry old){var m=s.module(kind);String actor=a.actor.login();var d=new LinkedHashMap<>(input);
  permit(old==null?a.create(m):a.see(old)&&a.edit(old)&&old.kind().equals(kind));validate(a,m,d,old);
  String owner=old==null?actor:old.owner();if(d.containsKey("账号"))owner=d.get("账号");else if(a.manages(kind)&&input.containsKey("_owner"))owner=s.account(input.get("_owner")).login();
  if(old!=null)check(old.owner().equals(owner),"不能更改记录归属，请新建记录");
  validateBusiness(a,kind,owner,d,old==null?0:old.id());boolean direct=a.manages(kind)&&!kind.equals("evaluation");List<String> steps=direct?List.of():flow(a,m,owner,d);
  long id;
  if(old==null){id=s.insert(kind,owner,d,steps,actor);if(direct&&kind.equals("match"))s.patch(own("student",owner).getFirst(),Map.of("导师",d.get("导师")),actor);}
  else{id=old.id();boolean again=!direct&&!steps.isEmpty();s.update(old,d,again?"待审核":old.state(),again?0:old.stage(),false);if(again)s.db.update("UPDATE records SET steps=? WHERE id=?",s.write(steps),id);s.event(id,actor,again?"重新提交":"修改","");}
  Entry saved=s.get(id,false);remind(saved);if(!saved.pending()&&!owner.equals(actor))s.notify(owner,id,m.name()+"已更新");
  if(kind.equals("send")&&d.get("渠道").equals("站内信"))s.notify(d.get("接收账号"),id,d.get("标题")+"："+d.get("内容").substring(0,Math.min(140,d.get("内容").length())));
  return id;
 }
 void act(Access a,Entry e,String op,String note){permit(a.see(e));String actor=a.actor.login(),state=e.state(),name;int stage=e.stage();boolean remove=false;
  check(!e.removed()||op.equals("restore"),"记录已删除");
  switch(op){
   case "approve","reject" -> {permit(a.review(e));boolean pass=op.equals("approve");check(pass||!note.isBlank(),"请填写退回原因");name=pass?"审核通过":"退回修改";
    if(!pass&&e.kind().equals("match")&&e.val("模式").startsWith("按志愿")&&stage==0&&e.current().startsWith("@")){
     var choice=List.of(e.val("导师"),e.val("第二志愿"),e.val("第三志愿"));int next=choice.indexOf(e.current().substring(1))+1;
     if(next>0&&next<choice.size()&&!choice.get(next).isBlank()){var steps=new ArrayList<>(e.steps());steps.set(0,"@"+choice.get(next));s.db.update("UPDATE records SET steps=? WHERE id=?",s.write(steps),e.id());name="转下一志愿";}else state="已退回";
    }else if(!pass)state="已退回";else if(++stage==e.steps().size()){state="已通过";apply(e,actor);}
    s.notify(e.owner(),e.id(),s.module(e.kind()).name()+" · "+name);
   }
   case "withdraw" -> {permit(e.owner().equals(actor)&&e.pending()&&e.stage()==0);state="已撤回";name="撤回";}
   case "delete","restore" -> {permit(a.manages(e.kind())&&e.removed()==op.equals("restore"));remove=!e.removed();name=remove?"删除":"恢复";if(remove&&e.kind().equals("course"))check(s.records("selection").stream().noneMatch(x->active(x)&&x.val("课程").equals(e.val("课程代码"))),"已有选课，不能删除");if(!remove)validateBusiness(a,e.kind(),e.owner(),e.data(),e.id());}
   default -> throw new IllegalArgumentException();
  }
  s.update(e,e.data(),state,stage,remove);s.event(e.id(),actor,name,note);if(!remove&&op.matches("approve|reject"))remind(s.get(e.id(),false));
 }
}
