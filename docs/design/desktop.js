// BonsaiCare — desktop design source. All artwork is drawn locally.
// The same scene descriptions drive native Figma layers and the offline prototype.
const white='#FFFFFF', lime='#DCEFC4', mint='#64B37C', green='#457A4C',
  dark='#203B2B', ink='#1E2C24', text='#3E5045', muted='#606E65',
  border='#DAE2DB', edge='#B9C6BC', shade='#F5F8F5', wash='#EFF7EA',
  danger='#A13D32', faint='#FFF4EF', inactive='#E8EDEA', gray='#77847B';
const icons={
 search:'M17 17l5 5M19 10.5a8.5 8.5 0 1 1-17 0 8.5 8.5 0 0 1 17 0Z',
 down:'M6 9l6 6 6-6',back:'M20 12H4m7-7-7 7 7 7',next:'M9 5l7 7-7 7',prev:'M15 5l-7 7 7 7',
 go:'M4 12h16m-7-7 7 7-7 7',plus:'M12 5v14M5 12h14',minus:'M5 12h14',
 close:'M5 5l14 14m0-14L5 19',ok:'M4 12l5 5L20 6',
 cart:'M2 3h2l3.2 12.2a1 1 0 0 0 1 .8H19M6 7h16l-3 9M10 20a1.2 1.2 0 1 1-2.4 0 1.2 1.2 0 0 1 2.4 0Zm9 0a1.2 1.2 0 1 1-2.4 0 1.2 1.2 0 0 1 2.4 0Z',
 exit:'M10 3H4v18h6m-1-9h13l-5-5m0 10 5-5',
 eye:'M1 12Q12-4 23 12 12 28 1 12ZM15.5 12a3.5 3.5 0 1 1-7 0 3.5 3.5 0 0 1 7 0Z',
 lock:'M5 10h14v11H5zM8 10V7a4 4 0 0 1 8 0v3m-4 4v3',
 user:'M4 21q0-7 8-7t8 7M16 7a4 4 0 1 1-8 0 4 4 0 1 1 8 0Z',
 info:'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0ZM12 11v6m0-10v.5',
 warn:'M11 4Q12 2 13 4l9 16H2Z M12 9v5m0 3v.1',
 check:'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0ZM7 12l3 3 7-7',
 edit:'m15 5 4 4M4 16 17 3q1-1 2 0l2 2q1 1 0 2L8 20l-5 1Z',
 trash:'M3 6h18M9 6V3h6v3M6 6l1 15h10l1-15M10 10v7m4-7v7',
 cal:'M4 5h16v16H4zM4 10h16M8 3v4m8-4v4',
 box:'M3 7l9-5 9 5v10l-9 5-9-5ZM3 7l9 5 9-5M12 12v10M8 4.5l9 5',
 doc:'M5 2h14v20l-3.5-2-3.5 2-3.5-2L5 22ZM9 7h6m-6 4h6m-6 4h4',
 tag:'M3 3h9l10 10-9 9L3 12ZM9 8a1 1 0 1 1-2 0 1 1 0 1 1 2 0Z',
 cash:'M2 5h20v14H2zM15 12a3 3 0 1 1-6 0 3 3 0 0 1 6 0ZM5 12h.5m13 0h.5',
 card:'M2 5h20v14H2zM2 10h20M6 15h4',
 qr:'M3 3h7v7H3zM14 3h7v7h-7zM3 14h7v7H3zM14 14h3v3h4m-7 4h3m4 0v-.5m0-7v.5',
 clock:'M22 12a10 10 0 1 1-20 0 10 10 0 1 1 20 0ZM12 6v6l4 2',
 truck:'M2 17V5h12v12H8m6-9h4l4 5v4h-2m-4 0h-2m-6 0a2 2 0 1 1-4 0 2 2 0 0 1 4 0Zm12 0a2 2 0 1 1-4 0 2 2 0 0 1 4 0Z',
 soil:'M2 15c3 0 3-4 6-4s3 3 6 3 4-1 8 2l-3 5H5ZM10 11V8c1-4 4-5 9-5q0 7-8 6M9 9Q3 9 3 4q6 0 7 4M7 17h1m4 1h1m3-2h1',
 feed:'M6 3h12l-1.5 4C20 9 21 16 20 21H4C3 16 4 9 7.5 7ZM7 7h10M9 17c5 0 7-3 7-6-4 0-7 1-7 6Zm0 0 3-3',
 cut:'M10 17a3.5 3.5 0 1 1-7 0 3.5 3.5 0 1 1 7 0ZM21 17a3.5 3.5 0 1 1-7 0 3.5 3.5 0 1 1 7 0ZM9 15 20 3m-5 12L4 3',
 water:'M9 10h11v11H9zM9 15 3 9l-1 1 7 10M8 10V7c0-6 10-6 10 0v3M20 12q5 0 1 6M2 9l2-2',
 leaf:'M4 20 15 9M6 18C1 5 14 6 21 3c-2 7 1 19-15 15Z'
};
function svg(body,w=24,h=w){return '<svg xmlns="http://www.w3.org/2000/svg" width="'+w+'" height="'+h+'" viewBox="0 0 '+w+' '+h+'">'+body+'</svg>'}
function path(d,fill){return '<path d="'+d+'" fill="'+fill+'"/>'}
function stroke(d,c,w){return '<path d="'+d+'" fill="none" stroke="'+c+'" stroke-width="'+w+'" stroke-linecap="round" stroke-linejoin="round"/>'}
const logo=svg(path('M3 26h34l-4 8H7zM10 34h4v3h-4zm16 0h4v3h-4zM11 25c10-4 14-6 4-11l4-3c-1 6 15 5 11 7-8 0-8 5-3 7Z',dark)+path('M1 17c1-4 4-5 7-5 2-5 9-4 11 0 3 0 6 3 5 5s-24 3-23 0Zm9-9c-1-3 4-4 6-4 5-6 13-3 14 0q7 1 5 5Z',green)+path('M22 14q1-4 7-4 6-2 8 3 5 6-1 6h-8Z',mint),40);
// Original cut-paper illustration. The asymmetrical branches use a single continuous trunk.
function pine(){
 let a=path('M30 353C8 286 69 270 80 177 91 69 197 9 307 22c153 16 201 169 177 239-12 53 54 58 50 92Z',lime)
 +'<circle cx="379" cy="121" r="61" fill="#FFFFFF"/>'
 +path('M26 323q45-2 107-74t96-7q44 46 92 10c47-27 63-75 97-69 26 5 38 47 72 48l51 92Z','#BBDDAE')
 +path('M13 344q90-83 151-43 42 25 119-8c71-27 118-9 156 11 41 23 43-30 90-12l19 63H13Z','#9FCE99')
 +path('M6 345q90-38 174-4 126-34 182-9c98 11 147-44 185 7l-15 19H42Z','#85BD8B')
 +'<ellipse cx="275" cy="393" rx="217" ry="12" fill="#DCEFC4"/>'
 +stroke('M80 372h60m264 1h76m-313 40h164m14 0h22m-279-15h-38M385 60q8-4 13 3 5-11 15-10m-50 21q5-2 10 2 3-6 10-6',green,1.8);
 const bark='#213F31';
 a+=path('M156 348c40-16 63-29 56-62C199 237 284 220 281 184c-3-35-48-34-43-73 1-13 20-37 34-45l-7 21q-16 35 13 48c28 12 52 26 37 67-15 39-77 52-58 88q15 36 83 58Z',bark)
 +path('M220 285c-19-57-61-40-101-70l-21-19 5-7q40 40 104 37l-39-49 10-2c12 34 52 44 62 75Zm65-80c62 2 85-44 122-45l41-2-5 10c-48-4-65 23-91 40l39-5 2 6q-57 2-106 28ZM267 157c-36-34-90-9-111-41l5-4c23 28 55 1 85 13Zm-9-33c44-7 53-10 76-31l12 2q-29 32-73 36Z',bark)
 +path('M276 224q-50 41-30 77l30 26c-21-7-44-13-47-35-3-33 22-48 47-68ZM258 122c-13-20-2-32 1-35q-9 26 21 49Z','#5E8154')
 +stroke('M209 330q22-19 14-42-4-27 21-43m6 62q-19-26 18-60m12-28q42-43-7-76m19 66q35-38-1-60m-28 115q24-26 53-43m-95 21q-37-12-60-14','#A6C48D',2.4);
 function pad(x,y,s,f,b){
  a+='<g transform="translate('+x+' '+y+') scale('+s+')">'+path('M-89 9q-12-7 12-18l-6-3 20-5-3-4 21-9q3-10 17-9l-4-6 20-1q10-9 29 0l11 7 10-2-2 5q22 0 27 13l14 4-4 4q18 4 19 17l-7 1 4 4-25 6-20-1-15 4-20-2-20 5-21-5-17 4-27-5Z',b)
  +path('M-82-6q5-9 17-10l-3-5 21-6 10-9 20-4-5-3q15-12 36-4l8 5 9-1 2 5 14-1-2 4q15 2 21 13l11 3-3 4 9 5-23-1-22 6 4-5q-19 2-28-1L5-6l-21-2-7 6-21-2-3 5-23-2Z',f)
  +stroke('M-60-14l9 1m12-9 11 2m-1-9 9 2m14-9 10 2m3 9 10 1m10 4 8 1m10-5 9 4M-19-15l7 1',lime,1.7)+'</g>'
 }
 pad(338,107,.66,mint,green);pad(278,74,.94,green,'#315D3F');pad(178,119,.77,'#71B476',green);
 pad(409,158,1.05,green,'#2C543A');pad(380,203,.69,mint,green);
 pad(113,193,.99,green,'#285E3E');pad(194,178,.66,'#75B777',green);
 pad(166,230,.78,'#438057','#2A5137');pad(438,245,.62,green,'#2A5137');
 a+=path('M362 210Q395 211 430 229L447 223Q398 201 372 198Z',green);
 a+=path('M132 341q13-16 43-17 16-13 54 2 31-9 53 0 45-16 76 4 22-8 39 11Z',green)
 +path('M145 337q8-12 35-13 13-12 47 1 17-5 35 1-24 0-37 6l-41 2Zm144-6q19-12 45-5l15 8Z',mint)
 +path('M145 347h238l-29 40H174ZM178 386h25l-3 9h-24Zm146 0h26l2 9h-25Z',dark)
 +path('M149 349h212l-29 31H175Z','#395C42')
 +path('M131 338h268l-5 14H136Z',dark)+stroke('M146 343h237m-190 35h114','#8BBA81',2);
 return svg(a,560,440)
}
const tree=pine();
const pages=[],sections=[];
let p,list,section;
function chapter(name){section={name,pages:[]};sections.push(section)}
function screen(id,name,route,h=900){
 p={id,name,route,w:1280,h,items:[],section:section.name};pages.push(p);section.pages.push(p);list=p.items;
}
function add(k,x,y,w,h,n,opts){const item=Object.assign({k,x,y,w,h,n},opts);list.push(item);return item}
function group(n,x,y,w,h,fn,to,key){
 let old=list,a=add('group',x,y,w,h,n,{items:[],to,key});list=a.items;fn();list=old;return a
}
function rect(x,y,w,h,c=white,r=0,outline='',n='Nền',opacity=1){return add('rect',x,y,w,h,n,{c,r,outline,opacity})}
function line(x,y,w,c=border){rect(x,y,w,1,c,0,'','Phân cách')}
function label(x,y,w,str,size=15,weight=400,c=ink,align='left',to='',lh=0){
 lh=lh||Math.ceil(size*1.4);return add('text',x,y,w,lh*(str.split('\n').length),str.split('\n')[0],{str,size,weight,c,align,to,lh})
}
function vector(x,y,w,h,art,n){return add('svg',x,y,w,h,n,{art})}
function icon(x,y,n,c=green,s=20){return vector(x,y,s,s,svg(stroke(icons[n],c,s>28?1.5:1.8)),'Biểu tượng / '+n)}
function link(x,y,w,s,to,align='left',size=14){return label(x,y,w,s,size,600,green,align,to)}
function btn(x,y,w,s,to,variant='primary',ic='',h=40){
 let solid=variant==='primary',ghost=variant==='ghost',disabled=variant==='off',clr=solid?white:disabled?muted:variant==='plain'?text:green;
 let a=group('Nút / '+s,x,y,w,h,()=>{
  rect(x,y,w,h,solid?green:disabled?inactive:white,6,solid||disabled||ghost?'':variant==='plain'?edge:green,'Nền nút');
  if(ic)icon(x+13,y+(h-18)/2,ic,clr,18);
  label(x+(ic?30:4),y+(h-20)/2,w-(ic?38:8),s,14,600,clr,'center','',20)
 },to);a.button=variant+(ic?' / '+ic:'');return a
}
function ctl(x,y,w,value,opt={}){
 const h=opt.h||40, lead=opt.lead,end=opt.lock?'lock':opt.end;
 let box=group('Ô nhập / '+(value||'Trống'),x,y,w,h,()=>{
  rect(x,y,w,h,opt.lock?shade:white,6,opt.error?danger:opt.focus?green:edge,'Viền ô nhập');
  if(lead)icon(x+12,y+(h-18)/2,lead,muted,18);
  if(end)icon(x+w-31,y+(h-18)/2,end,muted,18);
  if(value)label(x+(lead?39:13),y+10,w-(lead?50:26)-(end?23:0),value,14,400,opt.lock||opt.hint?muted:ink,'left','',20);
 },opt.to);if(!opt.error&&!opt.focus&&!opt.lock&&h===40&&!lead&&(!end||end==='down')&&value)box.input=end?'Select':opt.hint?'Placeholder':'Input'
}
function field(x,y,w,name,value,opt={}){
 group('Trường / '+name,x,y,w,68+(opt.error||opt.help?25:0)+(opt.h||40)-40,()=>{
  label(x,y,w,name,14,500);ctl(x,y+27,w,value,opt);
  if(opt.help||opt.error)label(x,y+74+(opt.h||40)-40,w,opt.error||opt.help,13,400,opt.error?danger:muted)
 })
}
function check(x,y,w,s,on=false,radio=false,to=''){
 group((radio?'Chọn một / ':'Chọn / ')+s,x,y,w,22,()=>{
  rect(x,y+2,17,17,on?green:white,radio?9:4,on?'':edge);
  if(on){if(radio)rect(x+5,y+7,7,7,white,4);else icon(x+2,y+4,'ok',white,13)}
  label(x+26,y,w-26,s,14,400,ink)
 },to)
}
function toggle(x,y,on=true,to=''){
 group(on?'Đang bật':'Đang tắt',x,y,38,22,()=>{
  rect(x,y,38,22,on?green:edge,12);rect(x+(on?19:3),y+3,16,16,white,9)
 },to)
}
function badge(x,y,w,s,style='ok'){
 rect(x,y,w,26,style==='ok'?lime:style==='warn'?faint:inactive,5);
 label(x+4,y+4,w-8,s,13,500,style==='warn'?danger:style==='ok'?dark:text,'center','',18)
}
function alertBox(x,y,w,s,err=false,to=''){
 group('Thông báo / '+s,x,y,w,46,()=>{
  rect(x,y,w,46,err?faint:wash,6);
  icon(x+14,y+13,err?'warn':'check',err?danger:green);
  label(x+44,y+13,w-55,s,14,500,err?danger:dark)
 },to)
}
function quantity(x,y,num=1,to='',w=104){
 group('Số lượng',x,y,w,36,()=>{
  rect(x,y,w,36,white,6,edge);rect(x+32,y,1,36,border);rect(x+w-33,y,1,36,border);
  icon(x+8,y+10,'minus',num===1?gray:green,16);icon(x+w-24,y+10,'plus',green,16);
  label(x+32,y+8,w-64,String(num),14,500,ink,'center')
 },to)
}
function brand(x,y,to){
 group('BonsaiCare',x,y,188,40,()=>{
  vector(x,y,40,40,logo,'Dấu hiệu BonsaiCare');label(x+48,y+3,142,'BonsaiCare',23,700,dark)
 },to,'Logo')
}

