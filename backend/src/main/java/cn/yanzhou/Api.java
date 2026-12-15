package cn.yanzhou;

import java.util.*;
import java.util.stream.*;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.transaction.annotation.*;
import org.springframework.web.client.RestClient;
import jakarta.servlet.http.HttpSession;
import static cn.yanzhou.Graduate.*;

@RestController
@RequestMapping("/api")
class Api {
 final Store s;final Workflows w;final Academic academic;
 @Value("${DEMO:false}")boolean demo;
 @Value("${GATEWAY_URL:}")String url;
 @Value("${GATEWAY_TOKEN:}")String token;
 Api(Store s,Workflows w,Academic academic){this.s=s;this.w=w;this.academic=academic;}
 @GetMapping("/info")Map<?,?> info(){return Map.of("demo",demo);}
 @PostMapping("/login") Account login(HttpSession session,@RequestBody Map<String,String> data){
  String login=data.getOrDefault("login","");var list=s.db.queryForList("SELECT passhash FROM accounts WHERE login=? AND active=1",String.class,login);
  check(!list.isEmpty()&&s.encoder.matches(data.get("password"),list.getFirst()),"账号或密码错误，或账号已停用");var user=s.account(login);session.setAttribute("user",user.login());return user;
 }
 @PostMapping("/logout") void logout(HttpSession session){session.invalidate();}
 @PostMapping("/password") void password(HttpSession session,@RequestBody Map<String,String> d){var u=s.me(session);String pass=d.get("password");check(pass.length()>=8&&pass.getBytes(StandardCharsets.UTF_8).length<=72,"密码至少 8 位且不超过 72 字节");check(s.encoder.matches(d.get("old"),s.db.queryForObject("SELECT passhash FROM accounts WHERE login=?",String.class,u.login())),"原密码不正确");s.db.update("UPDATE accounts SET passhash=? WHERE login=?",s.encoder.encode(pass),u.login());session.invalidate();}
 @PostMapping("/users") @Transactional void users(HttpSession session,@RequestBody List<Map<String,String>> list){var u=s.me(session);permit(u.admin());for(var d:list){String login=d.get("login");if(d.containsKey("active")){permit(!login.equals(u.login()));s.db.update("UPDATE accounts SET active=? WHERE login=?",Boolean.parseBoolean(d.get("active")),login);}else s.addUser(login,d.get("name"),d.get("role"),d.getOrDefault("department",""),d.get("password"));}}
 @GetMapping("/workspace") @Transactional(readOnly=true) Map<?,?> workspace(HttpSession session){
  var u=s.me(session);var a=new Access(s,u);var rows=s.all().stream().filter(a::see).toList();var kinds=rows.stream().map(Entry::kind).collect(Collectors.toSet());
  List<Object> modules=new ArrayList<>();for(var m:s.catalog.values())if(a.available(m)||kinds.contains(m.key())){
   var fields=a.fields(m).stream().filter(f->!a.hidden(m.key(),f.name(),false)).map(f->Map.of("name",f.name(),"type",f.type(),"required",f.required(),"readonly",a.hidden(m.key(),f.name(),true))).toList();
   modules.add(Map.of("key",m.key(),"name",m.name(),"group",m.group(),"fields",fields,"create",a.create(m),"manage",a.manages(m.key()),"flow",m.flow()));
  }
  var data=rows.stream().map(e->{var item=new LinkedHashMap<String,Object>();item.put("id",e.id());item.put("kind",e.kind());item.put("owner",e.owner());item.put("data",a.visible(e));item.put("version",e.version());item.put("state",e.state());item.put("stage",e.stage());item.put("steps",e.steps());item.put("updated",e.updated());item.put("created",e.created());item.put("edit",a.edit(e));item.put("review",a.review(e));item.put("withdraw",e.pending()&&e.stage()==0&&e.owner().equals(u.login()));return item;}).toList();
  var people=a.users.values().stream().filter(x->u.admin()||x.active()&&(x.is("TA")||x.login().equals(u.login())||rows.stream().anyMatch(e->e.owner().equals(x.login())||e.steps().contains("@"+x.login())))).toList();
  var msg=s.db.queryForList("SELECT id,rid,title,seen,DATE_FORMAT(created,'%Y-%m-%d %H:%i') created FROM messages WHERE recipient=? ORDER BY id DESC LIMIT 150",u.login());
  return Map.of("me",u,"modules",modules,"rows",data,"users",people,"messages",msg,"evaluations",academic.evaluations(u),"gateway",!url.isBlank(),"demo",demo,"clearance",s.records("clearRule").stream().sorted(Comparator.comparingDouble(r->Workflows.num(r.val("顺序")))).map(e->e.val("部门")).toList());
 }
 @GetMapping("/history/{id}") List<?> history(HttpSession session,@PathVariable long id){var a=new Access(s,s.me(session));permit(a.see(s.get(id,false)));return s.db.queryForList("SELECT actor,action,note,DATE_FORMAT(happened,'%Y-%m-%d %H:%i') happened FROM events WHERE rid=? ORDER BY id",id);}
 @PostMapping("/read") void read(HttpSession session,@RequestBody Map<String,Long>d){var u=s.me(session);s.db.update("UPDATE messages SET seen=? WHERE recipient=? AND (id=? OR ?=0)",d.get("seen"),u.login(),d.get("id"),d.get("id"));}
 record Command(String op,String kind,Long id,int version,Map<String,String> data,String note){}
 // Serialise cross-record writes before checking version, capacity and uniqueness.
 void lock(){s.db.queryForObject("SELECT login FROM accounts WHERE login='admin' FOR UPDATE",String.class);}
 @PostMapping("/records") @Transactional(isolation=Isolation.READ_COMMITTED) List<Long> change(HttpSession session,@RequestBody List<Command> commands){
  lock();Access a=new Access(s,s.me(session));check(!commands.isEmpty()&&commands.size()<=1000,"每次可处理 1–1000 条记录");List<Long> result=new ArrayList<>();int i=0;
  for(Command c:commands){i++;try{Entry old=c.id()==null?null:s.get(c.id(),true);if(old!=null)check(old.version()==c.version()&&(c.op().equals("restore")||!old.removed()),"记录已变化，请刷新后重试");
   if(c.op().equals("save")){check(!c.kind().equals("snapshot"),"请使用快照生成");result.add(w.save(a,c.kind(),c.data(),old));}
   else{check(old!=null,"请选择记录");w.act(a,old,c.op(),Objects.toString(c.note(),""));result.add(old.id());}
  }catch(org.springframework.web.server.ResponseStatusException ex){if(commands.size()==1)throw ex;throw new org.springframework.web.server.ResponseStatusException(ex.getStatusCode(),"第 "+i+" 条："+ex.getReason()+"，本批未保存");}}
  return result;
 }
 record Batch(String op,Long rule,List<Long> ids){}
 @PostMapping("/batch") @Transactional(isolation=Isolation.READ_COMMITTED) int batch(HttpSession session,@RequestBody Batch b){lock();var u=s.me(session);permit(u.admin());return academic.batch(b.op(),b.rule()==null?null:s.get(b.rule(),true),b.ids(),u.login());}
 @PostMapping("/files") Map<?,?> upload(HttpSession session,@RequestParam MultipartFile file)throws IOException{var u=s.me(session);String id=UUID.randomUUID().toString();String name=Objects.toString(file.getOriginalFilename(),"附件").replaceAll("[\\p{Cntrl}/\\\\,:]","_");check(!file.isEmpty()&&name.length()<=180,"文件为空或名称过长");s.db.update("INSERT INTO attachments VALUES(?,?,?,?,NOW())",id,u.login(),name,file.getBytes());return Map.of("file",id+":"+name);}
 @GetMapping("/files/{id}/{rid}") ResponseEntity<byte[]> download(HttpSession session,@PathVariable String id,@PathVariable long rid){var a=new Access(s,s.me(session));Entry e=s.get(rid,false);permit(!e.removed()&&a.see(e)&&a.fields(s.module(e.kind())).stream().filter(f->f.type().equals("file")&&!a.hidden(e.kind(),f.name(),false)).anyMatch(f->Arrays.stream(e.val(f.name()).split(",")).anyMatch(v->v.startsWith(id+":"))));var file=s.db.queryForMap("SELECT filename,bytes FROM attachments WHERE id=?",id);return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM).header("Content-Disposition",ContentDisposition.attachment().filename((String)file.get("filename"),StandardCharsets.UTF_8).build().toString()).body((byte[])file.get("bytes"));}
 @GetMapping("/exchange/{kind}") Map<?,?> exchange(HttpSession session,@PathVariable String kind,@RequestParam(defaultValue="0") long after,@RequestParam(defaultValue="200") int limit){permit(s.me(session).admin()&&!kind.equals("evaluation"));s.module(kind);check(limit>0&&limit<=1000,"分页大小应为 1–1000");return Map.of("schema","1.0","module",kind,"records",s.db.query("SELECT * FROM records WHERE kind=? AND id>? ORDER BY id LIMIT ?",s.mapper,kind,after,limit));}
 @PostMapping("/deliver/{id}") void deliver(HttpSession session,@PathVariable long id){var u=s.me(session);permit(u.admin());Entry e=s.get(id,false);check(e.valid()&&!url.isBlank(),"未配置对接网关或记录尚未生效");try{RestClient.create().post().uri(url).headers(h->{if(!token.isBlank())h.setBearerAuth(token);h.set("Idempotency-Key",id+"-"+e.version());}).body(Map.of("module",e.kind(),"id",id,"data",e.data())).retrieve().toBodilessEntity();s.event(id,u.login(),"对接网关已接收","");}catch(Exception ex){check(false,"对接未成功，请核对网关服务后重试");}}
}
