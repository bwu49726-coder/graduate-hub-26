package cn.yanzhou;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.*;
import static cn.yanzhou.Graduate.*;

record Account(String login,String name,String role,String department,boolean active){
 boolean admin(){return role.equals("A");}
 boolean is(String roles){return roles.contains(role);}
 String label(){ return Map.of("A","管理员","T","教师","S","学生","C","考生","P","专员").get(role); }
}
record Field(String name,String type,boolean required){
 static Field parse(String s){String[] p=s.replaceFirst("^\\*","").split(":",2);return new Field(p[0],p.length>1?p[1]:"textline",s.startsWith("*"));}
}
record Module(String group,String key,String name,String shared,String writers,String flow,List<Field> fields){}
record Entry(long id,String kind,String owner,Map<String,String> data,String state,List<String> steps,int stage,int version,boolean removed,String created,String updated){
 String val(String k){return data.getOrDefault(k,"");}
 boolean pending(){return state.equals("待审核");}
 boolean valid(){return !removed&&(state.equals("已通过")||state.equals("已生效"));}
 String current(){return pending()&&stage<steps.size()?steps.get(stage):"";}
}
@Component
class Store {
 final JdbcTemplate db; final ObjectMapper json; final BCryptPasswordEncoder encoder=new BCryptPasswordEncoder();
 final Map<String,Module> catalog=new LinkedHashMap<>();
 Store(JdbcTemplate db,ObjectMapper json)throws Exception{
  this.db=db;this.json=json;
  for(String line:new ClassPathResource("catalog.txt").getContentAsString(StandardCharsets.UTF_8).lines().toList()){
   if(line.isBlank()||line.startsWith("#"))continue;String[] a=line.split("\\|");
   if(a.length!=7||catalog.containsKey(a[1]))throw new IllegalStateException(line);
   catalog.put(a[1],new Module(a[0],a[1],a[2],a[3],a[4],a[5],Arrays.stream(a[6].split(" ")).map(Field::parse).toList()));
  }
 }
 Module module(String k){check(catalog.containsKey(k),"未知业务");return catalog.get(k);}
 String write(Object data){try{return json.writeValueAsString(data);}catch(Exception e){throw new IllegalArgumentException(e);}}
 <T>T read(String s, TypeReference<T> type){try{return json.readValue(s,type);}catch(Exception e){throw new IllegalArgumentException(e);}}
 final RowMapper<Entry> mapper=(r,i)->new Entry(r.getLong("id"),r.getString("kind"),r.getString("owner"),read(r.getString("content"),new TypeReference<>(){}),r.getString("state"),read(r.getString("steps"),new TypeReference<>(){}),r.getInt("stage"),r.getInt("version"),r.getBoolean("removed"),r.getString("created"),r.getString("updated"));
 List<Entry> records(String kind){return db.query("SELECT * FROM records WHERE kind=? AND removed=0 ORDER BY id DESC",mapper,kind);}
 List<Entry> all(){return db.query("SELECT * FROM records WHERE removed=0 ORDER BY updated DESC,id DESC",mapper);}
 Entry get(long id,boolean lock){var rows=db.query("SELECT * FROM records WHERE id=?"+(lock?" FOR UPDATE":""),mapper,id);check(!rows.isEmpty(),"记录不存在，请刷新");return rows.getFirst();}
 List<Account> users(){return db.query("SELECT login,display_name,role,department,active FROM accounts ORDER BY login",(r,i)->new Account(r.getString(1),r.getString(2),r.getString(3),r.getString(4),r.getBoolean(5)));}
 Account account(String login){return users().stream().filter(a->a.login().equals(login)&&a.active()).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.BAD_REQUEST,"账号不存在或已停用："+login));}
 Account me(HttpSession s){Object login=s.getAttribute("user");if(login==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"请先登录");return users().stream().filter(a->a.login().equals(login)&&a.active()).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"账号已停用，请联系管理员"));}
 void addUser(String login,String name,String role,String dept,String password){
 check(login.matches("[a-zA-Z0-9_.-]{2,60}")&&name!=null&&!name.isBlank()&&Set.of("A","P","S","C","T").contains(role),"请核对姓名、角色与账号（2–60 位字母、数字、点、下划线或短横线）");check(password!=null&&password.length()>=8&&password.getBytes(StandardCharsets.UTF_8).length<=72,"密码至少 8 位且不超过 72 字节");
 db.update("INSERT INTO accounts(login,display_name,role,department,passhash) VALUES (?,?,?,?,?)",login,name,role,dept,encoder.encode(password));}
 void event(long id,String actor,String action,String note){db.update("INSERT INTO events(rid,actor,action,note) VALUES (?,?,?,?)",id,actor,action,note);}
 void notify(String login,long id,String title){db.update("INSERT INTO messages(recipient,rid,title) VALUES(?,?,?)",login,id,title);}
 long insert(String kind,String owner,Map<String,String> data,List<String> flow,String actor){
  db.update("INSERT INTO records(kind,owner,content,state,steps) VALUES(?,?,?,?,?)",kind,owner,write(data),flow.isEmpty()?"已生效":"待审核",write(flow));
  long id=db.queryForObject("SELECT LAST_INSERT_ID()",Long.class);event(id,actor,flow.isEmpty()?"新增":"提交申请","");return id;
 }
 void update(Entry e,Map<String,String> data,String state,int stage,boolean removed){
  int n=db.update("UPDATE records SET content=?,state=?,stage=?,removed=?,version=version+1 WHERE id=? AND version=?",write(data),state,stage,removed,e.id(),e.version());check(n==1,"记录已变化，请刷新后重试");
 }
 void patch(Entry e,Map<String,String> changes,String actor){e.data().putAll(changes);update(e,e.data(),e.state(),e.stage(),false);event(e.id(),actor,"业务联动",String.join("、",changes.keySet()));}
 String number(String key,String prefix,int first,int width){
  check(width>0&&width<=16&&first>=0,"请核对流水位数和起始值");db.update("INSERT INTO counters(prefix,n) VALUES(?,?) ON DUPLICATE KEY UPDATE n=n+1",key,first);int n=db.queryForObject("SELECT n FROM counters WHERE prefix=?",Integer.class,key);return prefix+String.format("%0"+width+"d",n);
 }
}