const roles={C:['customer1','Khách hàng','catalog','cod','mine'],S:['staff1','Nhân viên','counter','cash','staffOrders'],M:['manager','Quản lý','products','','orders'],B:['manager1','Quản lý kiêm bán hàng','hub','cash','orders']};
function header(role,active,count=4){
 group('Thanh điều hướng',0,0,1280,80,()=>{
  line(0,79,1280);brand(70,20,role?roles[role][2]:'home');
  if(!role){
   if(p.id==='home'){
    link(928,30,120,'Đăng nhập','login','center',15);btn(1064,19,146,'Đăng ký','register')
   }else{
    icon(1084,31,'back',green,18);link(1109,30,101,'Trang chủ','home')
   }return
  }
  const r=roles[role],admin=role==='M'||role==='B';
  let links=admin?[['Sản phẩm',89,'products'],['Kho hàng',89,'stock'],['Khuyến mãi',106,'promos'],['Đơn hàng',92,'orders']]:[[role==='C'?'Danh mục sản phẩm':'Bán tại quầy',role==='C'?170:124,r[2]],['Đơn hàng của tôi',148,r[4]]];
  if(role==='B')links.push(['Bán tại quầy',106,'counter']);
  let at=role==='B'?273:300;
  for(const v of links){
   const selected=active===v[2];label(at,29,v[1],v[0],15,selected?600:500,selected?green:text,'center',v[2]);
   if(selected)rect(at,76,v[1],4,mint,2);
   at+=v[1]+(role==='B'?10:24)
  }
  if(role!=='M'){
   const x=role==='B'?861:848;
   group('Lối tắt giỏ hàng',x,20,130,40,()=>{
    icon(x,29,'cart',green,22);label(x+31,30,69,'Giỏ hàng',14,600,green);
    rect(x+105,28,24,24,lime,12);label(x+105,31,24,String(count),13,600,dark,'center')
   },count?r[3]:role==='S'?'staffEmpty':'emptyCart');
   if(active==='cart')rect(x,76,130,4,mint,2);
   rect(998,24,1,32,border)
  }
  if(role!=='B'){rect(1020,22,36,36,wash,18);icon(1028,30,'user')}
  label(role==='B'?1010:1068,19,112,r[0],14,600,ink);label(role==='B'?1010:1068,41,role==='B'?159:109,r[1],13,400,muted);
  group('Đăng xuất',1177,20,34,40,()=>icon(1184,30,'exit',text),'logout')
 })
}
function title(t,note='',back='',to=''){
 if(back){icon(70,111,'back',green,18);link(96,110,390,back,to)}
 const y=back?149:115;
 label(70,y,760,t,30,600,dark,'left','',40);
 if(note)label(70,y+50,890,note,15,400,muted)
}
function footer(){
 let y=p.h-65;line(70,y,1140);label(70,y+20,400,'BonsaiCare',14,600,green);label(620,y+20,590,'Cửa hàng sản phẩm chăm sóc cây cảnh',13,400,muted,'right')
}
function illustration(x,y,w){
 const h=Math.round(w*440/560);
 group('Minh họa / Tùng dáng xiêu',x,y,w,h,()=>vector(x,y,w,h,tree,'Tùng và núi xa'),'','Tùng')
}
function empty(y,ic,heading,desc,action,to){
 rect(604,y,72,72,wash,36);icon(622,y+18,ic,green,36);
 label(170,y+92,940,heading,24,600,dark,'center');
 label(170,y+139,940,desc,15,400,muted,'center');
 btn(531,y+197,218,action,to)
}
chapter('01   Truy cập');
screen('home','Trang chủ','/');
header();
illustration(630,137,580);
label(70,188,580,'Dụng cụ và vật tư',52,700,dark);
label(70,253,580,'chăm sóc cây cảnh',52,700,green);
label(70,351,545,'Tìm đất trồng, phân bón và dụng cụ phù hợp với\ntừng loại cây trong vườn của bạn.',19,400,text,'left','',31);
btn(70,460,165,'Đăng nhập','login','primary','',48);
btn(251,460,175,'Tạo tài khoản','register','outline','',48);
line(70,655,1140);
const cats=['Phân bón','Đất trồng','Bình tưới','Dụng cụ cắt tỉa'],symbols=['feed','soil','water','cut'];
cats.forEach((c,i)=>{
 let x=70+291*i;
 if(i)rect(x-18,718,1,54,border);
 icon(x+23,723,symbols[i],green,45);label(x+84,731,196,c,18,500,dark)
});
footer();
function auth(id,name,route,msg,fail=false){
 screen(id,name,route);header();
 let reg=id==='register'||id==='registerError',bad=id==='registerError',x=714,w=434;
 illustration(70,217,530);
 label(70,673,530,'Cửa hàng sản phẩm chăm sóc cây cảnh',16,500,green,'center');
 rect(638,176,1,546,border);
 if(reg){
  label(x,135,w,'Tạo tài khoản',32,600,dark);label(x,191,w,'Đăng ký dành cho khách hàng của BonsaiCare.',15,400,muted);
  field(x,244,w,'Họ và tên',bad?'Nguyễn Minh An':'Nhập họ và tên',{hint:!bad});
  field(x,331,w,'Tên đăng nhập',bad?'minhan':'Nhập tên đăng nhập',bad?{error:'Tên đăng nhập đã được sử dụng. Hãy chọn tên khác.'}:{help:'4–30 ký tự gồm chữ thường, số, dấu gạch dưới hoặc gạch nối.',hint:true});
  field(x,445,w,'Email',bad?'an@example.com':'Nhập địa chỉ email',{hint:!bad});
  field(x,532,w,'Mật khẩu','8–64 ký tự',{hint:true,end:'eye'});
  field(x,619,w,'Xác nhận mật khẩu','Nhập lại mật khẩu',{hint:true,end:'eye'});
  btn(x,714,w,'Đăng ký','registered','primary','',46);
  label(x+92,784,151,'Đã có tài khoản?',15,400,text);link(x+235,784,150,'Đăng nhập','login','left',15);
 }else{
  let y=msg?205:247;
  label(x,y,w,'Đăng nhập',32,600,dark);label(x,y+55,w,'Sử dụng tài khoản BonsaiCare của bạn.',15,400,muted);
  if(msg){alertBox(x,y+100,w,msg,fail);y+=66}
  field(x,y+104,w,'Tên đăng nhập',id==='loginError'?'minhan':'Nhập tên đăng nhập',{hint:id!=='loginError'});
  field(x,y+199,w,'Mật khẩu','Nhập mật khẩu',{hint:true,end:'eye'});
  btn(x,y+301,w,'Đăng nhập','catalog','primary','',46);
  label(x+85,y+376,154,'Chưa có tài khoản?',15,400,text);link(x+241,y+376,152,'Đăng ký ngay','register','left',15)
 }
}
auth('login','Đăng nhập','/login');auth('register','Đăng ký khách hàng','/register');
auth('registered','Đăng ký thành công','/login?registered','Tạo tài khoản thành công. Bạn có thể đăng nhập.');
auth('registerError','Trùng tên đăng nhập','/register');
auth('loginError','Sai thông tin đăng nhập','/login?error','Tên đăng nhập hoặc mật khẩu chưa đúng.',true);
auth('disabled','Tài khoản bị vô hiệu hóa','/login?disabled','Tài khoản của bạn đã bị vô hiệu hóa.',true);
auth('expired','Phiên hết hạn','/login?expired','Phiên đã hết hạn. Vui lòng đăng nhập lại.',true);
auth('logout','Đã đăng xuất','/login?logout','Bạn đã đăng xuất.');
const plants=['Bonsai','Cây nội thất','Hoa lan','Sen đá & Xương rồng','Cây ăn trái cảnh','Cây sân vườn / Công trình','Dùng chung'];
const care=['Bón dinh dưỡng','Kích rễ / Kích hoa','Thay đất & Cải tạo giá thể','Tưới nước & Phun sương','Cắt tỉa & Tạo dáng','Phòng trừ sâu bệnh cơ bản'];
const items=[
 ['DT-01','Đất Akadama hạt trung',1,'Bao 5 lít','bao','90.000','Bonsai, sen đá & xương rồng',2,28,''],
 ['DC-01','Kéo tỉa dăm thép carbon',3,'Kéo 20 cm','cái','160.000','Bonsai',4,12,''],
 ['PB-BS01','Phân hữu cơ vi sinh Nhật Bản',0,'Túi 1 kg','túi','80.000','Bonsai',0,36,'30/09/2027'],
 ['BT-01','Bình tưới vòi dài',2,'Bình 1 lít','cái','60.000','Dùng chung',3,0,''],
 ['DC-02','Kéo tỉa cành đa năng',3,'Kéo 18 cm','cái','125.000','Dùng chung',4,9,''],
 ['PB-02','Phân bón kích rễ',0,'Hộp 250 g','hộp','55.000','Hoa lan',1,5,'30/11/2026'],
 ['DC-OLD','Kéo tỉa lá đời cũ',3,'Kéo 15 cm','cái','75.000','Bonsai',4,6,'']
];
function tableHead(x,y,w,cols){
 rect(x,y,w,44,shade,4);line(x,y+43,w);
 for(let c of cols)label(x+c[0],y+12,c[1],c[2],14,500,text,c[3]||'left')
}
function filters(y,home,action,filtered,none){
 group('Tìm kiếm và bộ lọc',70,y,1140,68,()=>{
  field(70,y,266,'Tìm sản phẩm',none?'Kéo':filtered?'Kéo':'Nhập mã hoặc tên',{hint:!(none||filtered),lead:'search',to:action});
  field(352,y,180,'Nhóm hàng',filtered?'Dụng cụ cắt tỉa':'Tất cả',{end:'down',to:action});
  field(548,y,179,'Loại cây',none?'Hoa lan':filtered?'Bonsai':'Tất cả',{end:'down',to:action});
  field(743,y,237,'Mục đích chăm sóc',none?'Bón dinh dưỡng':filtered?'Cắt tỉa & Tạo dáng':'Tất cả',{end:'down',to:filtered&&home==='catalog'?'none':action});
  btn(996,y+27,114,'Tìm kiếm',action);link(1125,y+37,84,'Đặt lại',home,'center')
 })
}
function productCell(x,y,width,i,to,withCode=true){
 const d=items[i];
 group('Sản phẩm / '+d[0],x,y,width,48,()=>{
  rect(x,y+2,44,44,wash,7);icon(x+9,y+11,symbols[d[2]],green,26);
  label(x+58,y+1,width-58,d[1],15,600,dark,'left',to);
  label(x+58,y+27,width-58,withCode?d[0]+'   ·   '+cats[d[2]]:d[0]+'   ·   '+d[3],13,400,muted)
 },to)
}
function catalog(id,name,role,mode=''){
 const adm=role==='M',found=mode==='filter',none=mode==='none',home=roles[role][2],detail=adm?'product':role==='C'?'item':'counterItem';
 screen(id,name,adm?'/products':'/catalog',adm?1070:none||found?900:976);
 header(role,home);
 title(adm?'Quản lý sản phẩm':role==='S'?'Bán hàng tại quầy':'Danh mục sản phẩm');
 if(adm)btn(1016,115,194,'Thêm sản phẩm','createProduct','primary','plus');
 else if(role==='S')btn(1040,115,170,'Mở giỏ hàng','cash','outline','cart');
 else {icon(933,126,'tag');label(945,126,266,'Giảm 20.000 đ cho đơn từ 500.000 đ',14,500,green,'right')}
 filters(186,home,adm?'manageFilter':role==='S'?'counterFilter':found?'none':'filtered',found,none);
 const indices=none?[]:found?[1,4]:adm?[0,1,2,3,4,5,6]:[0,1,2,3,4,5];
 label(70,291,260,indices.length+' sản phẩm',16,600,ink);
 if(adm){
  label(902,292,146,'Trạng thái',14,500,text,'right');
  ctl(1060,281,150,'Tất cả',{end:'down',to:'stopped'})
 }
 if(none){line(70,332,1140);empty(428,'search','Không tìm thấy sản phẩm','Hãy thử từ khóa khác hoặc thay đổi một trong các bộ lọc.','Đặt lại bộ lọc','catalog');footer();return}
 const cols=[[16,255,'Sản phẩm'],[338,188,'Loại cây & mục đích'],[564,130,'Quy cách & hạn'],[712,102,'Đơn giá','right'],[837,107,'Tồn kho','center'],[964,160,adm?'Trạng thái':'Thao tác','center']];
 tableHead(70,332,1140,cols);
 indices.forEach((i,j)=>{
  const y=376+j*88,d=items[i],no=!d[8]||i===5||i===6;
  group('Dòng / '+d[0],70,y,1140,88,()=>{
   productCell(86,y+20,316,i,adm&&i===6?'inactive':i===0?detail:i===1?(adm?'shearsManage':role==='S'?'counterShears':'shears'):null);
   label(408,y+21,217,d[6],14,500);
   label(408,y+46,213,care[d[7]],13,400,muted);
   label(634,y+21,142,d[3],14,400);
   label(634,y+46,148,i===5?'Đã quá hạn':d[9]||'Không áp dụng',13,i===5?600:400,i===5?danger:muted);
   label(778,y+33,106,d[5]+' đ',15,600,ink,'right');
   if(d[8]===0)badge(917,y+31,88,'Hết hàng','neutral');
   else label(907,y+34,107,d[8]+' '+d[4],14,500,text,'center');
   if(adm){
    badge(1025,y+31,109,i===6?'Ngừng bán':'Đang bán',i===6?'neutral':'ok');
    group('Chỉnh sửa',1157,y+24,37,40,()=>icon(1166,y+34,'edit',green,19),i===0?'editProduct':null)
   }else{
    btn(1037,y+26,148,'Thêm vào giỏ',no?null:roles[role][3],no?'off':'outline','plus',36)
   }
   line(70,y+87,1140)
  })
 });
 if(found)footer()
}
chapter('02   Mua hàng');
catalog('catalog','Danh mục sản phẩm','C');catalog('filtered','Lọc dụng cụ cho bonsai','C','filter');catalog('none','Không có kết quả','C','none');
function kv(x,y,w,title,value,split=178){
 label(x,y,split-8,title,14,400,muted);label(x+split,y,w-split,value,15,500,ink)
}
function detail(id,role,i=0,off=false){
 const d=items[i],adm=role==='M',home=roles[role][2];
 screen(id,off?'Sản phẩm ngừng bán':d[1],(adm?'/products/':'/catalog/')+d[0]);
 header(role,home);title(d[1],'',adm?'Quản lý sản phẩm':'Danh mục sản phẩm',home);
 label(70,201,470,d[0]+'     /     '+cats[d[2]],15,500,muted);
 if(adm){
  btn(1056,149,154,'Chỉnh sửa',i===0?'editProduct':null,'primary','edit');
  btn(835,149,209,off?'Mở bán lại':'Ngừng kinh doanh',off?'products':i===0?'stopDialog':null,'plain')
 }
 line(70,259,1140);
 label(70,296,450,'Thông tin sản phẩm',20,600,dark);
 const values=[['Nhóm hàng',cats[d[2]]],['Quy cách đóng gói',d[3]],['Đơn vị bán',d[4]==='bao'?'Bao':'Cái'],['Hạn sử dụng',d[9]||'Không áp dụng'],['Loại cây phù hợp',d[6]],['Mục đích chăm sóc',care[d[7]]]];
 values.forEach((a,j)=>{kv(70,355+51*j,659,a[0],a[1],224);line(70,391+51*j,659)});
 label(70,685,460,'Mô tả',18,600);
 label(70,727,680,i?'Lưỡi kéo hẹp giúp tỉa lá và cành nhỏ ở những vị trí khó tiếp cận.\nLau khô kéo sau khi sử dụng.':'Đất nung dạng hạt cỡ 3–6 mm, thoát nước tốt. Có thể phối trộn với\nđá bọt để thay đất cho bonsai hoặc sen đá.',15,400,text,'left','',25);
 group(adm?'Trạng thái kinh doanh':'Mua hàng',798,300,412,adm?313:357,()=>{
  rect(798,300,412,adm?313:357,white,8,border);
  label(826,325,353,'Giá bán',14,500,muted);
  label(826,354,171,d[5]+' đ',29,600,green);label(991,364,164,'/ '+d[4],16,400,muted);
  line(826,421,356);
  kv(826,447,356,'Tồn kho',d[8]+' '+d[4],179);
  if(adm){label(826,491,162,'Trạng thái',14,400,muted);badge(1005,487,124,off?'Ngừng bán':'Đang bán',off?'neutral':'ok');
   btn(826,544,356,'Nhập thêm hàng',off?null:'restock'+(i||''),off?'off':'outline','plus')
  }else{
   label(826,508,160,'Số lượng',14,500);quantity(1004,500,1,'',135);
   btn(826,578,356,'Thêm vào giỏ',roles[role][3],'primary','cart',48)
  }
 });
 footer()
}
detail('item','C');detail('shears','C',1);
screen('emptyCart','Giỏ hàng trống','/cart');header('C','cart',0);title('Giỏ hàng');line(70,190,1140);
empty(298,'cart','Giỏ hàng của bạn còn trống','Chọn sản phẩm trong danh mục để bắt đầu mua hàng.','Xem danh mục','catalog');footer();

