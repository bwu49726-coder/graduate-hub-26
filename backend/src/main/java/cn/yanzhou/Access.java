package cn.yanzhou;

import java.util.*;
import java.util.stream.*;
import static cn.yanzhou.Graduate.*;

/** One permission snapshot per request. Configuration is never accepted from the browser. */
class Access {
 static final Set<String> protectedKinds=Set.of("fields","access","route","clearRule","send","snapshot","certRule","degreeRule","template");
 final Store store; final Account actor; final Map<String,Account> users; final List<Entry> configs; final Map<String,Entry> students=new HashMap<>();
 Access(Store store,Account actor){this.store=store;this.actor=actor;users=store.users().stream().collect(Collectors.toMap(Account::login,a->a));configs=store.db.query("SELECT * FROM records WHERE removed=0 AND kind IN ('access','fields','route','student','clearRule','degreeRule') ORDER BY id DESC",store.mapper);for(var e:configs)if(e.kind().equals("student"))students.put(e.owner(),e);}
 List<Entry> config(String k,String target){return configs.stream().filter(e->e.kind().equals(k)&&e.val("业务").equals(target)).toList();}
 String rule(String k,String field){if(actor.admin()||protectedKinds.contains(k))return "";return config("access",k).stream().filter(e->actor.label().equals(e.val("角色"))).map(e->e.val(field)).findFirst().orElse("");}
 static boolean contains(String list,String s){return Arrays.asList(list.split("[,，、\\s]+" )).contains(s);}
 boolean manages(String k){return actor.admin()||rule(k,"操作").equals("可维护")&&!rule(k,"数据范围").equals("不可见");}
 boolean create(Module m){return manages(m.key())||actor.is(m.writers())&&!rule(m.key(),"操作").equals("只读")&&!rule(m.key(),"数据范围").equals("不可见");}
 boolean assigned(Entry e){return e.steps().contains("@"+actor.login());}
 boolean advisor(Entry e){var s=students.get(e.owner());return actor.is("T")&&s!=null&&s.val("导师").equals(actor.login());}
 boolean review(Entry e){if(!e.pending()||e.removed()||e.owner().equals(actor.login())&&!actor.admin())return false;String step=e.current();return (step.equals("@"+actor.login())||step.equals("A")&&actor.admin()||step.equals("T")&&advisor(e))&&!rule(e.kind(),"操作").equals("只读");}
 boolean ownCourse(Entry e){String code=e.val("课程");return actor.is("T")&&!code.isBlank()&&store.records("course").stream().anyMatch(c->c.val("课程代码").equals(code)&&c.val("教师").equals(actor.login()));}
 boolean see(Entry e){if(e.kind().equals("evaluation"))return e.owner().equals(actor.login());if(actor.admin())return true;
 var m=store.module(e.kind());String scope=rule(e.kind(),"数据范围");boolean own=e.owner().equals(actor.login());
 if(scope.equals("不可见"))return false;if(own||assigned(e))return true;
 if(scope.equals("仅本人"))return false;if(scope.equals("全部"))return true;
 if(scope.equals("本部门"))return !actor.department().isBlank()&&actor.department().equals(e.data().getOrDefault("学院",users.getOrDefault(e.owner(),actor).department()));
 if(e.kind().equals("clearance"))return false;
 if(actor.is("T")&&e.steps().contains("T")&&advisor(e))return true;
 if(actor.is("T")&&Set.of("mark","selection","attendance").contains(e.kind()))return ownCourse(e)||advisor(e);
 if(e.kind().equals("student")&&actor.is("T"))return advisor(e)||actor.department().equals(e.val("学院"));
 return actor.is(m.shared())&&e.valid();}
 boolean edit(Entry e){return !e.kind().equals("snapshot")&&!e.kind().equals("evaluation")&&(manages(e.kind())||e.owner().equals(actor.login())&&create(store.module(e.kind()))&&(e.state().equals("已退回")||e.state().equals("已撤回")||e.kind().equals("tutor")));}
 boolean hidden(String k,String field,boolean input){if(actor.admin())return false;if(contains(rule(k,"隐藏字段"),field))return true;
 for(var f:config("fields",k))if(f.val("字段名").equals(field))for(String x:input?List.of("可见角色","可编辑角色"):List.of("可见角色"))if(!f.val(x).isEmpty()&&!contains(f.val(x),actor.label()))return true;return false;}
 List<Field> fields(Module m){var list=new ArrayList<>(m.fields());for(Entry f:config("fields",m.key())){
 String type=switch(f.val("类型")){case "多行文本"->"text";case "数字"->"num";case "日期"->"date";case "附件"->"file";case "签名"->"sign";case "选项"->f.val("选项值");default->"textline";};
 list.add(new Field(f.val("字段名"),type,f.val("必填").equals("是")));}return list;}
 Map<String,String> visible(Entry e){var d=new LinkedHashMap<>(e.data());d.keySet().removeIf(k->hidden(e.kind(),k,false));return d;}
 boolean available(Module m){return !rule(m.key(),"数据范围").equals("不可见")&&(actor.admin()||create(m)||actor.is(m.shared())||Set.of("全部","本部门","仅本人").contains(rule(m.key(),"数据范围"))||m.flow().contains(actor.role())||m.group().equals("招生管理")&&actor.is("C")||actor.is("S")&&m.fields().stream().anyMatch(f->f.type().equals("user"))&&!m.group().equals("招生管理")&&!m.key().equals("send"));}
}
