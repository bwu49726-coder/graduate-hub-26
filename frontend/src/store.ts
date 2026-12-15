import {ref,computed,shallowRef,nextTick} from 'vue'
import {Building2,Files,LibraryBig,GraduationCap,Users,BookmarkCheck,BookOpenCheck,School,ContactRound,Settings2,LayoutDashboard,Inbox,ChartNoAxesCombined,CalendarDays,UserRoundCog,Bell,BookOpen,ClipboardList,FilePenLine,Award,FolderOpen,MessageSquareText} from 'lucide-vue-next'
export type Data=Record<string,string>
export type Field={name:string,type:string,required:boolean,readonly?:boolean}
export type Mod={key:string,group:string,name:string,fields:Field[],create:boolean,manage:boolean,flow:string}
export type Row={id:number,kind:string,owner:string,data:Data,version:number,state:string,stage:number,steps:string[],created:string,updated:string,edit:boolean,review:boolean,withdraw:boolean}
export type User={login:string,name:string,role:string,department:string,active:boolean}
export type Message={id:number,rid:number,title:string,seen:boolean,created:string}
type Workspace={me:User,modules:Mod[],rows:Row[],users:User[],messages:Message[],evaluations:Data[],demo:boolean,gateway:boolean,clearance:string[]}
export const icons:Record<string,typeof Users>={home:LayoutDashboard,todo:Inbox,mine:ClipboardList,stats:ChartNoAxesCombined,timetable:CalendarDays,users:UserRoundCog,messages:Bell,招生管理:School,基础信息:Building2,学籍管理:ContactRound,培养管理:BookOpen,论文管理:Files,毕业与学位:GraduationCap,学位点建设:LibraryBig,师资管理:BookOpenCheck,研工管理:Award,系统管理:Settings2,student:Users,post:MessageSquareText,scheme:BookmarkCheck,proposal:FilePenLine,archive:FolderOpen}
export const roles:Data={A:'管理员',S:'学生',T:'教师',P:'专员',C:'考生'}
export const titles:Data={home:'工作台',todo:'待办事项',mine:'我的申请',timetable:'我的课表',stats:'数据统计',users:'账号管理',messages:'消息中心'}
export const ws=ref<Workspace>(),loading=ref(true),busy=ref(false),failure=ref(''),demo=ref(false),offline=ref(!navigator.onLine)
export const me=computed(()=>ws.value!.me),admin=computed(()=>me.value?.role==='A'),modules=computed(()=>ws.value?.modules||[]),rows=computed(()=>ws.value?.rows||[]),todo=computed(()=>rows.value.filter(r=>r.review)),mine=computed(()=>rows.value.filter(r=>r.owner===me.value.login&&r.steps.length)),unread=computed(()=>ws.value?.messages.filter(m=>!m.seen).length||0)
export const page=ref(location.hash.slice(1)||'home'),menu=ref(false),popup=ref(''),focusRow=ref<Row>(),formKey=ref(''),initial=ref<Data>({}),selected=ref<Row[]>([]),search=ref(''),modalError=ref(''),filterText=ref(''),toast=ref(''),undo=shallowRef<()=>void>()
export const nav=computed(()=>['home',...('ATP'.includes(me.value.role)?['todo']:[]),...('STC'.includes(me.value.role)?['mine']:[]),...('STA'.includes(me.value.role)?['timetable']:[]),...('AT'.includes(me.value.role)?['stats']:[]),...(admin.value?['users']:[]),'messages'])
export const groups=computed(()=>[...new Set(modules.value.map(m=>m.group))])
export const mod=(k:string)=>modules.value.find(m=>m.key===k),get=(k:string)=>rows.value.filter(r=>r.kind===k),label=(k:string)=>titles[k]||mod(k)?.name||k,user=(login:string)=>ws.value?.users.find(u=>u.login===login)?.name||login,icon=(k:string)=>icons[k]||icons[mod(k)?.group||'']||Files
export const valid=(r:Row)=>['已生效','已通过'].includes(r.state)
export const current=computed(()=>mod(page.value)),term=computed(()=>get('semester').find(r=>r.data.状态==='当前学期')?.data.学期名称||'')
export function stageName(r:Row,i=r.stage){let x=r.steps[i];return !x?r.state:x==='A'?'管理端审核':x==='T'?'导师审核':(r.kind==='clearance'&&ws.value?.clearance[i]||user(x.slice(1)))+'审核'}
export function display(f:Field,v:string){if(!v)return '—';if(f.type==='kind')return label(v);if(['teacher','user','staff'].includes(f.type))return user(v);if(f.type==='course')return get('course').find(r=>r.data.课程代码===v)?.data.课程名称||v;if(f.type==='sign')return '已签名';if(f.type==='file')return v.split(',').map(x=>x.split(':')[1]).join('、');if(f.type==='snapshot')return `${JSON.parse(v).length} 人`;return v}
let timer=0
export function say(text:string,fn?:()=>void){toast.value=text;undo.value=fn;clearTimeout(timer);timer=window.setTimeout(()=>{toast.value='';undo.value=undefined},fn?9500:3600)}
export function show(name:string,r?:Row){modalError.value='';focusRow.value=r;popup.value=name}
export function edit(k:string,r?:Row,d:Data={}){formKey.value=k;initial.value=d;show('form',r)}
const scroll:Record<string,number>={}
export function go(k:string,q=''){scroll[page.value]=window.scrollY;popup.value='';menu.value=false;filterText.value=q;selected.value=[];page.value=k;if(location.hash!=='#'+k)location.hash=k;document.title=label(k)+' · 研舟';nextTick(()=>window.scrollTo(0,q?0:scroll[k]||0))}
window.addEventListener('hashchange',()=>{const k=location.hash.slice(1)||'home';if(page.value!==k)go(k)})
window.addEventListener('offline',()=>offline.value=true);window.addEventListener('online',()=>{offline.value=false;refresh()})
export async function api(path:string,body?:unknown){const form=body instanceof FormData;const res=await fetch('/api/'+path,{method:body?'POST':'GET',headers:{'X-Yanzhou':'1',...(!form&&body?{'Content-Type':'application/json'}:{})},body:form?body:JSON.stringify(body),signal:AbortSignal.timeout(45000)}).catch(()=>{throw Error('连接失败，请检查网络后重试')});if(res.status===401){ws.value=undefined;popup.value='';throw Error('请登录后继续')};let data=await res.text();let obj;try{obj=data?JSON.parse(data):null}catch{throw Error('服务暂不可用，请稍后重试')};if(!res.ok)throw Error(obj?.message||'请求未成功，请检查数据后重试');return obj}
export async function refresh(){failure.value='';try{ws.value=await api('workspace');demo.value=!!ws.value?.demo}catch(e){if(ws.value||(e as Error).message!=='请登录后继续')failure.value=(e as Error).message}finally{loading.value=false}}
export async function run(task:()=>Promise<unknown>,done='',reload=true){if(busy.value)return;busy.value=true;modalError.value='';try{await task();if(reload){popup.value='';selected.value=[];await refresh()}if(done)say(done)}catch(e){if(popup.value)modalError.value=(e as Error).message;else say((e as Error).message)}finally{busy.value=false}}
export const command=(r:Row,op:string,note='')=>({id:r.id,kind:r.kind,version:r.version,op,note})
export function remove(list:Row[]){const cmds=list.map(r=>command(r,'delete'));return run(async()=>{await api('records',cmds);say(`已删除 ${list.length} 条记录`,()=>run(()=>api('records',cmds.map(c=>({...c,op:'restore',version:c.version+1}))),'已恢复'))})}
export function batch(op:string,rule?:number,ids:number[]=[]){return run(async()=>{const n=await api('batch',{op,rule,ids});say(`处理完成，共 ${n} 条${op==='schedule'?'，请检查漏排课程':''}`)})}
export const dateNow=()=>new Intl.DateTimeFormat('sv-SE',{timeZone:'Asia/Shanghai'}).format(new Date())
export function matches(r:Row,q:string){return !q||[r.owner,user(r.owner),label(r.kind),...Object.values(r.data).filter(v=>v.length<10000)].join(' ').toLowerCase().includes(q.trim().toLowerCase())}