const ref='05a87f3b-26d1-41c3-8a24-e2bc99d6cbe4',transfer='eea92cc6-dc52-411a-a42c-513271c3f7a4';
const methods={
 cod:['Khi nhận hàng','truck','Thanh toán khi nhận hàng','Chờ thu hộ'],
 card:['Thẻ tín dụng','card','Thẻ tín dụng','Đã thanh toán'],
 qr:['Chuyển khoản QR','qr','Chuyển khoản QR','Đã thanh toán'],
 later:['Trả sau','clock','Mua trước trả sau','Trả sau'],
 cash:['Tiền mặt','cash','Tiền mặt tại quầy','Đã thanh toán']
};
function mockQR(){
 let d='';for(let i=0;i<25;i++)for(let j=0;j<25;j++){
  let x=i>16?24-i:i,y=j>16?24-j:j;
  let flag=(i<8||j<8)&&x<8&&y<8?x<7&&y<7&&(x===0||x===6||y===0||y===6||(x>1&&x<5&&y>1&&y<5)):((i*31+j*17+(j*i)%23+i*i*7)%11)<5;
  if(flag)d+='M'+(i+2)+' '+(j+2)+'h1v1h-1Z'
 }return svg(path(d,dark),29)
}
function cartRows(y,readonly=false,priceChanged=false,staff=false){
 tableHead(70,y,710,[[12,236,'Sản phẩm'],[273,100,'Đơn giá','right'],[401,112,'Số lượng','center'],[525,readonly?171:122,'Thành tiền','right']]);
 for(let i=0;i<2;i++){
  let t=y+44+92*i,d=items[i],pr=i===0&&priceChanged;
  group('Dòng hàng / '+d[0],70,t,710,92,()=>{
   label(82,t+19,262,d[1],15,600,dark);
   label(82,t+47,268,d[0]+'   ·   '+d[3]+(readonly?'':'   ·   Còn '+d[8]+' '+d[4]),13,400,muted);
   label(342,t+34,101,(pr?'95.000':d[5])+' đ',14,400,pr?danger:ink,'right');
   if(readonly)label(471,t+34,112,'2',14,500,ink,'center');
   else{
    quantity(475,t+27,2,staff?'staffStockError':'stockError');
    group('Xóa dòng',739,t+27,38,38,()=>icon(748,t+36,'trash',muted,19),staff?'staffEmpty':'emptyCart')
   }
   label(595,t+34,readonly?171:122,(i?'320.000':pr?'190.000':'180.000')+' đ',15,600,ink,'right');
   line(70,t+91,710)
  })
 }
}
function totals(x,y,w,voucher=true,price=false,read=false){
 const rows=[['Tạm tính',price?'510.000 đ':'500.000 đ']];
 if(voucher)rows.push(['Voucher BONSAI10','−50.000 đ']);
 rows.push(['Ưu đãi đơn từ 500.000 đ','−20.000 đ']);
 if(read)rows.push(['Tổng giảm',voucher?'70.000 đ':'20.000 đ']);
 rows.forEach((a,i)=>{
  label(x,y+37*i,w-115,a[0],14,400,text);
  label(x+w-115,y+37*i,115,a[1],14,500,i?green:ink,'right')
 });
 let end=y+37*rows.length+6;line(x,end,w);
 label(x,end+25,w-148,'Tổng thanh toán',16,600,dark);
 label(x+w-151,end+18,151,price?'440.000 đ':voucher?'430.000 đ':'480.000 đ',23,700,green,'right')
}
function payFields(y,method,role,err){
 const staff=role==='S',modes=staff?['cash','card','qr']:['cod','card','qr','later'];
 label(70,y,600,'Phương thức thanh toán',20,600,dark);
 const widths=staff?[200,218,268]:[180,162,202,130];
 let x=70;
 modes.forEach((m,j)=>{
  let w=widths[j],active=m===method;
  group(methods[m][2],x,y+49,w,52,()=>{
   rect(x,y+49,w,52,active?wash:white,6,active?green:edge);
   icon(x+16,y+65,methods[m][1],active?green:muted);
   label(x+46,y+65,w-54,methods[m][0],14,active?600:500,active?green:text)
  },staff&&m!=='cash'?'staff'+m:m);x+=w+12
 });
 y+=132;
 if(method==='cod'){
  field(70,y,338,'Họ tên người nhận','Nguyễn Minh An');
  field(426,y,354,'Số điện thoại',err?'09':'Nhập 10–11 chữ số',{hint:!err,error:err?'Số điện thoại phải có 10–11 số và bắt đầu bằng 0.':''});
  field(70,y+(err?115:88),710,'Địa chỉ nhận hàng','Nhập số nhà, tên đường, phường hoặc xã, tỉnh hoặc thành phố',{hint:true})
 }else if(method==='cash'){
  field(70,y,338,'Tiền khách đưa (đ)','500.000');label(446,y,312,'Tiền thối lại',14,500,muted);
  label(446,y+31,316,p.id==='staffBare'||p.id==='staffVoucherError'?'20.000 đ':'70.000 đ',22,600,green)
 }else if(method==='qr'){
  rect(70,y,158,158,white,7,border);vector(76,y+6,146,146,mockQR(),'QR minh họa');
  label(254,y+1,508,'Chuyển khoản mô phỏng',16,600,dark);
  label(254,y+36,510,'Số tiền  430.000 đ',15,500,green);
  label(254,y+71,510,'Nội dung chuyển khoản',13,400,muted);
  label(254,y+94,514,transfer,15,500);
  check(254,y+134,481,'Tôi đã chuyển khoản đúng nội dung trên',true)
 }else if(method==='card'){
  field(70,y,413,'Số thẻ tín dụng','Nhập 16 chữ số',{hint:true,lead:'card'});
  field(501,y,140,'Hết hạn','MM/YY',{hint:true});field(659,y,121,'CVV','3–4 số',{hint:true});
  field(70,y+87,710,'Tên chủ thẻ','NGUYEN MINH AN');
  label(70,y+173,710,'Chỉ dùng dữ liệu mô phỏng. Không nhập thông tin thẻ thật.',14,400,muted)
 }else{
  label(70,y,700,'Kỳ hạn trả sau',15,600);
  check(70,y+40,292,'14 ngày  ·  Đến 04/01/2027',true,true);
  check(395,y+40,336,'30 ngày  ·  Đến 20/01/2027',false,true);
  label(70,y+81,707,'Áp dụng cho đơn có tổng thanh toán tối đa 5.000.000 đ.',14,400,muted);
  check(70,y+127,710,'Tôi đồng ý thanh toán đủ số tiền trước hoặc vào ngày đến hạn.',true)
 }
}
function cart(id,method,staff=false,state=''){
 const role=staff?'S':'C',bad=state==='voucher',has=!bad&&state!=='bare',changed=state==='price',
 fail=state==='fail',other={voucher:'Voucher hết hạn',bare:'Chưa áp mã',price:'Giá bán thay đổi',fail:'Thanh toán thất bại',stock:'Không đủ tồn kho',invalid:'Sai số điện thoại',simulate:'Giả lập thất bại'};
 const warning={price:'Giá Đất Akadama hạt trung đã đổi từ 90.000 đ lên 95.000 đ. Vui lòng kiểm tra lại tổng tiền.',stock:'Không thể cập nhật lên 30 bao. Kho chỉ còn 28 bao đất Akadama. Giỏ hàng vẫn giữ số lượng cũ.',fail:'Thanh toán mô phỏng thất bại. Đơn đã hủy, giỏ hàng vẫn được giữ để bạn thử lại.'}[state];
 let y=warning?260:196,base=staff?'cash':'cod',test=state==='simulate',sim=staff?'staffSimulation':'simulation';
 screen(id,other[state]||methods[method][2],'/cart',warning?1050:980);
 header(role,'cart');title(staff?'Giỏ hàng tại quầy':'Giỏ hàng');
 link(605,131,175,'Làm trống giỏ',staff?'staffEmpty':'emptyCart','right');
 if(warning)alertBox(70,179,1140,warning,true,fail?(staff?'staffFailed':'failed'):base);
 cartRows(y,false,changed,staff);
 icon(70,y+253,'back',green,18);link(98,y+252,218,staff?'Thêm sản phẩm':'Tiếp tục mua hàng',roles[role][2]);
 payFields(y+314,method,role,state==='invalid');
 const offset=bad?30:0;
 group('Xác nhận thanh toán',820,y,390,641+offset,()=>{
  rect(820,y,390,641+offset,white,9,border);
  label(846,y+25,338,'Tóm tắt đơn hàng',21,600,dark);
  label(846,y+83,320,'Mã giảm giá',14,500);
  ctl(846,y+112,228,has?'BONSAI10':bad?'OLD2025':'Nhập mã voucher',{hint:!bad&&!has,lead:'tag',error:bad,to:has?(staff?'staffVoucherError':'voucherError'):base});
  btn(1085,y+112,99,has?'Gỡ mã':'Áp dụng',has?(staff?'staffBare':'bare'):base,'outline');
  if(bad){label(846,y+161,338,'Mã đã hết hạn. Hãy gỡ hoặc thay mã.',13,500,danger);link(1118,y+161,66,'Gỡ mã',staff?'staffBare':'bare','right',13)}
  else if(has){icon(846,y+166,'check',green,16);label(870,y+164,228,'Giảm 10%, tối đa 50.000 đ',13,500,green);link(1094,y+164,90,'Đổi mã',staff?'staffBare':'bare','right',13)}
  else label(846,y+165,338,'Mỗi đơn hàng áp dụng một mã.',13,400,muted);
  let top=y+offset;
  line(846,top+210,338);totals(846,top+235,338,has,changed);
  line(846,top+440,338);
  label(846,top+464,338,'Kết quả mô phỏng',14,600);
  check(846,top+497,160,'Thành công',!test,true,base);check(1012,top+497,158,'Thất bại',test,true,sim);
  const to=staff?{cash:'cashDone',card:'staffcardDone',qr:'staffqrDone'}[method]:method+'Done';
  btn(846,top+556,338,fail?'Thử lại':staff?'Xác nhận bán hàng':'Xác nhận đặt hàng',bad?null:test?(staff?'staffRetry':'retry'):fail?base:state==='invalid'?'cod':changed?'orderPrice':!has?(staff?'orderStaffBare':'orderBare'):to,bad?'off':'primary','',48);
 });
}
chapter('03   Giỏ hàng và thanh toán');
cart('cod','cod');cart('card','card');cart('qr','qr');cart('later','later');
cart('bare','cod',false,'bare');cart('voucherError','cod',false,'voucher');
cart('priceChange','cod',false,'price');cart('stockError','cod',false,'stock');
cart('deliveryError','cod',false,'invalid');cart('simulation','cod',false,'simulate');cart('retry','cod',false,'fail');
chapter('04   Bán tại quầy');
catalog('counter','Danh mục tại quầy','S');catalog('counterFilter','Lọc sản phẩm tại quầy','S','filter');
detail('counterItem','S');detail('counterShears','S',1);
cart('cash','cash',true);cart('staffcard','card',true);cart('staffqr','qr',true);
cart('staffSimulation','cash',true,'simulate');cart('staffRetry','cash',true,'fail');cart('staffBare','cash',true,'bare');cart('staffVoucherError','cash',true,'voucher');cart('staffStockError','cash',true,'stock');screen('staffEmpty','Giỏ hàng trống tại quầy','/cart');header('S','cart',0);title('Giỏ hàng tại quầy');line(70,190,1140);empty(298,'cart','Giỏ hàng còn trống','Tìm sản phẩm trong danh mục để lập đơn cho khách.','Chọn sản phẩm','counter');footer();

const ids=['bc9ab4f1-e502-4084-b0a1-071ba6e1945b','6daa1e15-5709-425e-bf9e-eb4f40a926ca','a46c15ca-8890-40c5-b13b-4370c61f2316','d38ac353-af06-4e1e-a9af-45c6a2fc780d','4d77bf91-63b8-482b-84c7-807dc7c53870','c1a4b127-46dc-47ac-b023-292194d158f8','1d818e17-a136-4377-a35f-b94ccf481766','bf83a2b1-d9be-4428-9164-44f17e802ecc','900de43a-42b7-451c-8ac5-579562a74ea3'];
const sales=[['cod','customer1','21/12/2026 10:15:23','codDone'],['card','customer1','21/12/2026 09:48:06','cardDone'],['cash','staff1','20/12/2026 16:34:18','cashDone'],['qr','staff1','20/12/2026 15:18:41','staffqrDone'],['cod','customer1','20/12/2026 14:31:29','failed'],['later','customer1','20/12/2026 09:02:35','laterDone'],['cash','staff1','19/12/2026 16:32:10','staffFailed'],['qr','customer1','19/12/2026 12:24:10','qrDone'],['card','staff1','19/12/2026 08:30:12','staffcardDone']];
function pager(y,n){
 label(70,y+8,450,'Hiển thị 1–'+n+' trong '+n+' đơn hàng',14,400,muted);
 label(826,y+8,225,'20 đơn mỗi trang',14,400,muted,'right');
 rect(1086,y,124,36,white,6,border);rect(1128,y,40,36,green,0);
 label(1128,y+8,40,'1',14,600,white,'center');icon(1099,y+10,'prev',gray,16);icon(1181,y+10,'next',gray,16)
}
function orders(role,filter=false){
 const adm=role==='M',staff=role==='S',r=roles[role];
 const rows=sales.map((a,i)=>i).filter(i=>(adm||sales[i][1]===r[0])&&(!filter||[4,6].includes(i)));
 const name=adm?'Đơn hàng toàn cửa hàng':staff?'Đơn tại quầy của tôi':'Đơn hàng của tôi';
 screen(r[4]+(filter?'Filter':''),name+(filter?' · Đã hủy':''),'/orders',Math.max(900,480+rows.length*76));
 header(role,r[4]);title(adm?'Đơn hàng':'Đơn hàng của tôi',adm?'Tất cả giao dịch tại quầy và đơn khách tự đặt.':'Chỉ hiển thị các đơn do bạn lập.');
 field(70,218,548,'Tìm kiếm',adm?'Mã đơn hoặc tên đăng nhập của người lập':'Nhập mã đơn hàng',{lead:'search',hint:true});
 field(638,218,280,'Trạng thái đơn',filter?'Đã hủy':'Tất cả',{end:'down',to:r[4]+(filter?'':'Filter')});
 btn(938,245,138,'Tìm kiếm',r[4]+'Filter','primary','search');btn(1090,245,120,'Đặt lại',r[4],'plain');
 let cols=[[16,327,'Mã đơn hàng'],[369,179,'Thời điểm lập'],[adm?695:598,174,'Thanh toán'],[867,117,'Trạng thái'],[984,139,'Tổng tiền','right']];
 if(adm)cols.push([550,128,'Người lập']);
 tableHead(70,327,1140,cols);
 rows.forEach((i,j)=>{
  const sale=sales[i],m=methods[sale[0]],y=371+j*76,bad=[4,6].includes(i),x=adm?765:668;
  group('Đơn / '+ids[i],70,y,1140,76,()=>{
   label(86,y+28,344,ids[i],14,500,green);label(439,y+28,182,sale[2],14,400);
   if(adm)label(620,y+28,132,sale[1],14,500);
   label(x,y+15,160,m[0],14,500);label(x,y+41,161,bad?'Thất bại':m[3],13,400,bad?danger:muted);
   badge(937,y+25,101,bad?'Đã hủy':'Hoàn tất',bad?'warn':'ok');
   label(1054,y+28,139,'430.000 đ',15,600,ink,'right');line(70,y+75,1140)
  },adm?'order'+i:sale[3])
 });
 pager(400+rows.length*76,rows.length)
}
function order(i,adm=false,variant=''){
 const price=variant==='orderPrice',voucher=!variant||price;
 const s=sales[i],method=s[0],m=methods[method],staff=s[1]==='staff1',role=adm?'M':staff?'S':'C',bad=i===4||i===6;
 const name=(bad?'Đơn hủy':m[0])+' · '+(adm?s[1]:staff?'Tại quầy':'Tự mua');
 const code=variant?ids[i].slice(0,35)+(price?'f':'e'):ids[i];
 screen(variant||(adm?'order'+i:s[3]),name+(variant?(price?' · Giá mới':' · Không voucher'):''),'/orders/'+code,1024);header(role,roles[role][4],bad?4:0);
 title('Chi tiết đơn hàng','',adm?'Tất cả đơn hàng':'Đơn hàng của tôi',roles[role][4]);
 badge(369,156,108,bad?'Đã hủy':'Hoàn tất',bad?'warn':'ok');
 alertBox(70,213,1140,bad?'Đơn đã hủy do thanh toán mô phỏng thất bại. Tồn kho không thay đổi.':adm?'Đơn hàng đã hoàn tất. Thông tin được ghi nhận tại thời điểm giao dịch.':'Đơn hàng đã được ghi nhận thành công.',bad);
 kv(70,292,641,'Mã đơn hàng',code,143);
 kv(70,333,641,'Người lập',s[1]+'   ·   '+(staff?'Nhân viên':'Khách hàng'),143);
 kv(820,292,390,'Thời điểm lập',s[2],150);kv(820,333,390,'Múi giờ','Việt Nam (UTC+7)',150);
 cartRows(397,true,price);
 group('Chi tiết giá',820,397,390,397,()=>{
  rect(820,397,390,397,white,8,border);label(846,420,338,'Tóm tắt đơn hàng',20,600,dark);
  totals(846,476,338,voucher,price,true);line(846,716,338);
  label(846,735,338,voucher?'BONSAI10 giảm 10% cho đơn từ 200.000 đ,\ntối đa 50.000 đ.':'Đơn đủ điều kiện giảm 20.000 đ theo ngưỡng.',14,400,muted)
 });
 label(70,661,620,'Thông tin thanh toán',20,600,dark);
 const details={
  cod:[['Người nhận','Nguyễn Minh An   ·   09•• ••• 123'],['Địa chỉ','12 đường Mai, phường Vườn Xanh, TP. HCM']],
  card:[['Số thẻ','**** **** **** 4242'],['Chủ thẻ','NGUYEN MINH AN   ·   08/29']],
  cash:[['Tiền khách đưa','500.000 đ'],['Tiền thối lại',voucher?'70.000 đ':'20.000 đ']],
  qr:[['Mã giao dịch',transfer],['Nội dung chuyển khoản',transfer]],
  later:[['Kỳ hạn','14 ngày'],['Hạn thanh toán','03/01/2027']]
 };
 const record=[['Phương thức',m[2]],['Trạng thái thanh toán',bad?'Thất bại':m[3]],['Mã tham chiếu',variant?ref.slice(0,34)+'f'+(price?9:i):ref.slice(0,35)+i]].concat(details[method]);
 record.forEach((a,j)=>kv(70,714+j*43,697,a[0],a[1],217));
 if(bad&&!adm)btn(820,826,390,'Quay lại giỏ hàng',staff?'cash':'cod','outline','cart')
}
chapter('05   Đơn hàng cá nhân');
orders('C');orders('C',true);orders('S');orders('S',true);sales.forEach((s,i)=>order(i));
order(0,false,'orderBare');order(2,false,'orderStaffBare');order(0,false,'orderPrice');
chapter('06   Quản lý sản phẩm');
screen('hub','Trang chủ kiêm nhiệm','/');header('B','hub');
title('Công việc tại cửa hàng','Chọn nghiệp vụ bạn muốn thực hiện.');
const tasks=[['cart','Bán tại quầy','Tìm hàng và lập giỏ cho khách.','counter'],['box','Quản lý sản phẩm','Thêm, sửa và ngừng kinh doanh.','products'],['soil','Kho hàng','Nhập hàng và tra cứu phiếu nhập.','stock'],['tag','Khuyến mãi','Quản lý voucher và ưu đãi tự động.','promos'],['doc','Đơn hàng','Xem giao dịch của cả cửa hàng.','orders']];
tasks.forEach((d,i)=>{
 let y=240+i*104;line(70,y,638);
 group(d[1],70,y,638,104,()=>{
  icon(83,y+36,d[0],green,32);label(147,y+23,434,d[1],18,600,dark);label(147,y+55,454,d[2],14,400,muted);icon(661,y+42,'next')
 },d[3])
});
line(70,760,638);illustration(753,322,462);footer();
catalog('products','Quản lý sản phẩm','M');catalog('manageFilter','Lọc danh mục quản lý','M','filter');
detail('product','M');detail('shearsManage','M',1);detail('inactive','M',6,true);
function productForm(id,edit,err=false){
 let name=edit?'Chỉnh sửa sản phẩm':'Thêm sản phẩm';
 screen(id,err?'Mã sản phẩm bị trùng':name,edit?'/products/DT-01/edit':'/products/new',1070);
 header('M','products');title(name,'','Quản lý sản phẩm','products');
 line(70,217,1140);
 label(70,251,605,'Thông tin cơ bản',20,600,dark);
 field(70,303,194,'Mã sản phẩm *',err||edit?'DT-01':'PB-03',{lock:edit,error:err?'Mã này đã tồn tại.':''});
 field(282,303,410,'Tên sản phẩm *',edit?items[0][1]:'Phân hữu cơ viên nén');
 field(70,409,300,'Nhóm hàng *',edit?'Đất trồng':'Phân bón',{end:'down',lock:edit});
 field(388,409,304,'Đơn vị bán *',edit?'Bao':'Túi',{end:'down',lock:edit});
 field(70,505,300,'Quy cách đóng gói *',edit?'Bao 5 lít':'Túi 1 kg',{lock:edit});
 field(388,505,304,edit?'Hạn sử dụng':'Hạn sử dụng *',edit?'Không áp dụng':'30/09/2027',{end:'cal',lock:edit});
 field(70,601,300,'Giá bán (đ) *',edit?'90.000':'80.000');
 field(388,601,304,'Tồn kho',edit?'28 bao':'0 túi',{lock:true});
 field(70,698,622,'Mô tả ngắn',edit?'Đất nung dạng hạt cỡ 3–6 mm, thoát nước tốt.':'Nhập mô tả sản phẩm',{h:96,hint:!edit,help:'Tối đa 500 ký tự.'});
 rect(732,250,1,597,border);
 label(779,251,430,'Loại cây phù hợp *',20,600,dark);
 plants.forEach((a,i)=>check(779,301+i*34,414,a,edit?i===0||i===3:i===6));
 label(779,546,434,'Chọn “Dùng chung” hoặc một hay nhiều loại cây.',14,400,muted);
 label(779,609,424,'Mục đích chăm sóc *',20,600,dark);
 care.forEach((a,i)=>check(779,657+i*34,424,a,edit?i===2:i===0));
 rect(70,894,1140,46,wash,6);icon(84,907,edit?'lock':'info');
 label(116,907,1082,edit?'Sản phẩm đã có tồn kho. Nhóm hàng, đơn vị, quy cách và hạn sử dụng đã được khóa.':'Sản phẩm mới được mở bán với tồn kho bằng 0. Hãy nhập hàng trước khi bán.',14,400,dark);
 btn(908,975,114,'Hủy','products','plain');btn(1036,975,174,edit?'Lưu thay đổi':'Lưu sản phẩm',err?'createProduct':edit?'product':'products')
}
productForm('createProduct',false);productForm('editProduct',true);productForm('skuError',false,true);
function confirmStop(){
 detail('stopDialog','M');p.name='Xác nhận ngừng bán';
 rect(0,0,1280,900,'#15281D',0,'','Lớp phủ',.36);
 group('Xác nhận ngừng kinh doanh',367,308,546,284,()=>{
  rect(367,308,546,284,white,10);label(395,333,464,'Ngừng kinh doanh sản phẩm?',22,600,dark);
  icon(860,337,'close',muted);line(367,388,546);
  label(395,415,487,'Đất Akadama hạt trung sẽ được ẩn khỏi danh mục bán\nhàng và không thể nhập thêm. Số tồn và lịch sử giao dịch\nvẫn được giữ nguyên.',15,400,text,'left','',25);
  line(367,516,546);btn(570,534,105,'Hủy','product','plain');btn(687,534,202,'Ngừng kinh doanh','stopped')
 })
}
confirmStop();
screen('stopped','Sản phẩm đã ngừng bán','/products');header('M','products');title('Quản lý sản phẩm');btn(1016,115,194,'Thêm sản phẩm','createProduct','primary','plus');
filters(186,'products','manageFilter',false,false);alertBox(70,289,1140,'Đã ngừng kinh doanh Đất Akadama hạt trung. Tồn kho vẫn còn 28 bao.');
label(70,380,217,'2 sản phẩm',16,600);ctl(995,369,215,'Ngừng kinh doanh',{end:'down',to:'products'});
tableHead(70,438,1140,[[16,230,'Sản phẩm'],[345,185,'Loại cây & mục đích'],[566,120,'Quy cách'],[720,120,'Đơn giá'],[842,108,'Tồn kho'],[969,141,'Thao tác','center']]);
[0,6].forEach((i,j)=>{
 let y=482+88*j,d=items[i];productCell(86,y+21,320,i,i===6?'inactive':'stopped');
 label(415,y+21,212,d[6],14,500);label(415,y+46,212,care[d[7]],13,400,muted);
 label(636,y+21,145,d[3],14,500);label(636,y+46,145,'Không áp dụng',13,400,muted);
 label(790,y+33,114,d[5]+' đ',15,600);label(912,y+34,110,d[8]+' '+d[4],14);
 btn(1040,y+25,138,'Mở bán lại','products','outline');line(70,y+87,1140)
});footer();

chapter('07   Kho hàng và phiếu nhập');
function inventoryTabs(history){
 label(70,184,135,'Tồn kho',16,history?500:600,history?muted:green,'left','stock');
 label(205,184,213,'Lịch sử phiếu nhập',16,history?600:500,history?green:muted,'left','receipts');
 line(70,225,1140);rect(history?205:70,222,history?150:78,4,mint,2)
}
function stock(mode=''){
 const out=mode==='out',yes=mode==='yes';
 screen(out?'outOfStock':yes?'inStock':'stock',out?'Hết hàng':yes?'Còn hàng':'Tồn kho','/inventory',out?900:1010);
 header('M','stock');title('Kho hàng');inventoryTabs(false);
 field(70,250,510,'Tìm sản phẩm','Nhập mã hoặc tên',{lead:'search',hint:true});
 field(600,250,306,'Tình trạng tồn kho',out?'Hết hàng':yes?'Còn hàng':'Tất cả',{end:'down',to:out?'inStock':yes?'stock':'outOfStock'});
 btn(926,277,146,'Tìm kiếm',out?'outOfStock':'inStock','primary','search');btn(1086,277,124,'Đặt lại','stock','plain');
 tableHead(70,358,1140,[[16,310,'Sản phẩm'],[367,121,'Quy cách'],[515,143,'Hạn sử dụng'],[673,136,'Tồn kho','right'],[844,132,'Trạng thái'],[973,157,'Thao tác','center']]);
 const indices=out?[3]:yes?[0,1,2,4,5,6]:[0,1,2,3,4,5,6];
 indices.forEach((i,j)=>{
  const y=402+78*j,d=items[i],bad=i===5||i===6;
  group('Tồn kho / '+d[0],70,y,1140,78,()=>{
   productCell(86,y+15,326,i,i===0?'product':i===6?'inactive':null);
   label(437,y+29,138,d[3],14);label(585,y+29,155,d[9]||'Không áp dụng',14,400,i===5?danger:muted);
   label(743,y+28,136,d[8]+' '+d[4],15,600,ink,'right');
   badge(914,y+26,112,bad?(i===5?'Quá hạn':'Ngừng bán'):d[8]?'Còn hàng':'Hết hàng',i===5?'warn':bad||!d[8]?'neutral':'ok');
   btn(1056,y+21,142,'Nhập hàng',bad?null:'restock'+(i||''),bad?'off':'outline','plus',36);
   line(70,y+77,1140)
  })
 });if(out)footer()
}
stock();stock('out');stock('yes');
const receipt='fb38dabe-256f-4518-8ffb-dde8e63e8100';
function restock(i=0,error=false){
 let d=items[i];screen(error?'stockInvalid':'restock'+(i||''),error?'Sai số lượng nhập':'Nhập thêm · '+d[0],'/inventory/restock');
 header('M','stock');title('Nhập thêm hàng','','Tồn kho','stock');line(70,220,1140);
 productCell(70,258,612,i,null);
 field(70,354,318,'Số lượng nhập ('+d[4]+')',error?'0':'20',{error:error?'Số lượng phải là số nguyên lớn hơn 0.':''});
 field(70,475,618,'Ghi chú (không bắt buộc)','Nhập bổ sung tháng 12',{h:115,help:'Tối đa 255 ký tự.'});
 rect(779,260,431,346,white,9,border);
 label(806,289,375,'Đối chiếu tồn kho',20,600,dark);
 kv(806,354,370,'Quy cách',d[3],214);kv(806,409,370,'Tồn trước khi nhập',d[8]+' '+d[4],214);kv(806,464,370,'Nhập thêm',error?'—':'+20 '+d[4],214);
 line(806,519,370);label(806,549,210,'Tồn sau khi nhập',15,600);label(1020,545,153,error?'—':(d[8]+20)+' '+d[4],19,600,green);
 line(70,705,1140);btn(876,742,117,'Hủy','stock','plain');btn(1006,742,204,'Xác nhận nhập hàng',error?'restock':'received'+(i||''))
}
for(let i=0;i<5;i++)restock(i);restock(0,true);
function receiptView(i){
 let d=items[i];screen('received'+(i||''),'Phiếu nhập · '+d[0],'/inventory/receipts');
 header('M','stock');title('Phiếu nhập hàng','','Lịch sử phiếu nhập','receipts');
 alertBox(70,220,1140,'Đã nhập thêm 20 '+d[4]+'. Tồn kho hiện tại là '+(d[8]+20)+' '+d[4]+'.');
 kv(70,311,682,'Mã phiếu',receipt.slice(0,-1)+i,155);kv(70,367,682,'Thời điểm','21/12/2026 11:2'+(6-i)+':31',155);
 kv(815,311,370,'Người nhập','manager',152);kv(815,367,370,'Múi giờ','UTC+7',152);
 tableHead(70,446,1140,[[16,300,'Sản phẩm'],[398,158,'Quy cách'],[600,129,'Tồn trước','right'],[787,129,'Nhập thêm','right'],[977,129,'Tồn sau','right']]);
 productCell(86,514,336,i,null);label(468,526,189,d[3]);
 ;[d[8],'+20',d[8]+20].forEach((value,j)=>label([670,857,1047][j],526,129,value+' '+d[4],16,600,j?green:ink,'right'));
 line(70,585,1140);kv(70,625,814,'Ghi chú','Nhập bổ sung tháng 12',155);
 btn(974,728,236,'Quay về kho hàng','stock','outline','back');footer()
}
for(let i=0;i<5;i++)receiptView(i);
function receipts(filtered=false){
 screen(filtered?'receiptFilter':'receipts',filtered?'Phiếu nhập theo mã':'Lịch sử phiếu nhập','/inventory/receipts');
 header('M','stock');title('Kho hàng');inventoryTabs(true);
 field(70,260,534,'Tìm sản phẩm',filtered?'DT-01':'Nhập mã hoặc tên',{lead:'search',hint:!filtered});
 btn(622,287,134,'Tìm kiếm','receiptFilter','primary','search');btn(770,287,116,'Đặt lại','receipts','plain');
 tableHead(70,376,1140,[[14,338,'Mã phiếu & thời điểm'],[355,272,'Sản phẩm'],[633,108,'Tồn trước','right'],[754,112,'Nhập thêm','right'],[879,110,'Tồn sau','right'],[1017,119,'Người nhập']]);
 items.slice(0,filtered?1:5).forEach((d,i)=>{
  let y=420+i*78;
  group('Phiếu nhập / '+d[0],70,y,1140,78,()=>{
   label(84,y+15,337,receipt.slice(0,-1)+i,14,500,green);label(84,y+41,325,'21/12/2026 11:2'+(6-i)+':31',13,400,muted);
   label(425,y+15,270,d[1],14,500);label(425,y+41,267,d[0]+'   ·   '+d[3],13,400,muted);
   ;[d[8],'+20',d[8]+20].forEach((v,j)=>label([703,824,949][j],y+29,[108,112,110][j],v+' '+d[4],14,j?600:400,j===1?green:ink,'right'));
   label(1087,y+29,104,'manager',14);line(70,y+77,1140)
  },'received'+(i||''))
 });if(filtered)footer()
}
receipts();receipts(true);
chapter('08   Khuyến mãi');
const campaigns=[['BONSAI10','10%','50.000 đ','200.000 đ','01/12/2026','31/12/2026',true],['GIAM30K','30.000 đ','—','150.000 đ','15/12/2026','15/01/2027',true],['OFF50K','50.000 đ','—','350.000 đ','01/12/2026','31/12/2026',false],['OLD2025','15%','80.000 đ','300.000 đ','01/10/2025','31/12/2025',false]];
function promos(id,off=false,thresholdOff=false){
 screen(id,id==='promos'?'Quản lý khuyến mãi':off?'Tắt voucher':'Tắt ưu đãi theo ngưỡng','/vouchers',968);
 header('M','promos');title('Khuyến mãi');btn(1030,115,180,'Tạo voucher','createPromo','primary','plus');
 group('Chính sách theo ngưỡng',70,194,1140,234,()=>{
  rect(70,194,1140,234,wash,8);label(94,218,533,'Ưu đãi tự động theo giá trị đơn hàng',20,600,dark);
  toggle(1084,222,!thresholdOff,thresholdOff?'promos':'thresholdOff');label(1132,223,70,thresholdOff?'Tắt':'Bật',14,500);
  label(94,258,880,'Xét trên tạm tính trước khi trừ voucher. Mỗi đơn có thể hưởng cả hai ưu đãi.',14,400,text);
  field(94,313,377,'Tên ưu đãi','Ưu đãi đơn từ 500.000 đ');field(491,313,217,'Đơn tối thiểu (đ)','500.000');field(728,313,228,'Số tiền giảm (đ)','20.000');
  btn(977,340,207,'Lưu thay đổi','promos','outline')
 });
 label(70,482,665,'Danh sách voucher',20,600,dark);
 tableHead(70,538,1140,[[14,146,'Mã voucher'],[190,109,'Mức giảm'],[323,144,'Giảm tối đa'],[476,152,'Đơn tối thiểu'],[641,187,'Thời gian hiệu lực'],[869,98,'Bật / tắt'],[1010,125,'Thao tác']]);
 campaigns.forEach((v,i)=>{
  let y=582+i*82;
  group('Voucher / '+v[0],70,y,1140,82,()=>{
   label(84,y+30,156,v[0],15,600,dark);label(260,y+31,128,v[1],14,500);
   label(393,y+31,146,v[2],14);label(546,y+31,153,v[3],14);
   label(711,y+17,212,v[4]+' 00:00:00',14);label(711,y+43,214,v[5]+' 23:59:59',14,400,i===3?danger:muted);
   toggle(944,y+30,i===0?!off:v[6],i===0?(off?'promos':'voucherOff'):null);
   link(1080,y+31,112,'Chỉnh sửa','editPromo'+i);line(70,y+81,1140)
  })
 })
}
promos('promos');promos('voucherOff',true);promos('thresholdOff',false,true);
function voucher(i=-1,err=false){
 let edit=i>=0,v=edit?campaigns[i]:['XANH15','15%','75.000 đ','300.000 đ','01/01/2027','31/01/2027',true],percent=v[1].includes('%');
 screen(err?'dateError':edit?'editPromo'+i:'createPromo',err?'Khoảng hiệu lực không hợp lệ':edit?'Chỉnh sửa · '+v[0]:'Tạo voucher',edit?'/vouchers/'+v[0]+'/edit':'/vouchers/new',938);
 header('M','promos');title(edit?'Chỉnh sửa voucher':'Tạo voucher','','Khuyến mãi','promos');line(70,217,1140);
 field(70,259,374,'Mã voucher *',v[0],{lock:edit,help:edit?'Mã voucher không thể thay đổi.':'3–30 ký tự, gồm chữ, số, gạch ngang hoặc gạch dưới.'});
 field(468,259,374,'Loại giảm *',percent?'Theo phần trăm':'Số tiền cố định',{end:'down'});
 field(70,392,374,percent?'Mức giảm (%) *':'Mức giảm (đ) *',v[1].replace(/%| đ/g,''),{help:percent?'Nhập số nguyên từ 1 đến 99.':'Nhập số tiền lớn hơn 0.'});
 field(468,392,374,'Giảm tối đa (đ)',percent?v[2].replace(' đ',''):'Không áp dụng',{lock:!percent});
 field(70,521,374,'Giá trị đơn tối thiểu (đ) *',v[3].replace(' đ',''));
 label(468,521,364,'Trạng thái',14,500);toggle(468,558,v[6]);label(518,559,310,v[6]?'Đang bật':'Đã tắt',14,500);
 field(70,632,374,'Bắt đầu *',v[4]+' 00:00:00',{end:'cal'});field(468,632,374,'Kết thúc *',(err?'01/12/2026':v[5])+' 23:59:59',{end:'cal',error:err?'Thời điểm kết thúc phải sau thời điểm bắt đầu.':''});
 rect(894,259,316,295,wash,8);icon(919,288,'tag',green,26);
 label(919,338,264,'Điều kiện áp dụng',19,600,dark);
 label(919,383,269,'Mỗi đơn chỉ áp dụng một mã.\nCó thể giảm thêm nếu đơn đạt\nngưỡng ưu đãi tự động.',15,400,text,'left','',25);
 label(919,488,265,'Giờ Việt Nam (UTC+7)',14,500,green);
 line(70,793,1140);btn(905,830,110,'Hủy','promos','plain');btn(1030,830,180,'Lưu voucher',err?'createPromo':'promos')
}
voucher();campaigns.forEach((v,i)=>voucher(i));voucher(-1,true);
chapter('09   Đơn hàng toàn cửa hàng');orders('M');orders('M',true);sales.forEach((s,i)=>order(i,true));
chapter('10   Thông báo hệ thống');
for(const a of [['403','Bạn không có quyền truy cập','Tài khoản hiện tại không được phép mở trang này.'],['404','Không tìm thấy nội dung','Sản phẩm hoặc đơn hàng bạn tìm không tồn tại.'],['500','Không thể tải trang','Đã có lỗi xảy ra khi xử lý yêu cầu. Vui lòng thử lại sau.']]){
 screen('error'+a[0],a[0]+' · '+a[1],'/error');header('C','');
 label(70,248,1140,a[0],66,700,green,'center');label(70,357,1140,a[1],30,600,dark,'center');
 label(70,423,1140,a[2],16,400,muted,'center');btn(527,499,226,'Quay lại danh mục','catalog','primary','back');footer()
}

chapter('00   Bắt đầu');
screen('guide','Mục lục thiết kế','BonsaiCare');
brand(70,42,'home');label(616,51,594,'Desktop    /    1.280 px    /    Bootstrap 5',15,500,muted,'right');line(70,115,1140);
label(70,157,710,'Mục lục thiết kế',34,600,dark);
label(70,221,870,'Chọn một nhóm để xem các màn hình mẫu trong chế độ trình chiếu.',16,400,muted);
const guide=[
 ['Truy cập','Trang chủ, đăng nhập và đăng ký','home'],
 ['Mua hàng','Danh mục, bộ lọc và chi tiết sản phẩm','catalog'],
 ['Giỏ hàng','Thanh toán mô phỏng cho khách hàng','cod'],
 ['Bán tại quầy','Danh mục và thanh toán cho nhân viên','counter'],
 ['Đơn hàng cá nhân','Lịch sử và chi tiết đơn của tôi','mine'],
 ['Sản phẩm','Thêm, sửa và ngừng kinh doanh','products'],
 ['Kho hàng','Tồn kho, nhập hàng và phiếu nhập','stock'],
 ['Khuyến mãi','Voucher và ưu đãi tự động','promos'],
 ['Đơn hàng cửa hàng','Tra cứu tất cả đơn theo quyền quản lý','orders'],
 ['Thông báo hệ thống','Truy cập bị từ chối và lỗi trang','error403']
];
guide.forEach((v,i)=>{
 let x=i<5?70:669,y=291+i%5*93;
 group('Mở / '+v[0],x,y,539,93,()=>{
  line(x,y,539);label(x,y+30,53,('0'+(i+1)).slice(-2),18,600,green);
  label(x+58,y+18,430,v[0],18,600,dark);
  label(x+58,y+49,432,v[1],14,400,muted);
  icon(x+505,y+35,'go')
 },v[2])
});
line(70,756,1140);
btn(70,803,219,'Thành phần giao diện','kit','outline');btn(308,803,250,'Trang chủ kiêm nhiệm','hub','plain');
btn(1017,803,193,'Mở trang chủ','home');link(578,813,144,'Nhận diện','identity','center');link(753,813,216,'Trạng thái và lỗi','states','center');
screen('kit','Thành phần giao diện','Bootstrap 5',1100);
label(70,55,679,'Thành phần giao diện',31,600,dark);link(931,68,279,'Trở về mục lục','guide','right');
label(70,115,1108,'Khung rộng 1.280 px    /    Vùng nội dung 1.140 px    /    12 cột    /    Khoảng cách giữa các cột 24 px',15,400,muted);
const palette=[[white,'Nền'],[lime,'Trạng thái'],[mint,'Điểm nhấn'],[green,'Nút chính']];
palette.forEach((a,i)=>{
 let x=70+291*i;
 rect(x,170,267,89,a[0],7,i===0?border:'','Màu / '+a[1]);
 label(x,277,122,a[1],14,600,dark);label(x+132,277,135,a[0],14,500,muted,'right')
});
line(70,332,1140);label(70,368,523,'Kiểu chữ',20,600,dark);label(70,420,490,'Tiêu đề trang',30,600,dark);label(70,481,491,'Tiêu đề nội dung',20,600,dark);
label(70,532,505,'Inter Regular 15 px dùng cho nội dung chính.',15);label(70,577,495,'Chú thích và thông tin phụ  ·  13 px',13,400,muted);
label(680,368,530,'Nút thao tác',20,600,dark);
btn(680,419,157,'Xác nhận',null);btn(856,419,157,'Thêm vào giỏ',null,'outline');btn(1032,419,174,'Hủy',null,'plain');
btn(680,486,157,'Thêm mới',null,'primary','plus');btn(856,486,157,'Nhập hàng',null,'outline','plus');btn(1032,486,174,'Thêm vào giỏ',null,'off','plus');
btn(680,553,157,'Tìm kiếm',null,'primary','search');btn(856,553,157,'Chỉnh sửa',null,'primary','edit');btn(1032,553,174,'Mở giỏ hàng',null,'primary','cart');
line(70,647,1140);
label(70,693,517,'Biểu mẫu',20,600,dark);
field(70,756,466,'Tên sản phẩm','Đất Akadama hạt trung');
field(70,856,466,'Nhóm hàng','Đất trồng',{end:'down'});
field(70,956,466,'Tìm sản phẩm','Nhập mã hoặc tên',{hint:true});
label(680,693,520,'Trạng thái',20,600,dark);
badge(680,755,105,'Đang bán');badge(799,755,105,'Hết hàng','neutral');badge(918,755,105,'Quá hạn','warn');
check(680,829,185,'Dùng chung',true);check(890,829,177,'Tiền mặt',true,true);toggle(1147,829,true);
alertBox(680,895,530,'Đã lưu thay đổi.');alertBox(680,972,530,'Mã sản phẩm đã tồn tại.',true);
screen('identity','Nhận diện và biểu tượng','BonsaiCare');
label(70,57,863,'Nhận diện và biểu tượng',30,600,dark);link(911,66,299,'Trở về mục lục','guide','right');
line(70,133,1140);brand(70,194);illustration(70,300,560);
label(716,198,480,'Biểu tượng chức năng',20,600,dark);
Object.keys(icons).forEach((n,i)=>icon(716+(i%6)*84,279+Math.floor(i/6)*75,n,green,28));
footer();
screen('states','Trạng thái và lỗi','BonsaiCare');
brand(70,42,'home');link(865,53,345,'Trở về mục lục','guide','right');line(70,115,1140);
label(70,157,850,'Trạng thái và lỗi',34,600,dark);
label(70,221,1080,'Chọn một tình huống để xem phản hồi trên giao diện.',16,400,muted);
const cases=[
 ['Đăng ký và đăng nhập',[['Tên đăng nhập đã được sử dụng','registerError'],['Đăng nhập không thành công','loginError'],['Tài khoản bị vô hiệu hóa','disabled'],['Phiên đã hết hạn','expired']]],
 ['Quản lý cửa hàng',[['Trùng mã sản phẩm','skuError'],['Số lượng nhập không hợp lệ','stockInvalid'],['Sai thời hạn voucher','dateError'],['Ngừng kinh doanh','stopDialog']]],
 ['Giỏ hàng và thanh toán',[['Sản phẩm thay đổi giá','priceChange'],['Không đủ hàng trong kho','stockError'],['Số điện thoại chưa đúng','deliveryError'],['Thanh toán thất bại','retry']]],
 ['Thông báo hệ thống',[['Không có quyền truy cập','error403'],['Không tìm thấy nội dung','error404'],['Không thể tải trang','error500'],['Không có kết quả tìm kiếm','none']]]
];
cases.forEach((v,i)=>{
 const x=i%2?670:70,y=i>1?564:300;
 label(x,y,527,v[0],20,600,dark);
 v[1].forEach((option,j)=>{
  const top=y+50+45*j;
  group('Xem / '+option[0],x,top,526,45,()=>{
   line(x,top,526);label(x,top+12,471,option[0],15,500,text);icon(x+494,top+14,'go',green,17)
  },option[1])
 })
});
sections.unshift(sections.pop());
const overview=sections[0].pages;
pages.splice(pages.length-overview.length,overview.length);
pages.unshift(...overview);
sections.forEach((s,i)=>s.pages.forEach((page,j)=>page.number=('0'+i).slice(-2)+'.'+('0'+(j+1)).slice(-2)));

// Local Figma renderer. No network, external libraries or user input needed.
function rgb(hex){return {r:parseInt(hex.slice(1,3),16)/255,g:parseInt(hex.slice(3,5),16)/255,b:parseInt(hex.slice(5),16)/255}}
function paint(hex){return [{type:'SOLID',color:rgb(hex)}]}
async function buildFigma(){
 const page=figma.currentPage,previous=page.findChildren(n=>n.getPluginData('bonsai')==='desktop');
 if(previous.length){
  figma.viewport.scrollAndZoomIntoView([previous[0]]);
  figma.closePlugin('Trang này đã có bản thiết kế BonsaiCare.');return
 }
 const fonts={},frames={},masters={},links=[],styles={},styleAssignments=[],key='desktop';
 const weights={400:'Regular',500:'Medium',600:'Semi Bold',700:'Bold'};
 for(const w of Object.keys(weights)){
  let font={family:'Inter',style:weights[w]};
  try{await figma.loadFontAsync(font)}catch(e){font.style=w==='600'?'SemiBold':'Regular';await figma.loadFontAsync(font)}
  fonts[w]=font
 }
 let origin=0;
 for(let node of page.children)origin=Math.max(origin,node.x+node.width+600);
 const emptyPage=page.children.length===0;
 const paints=await figma.getLocalPaintStylesAsync();
 for(const pair of palette){
  const name='BonsaiCare / '+pair[1],old=paints.find(st=>st.name===name);
  const st=old||figma.createPaintStyle();
  if(!old){st.name=name;st.paints=paint(pair[0])}
  styles[pair[0]]=st.id
 }
 function fill(node,c){
  node.fills=paint(c);
  if(styles[c]&&c!==white)styleAssignments.push([node,styles[c]])
 }
 const regions=[];
 let y=0;
 const columns=4,pitch=1408,width=columns*pitch+40;
 for(let i=0;i<sections.length;i++){
  const s=sections[i],sec=figma.createSection();
  sec.name=s.name;sec.fills=paint('#343B36');sec.setPluginData('bonsai',key);
  let rows=0,positions=[];
  for(let j=0;j<s.pages.length;j+=columns){
   const chunk=s.pages.slice(j,j+columns);
   for(let k=0;k<chunk.length;k++)positions.push([84+pitch*k,112+rows]);
   rows+=Math.max(...chunk.map(f=>f.h))+158
  }
  const height=rows+58;
  sec.resizeWithoutConstraints(Math.min(columns,s.pages.length)*pitch+40,height);
  if(i===1)y=regions[0].height+230;
  if(i>1&&i%2===1)y+=Math.max(regions[i-1].height,regions[i-2].height)+230;
  sec.x=origin+((i>0&&i%2===0)?width+230:0);sec.y=y;
  regions.push(sec);
  s.pages.forEach((scene,j)=>{
   const f=figma.createFrame();sec.appendChild(f);
   f.name=scene.number+'   '+scene.name+'    ·    '+scene.route;
   f.resize(scene.w,scene.h);f.x=positions[j][0];f.y=positions[j][1];f.fills=paint(white);
   f.setPluginData('screen',scene.id);
   f.layoutGrids=[{pattern:'COLUMNS',alignment:'STRETCH',gutterSize:24,count:12,offset:70,visible:false,color:{r:0.39,g:0.7,b:0.49,a:0.12}}];
   frames[scene.id]=f
  })
 }
 function position(node,container,a,ox,oy){
  container.appendChild(node);
  node.name=a.n;node.x=a.x-ox;node.y=a.y-oy;
  if(a.to&&frames[a.to])links.push([node,a.to])
 }
 function box(n,a){
  n.resize(a.w,a.h);fill(n,a.c);n.cornerRadius=a.r;
  if(a.outline){n.strokes=paint(a.outline);n.strokeAlign='INSIDE'}
  if(a.opacity!==1)n.opacity=a.opacity
 }
 const svgCache={};
 function draw(a,parent,ox,oy,library){
  let n,token=a.key||a.button||a.input;
  if(a.k==='rect'){
   n=figma.createRectangle();box(n,a);
  }else if(a.k==='text'){
   n=figma.createText();n.fontName=fonts[a.weight];n.fontSize=a.size;n.characters=a.str;n.lineHeight={unit:'PIXELS',value:a.lh};
   fill(n,a.c);
   if(!a.str.includes('\n')&&n.width>a.w+.1)n.fontSize=Math.max(11,Math.floor(a.size*a.w/n.width*10)/10);
   n.resize(a.w,a.h);n.textAutoResize='HEIGHT';n.textAlignHorizontal=a.align.toUpperCase()
  }else if(a.k==='svg'){
   let svgKey=a.art+'|'+a.w+'|'+a.h;
   if(svgCache[svgKey])n=svgCache[svgKey].clone();
   else{
    n=figma.createNodeFromSvg(a.art);
    n.rescale(a.w/n.width);n.clipsContent=false;svgCache[svgKey]=n
   }
  }else if(token&&masters[token]){
   n=masters[token].createInstance();
   if(a.key==='Tùng')n.rescale(a.w/n.width);
   else n.resize(a.w,a.h);
   if(a.button||a.input){
    const txt=n.findOne(x=>x.type==='TEXT'),spec=a.items.find(x=>x.k==='text');
    txt.characters=spec.str;
    if(a.input)txt.fills=paint(spec.c)
   }
  }else{
   const master=library&&token;
   n=master?figma.createComponent():figma.createFrame();
   n.resize(a.w,a.h);n.fills=[];n.clipsContent=false;
   if(master)masters[token]=n;
   if(master&&(a.button||a.input)){
    box(n,a.items[0]);n.layoutMode='HORIZONTAL';n.primaryAxisSizingMode='FIXED';n.counterAxisSizingMode='FIXED';
    n.primaryAxisAlignItems=a.button?'CENTER':'MIN';n.counterAxisAlignItems='CENTER';n.itemSpacing=8;
    n.paddingLeft=a.input?13:5;n.paddingRight=a.input?13:5;
    let contents=a.items.slice(1);if(a.input)contents=contents.reverse();
    for(const b of contents){
     let child=draw(b,n,a.x,a.y,false);
     if(b.k==='text'){child.textAutoResize='WIDTH_AND_HEIGHT';if(a.input)child.layoutGrow=1}
    }
    n.resize(a.w,a.h)
   }else{
    for(let b of a.items)draw(b,n,a.x,a.y,library)
   }
  }
  position(n,parent,a,ox,oy);
  if(n.type==='COMPONENT')n.name='BonsaiCare / '+token;
  return n
 }
 const orderForDrawing=[pages[2],pages[1],pages[0]].concat(pages.slice(3));
 for(let i=0;i<orderForDrawing.length;i++){
  const f=orderForDrawing[i];for(const el of f.items)draw(el,frames[f.id],0,0,i<2);
  if(i===2)figma.viewport.scrollAndZoomIntoView([frames.guide])
 }
 let missed=0;
 for(let i=0;i<links.length;i+=100){
  await Promise.all(links.slice(i,i+100).map(async pair=>{
   let action={type:'NODE',destinationId:frames[pair[1]].id,navigation:'NAVIGATE',transition:null,resetScrollPosition:true};
   try{await pair[0].setReactionsAsync([{trigger:{type:'ON_CLICK'},actions:[action]}])}
   catch(e){try{await pair[0].setReactionsAsync([{trigger:{type:'ON_CLICK'},action:action}])}catch(e2){missed++}}
  }))
 }
 for(let i=0;i<styleAssignments.length;i+=100){
  await Promise.all(styleAssignments.slice(i,i+100).map(async pair=>{try{await pair[0].setFillStyleIdAsync(pair[1])}catch(e){console.warn(e)}}))
 }
 if(emptyPage){
  page.name='BonsaiCare · Desktop';
  try{page.flowStartingPoints=['guide','home','catalog','counter','products','hub'].map(k=>({nodeId:frames[k].id,name:frames[k].name.split('    ·')[0]}))}catch(e){console.warn(e)}
 }
 page.selection=[frames.guide];
 figma.viewport.scrollAndZoomIntoView([frames.guide]);
 figma.closePlugin('BonsaiCare • '+pages.length+' khung • '+(links.length-missed)+' liên kết • '+Object.keys(masters).length+' thành phần')
}
if(typeof figma!=='undefined'){
 buildFigma().catch(e=>{console.error(e);figma.closePlugin('BonsaiCare • '+String(e.message||e).slice(0,190))})
}

