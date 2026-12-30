(function(){
'use strict';
var A=window.Android||null;
var $=function(s){return document.querySelector(s)};
var view=$('#view'),title=$('#title'),backBtn=$('#backBtn');
var store={get:function(k,d){try{var v=localStorage.getItem('sj_'+k);return v===null?d:JSON.parse(v)}catch(e){return d}},set:function(k,v){localStorage.setItem('sj_'+k,JSON.stringify(v))}};

/* ---------- Locations ---------- */
var CITIES=[["القاهرة",30.0444,31.2357],["الجيزة",30.0131,31.2089],["الإسكندرية",31.2001,29.9187],["المنصورة",31.0409,31.3785],["طنطا",30.7865,31.0004],["الإسماعيلية",30.5965,32.2715],["بورسعيد",31.2653,32.3019],["السويس",29.9668,32.5498],["الفيوم",29.3084,30.8428],["بني سويف",29.0661,31.0994],["المنيا",28.1099,30.7503],["أسيوط",27.1809,31.1837],["سوهاج",26.5591,31.6948],["قنا",26.1551,32.7160],["الأقصر",25.6872,32.6396],["أسوان",24.0889,32.8998],["الغردقة",27.2579,33.8116],["شرم الشيخ",27.9158,34.3300],["مكة المكرمة",21.3891,39.8579],["المدينة المنورة",24.5247,39.5692],["الرياض",24.7136,46.6753],["دبي",25.2048,55.2708],["الكويت",29.3759,47.9774],["عمّان",31.9454,35.9284],["بيروت",33.8938,35.5018],["الخرطوم",15.5007,32.5599],["طرابلس",32.8872,13.1913],["تونس",36.8065,10.1815],["الجزائر",36.7538,3.0588],["الرباط",34.0209,-6.8416],["لندن",51.5072,-0.1276],["باريس",48.8566,2.3522],["نيويورك",40.7128,-74.0060]];
var loc=store.get('loc',{name:"القاهرة",lat:30.0444,lon:31.2357});
var autoLoc=store.get('autoLoc',true);
var lastAuto=store.get('lastAuto',0);
var METHODS={egypt:["الهيئة المصرية العامة للمساحة",19.5,17.5],mwl:["رابطة العالم الإسلامي",18,17],karachi:["جامعة العلوم الإسلامية، كراتشي",18,18],isna:["أمريكا الشمالية (ISNA)",15,15],makkah:["أم القرى (مكة)",18.5,"90"]};
var method=store.get('method','egypt');
var soundMode=store.get('sound','adhan');
var NAMES={fajr:"الفجر",sunrise:"الشروق",dhuhr:"الظهر",asr:"العصر",maghrib:"المغرب",isha:"العشاء"};
var PCOL={fajr:'#22335C',sunrise:'#22335C',dhuhr:'#3E8EDE',asr:'#C9A227',maghrib:'#9B2C2C',isha:'#2A2450'};
var PINK={fajr:'#8CA9E2',sunrise:'#8CA9E2',dhuhr:'#74B9F6',asr:'#E6C57E',maghrib:'#E68A8A',isha:'#A796E8'};
var DOW=['الأحد','الاثنين','الثلاثاء','الأربعاء','الخميس','الجمعة','السبت'];
var GMO=['يناير','فبراير','مارس','أبريل','مايو','يونيو','يوليو','أغسطس','سبتمبر','أكتوبر','نوفمبر','ديسمبر'];
function rgba(hex,a){var n=parseInt(hex.slice(1),16);return 'rgba('+(n>>16&255)+','+(n>>8&255)+','+(n&255)+','+a+')'}
function sameDay(a,b){return a.getFullYear()===b.getFullYear()&&a.getMonth()===b.getMonth()&&a.getDate()===b.getDate()}
function dateLine(n){return DOW[n.getDay()]+' · '+AR_DIG(n.getDate())+' '+GMO[n.getMonth()]+' '+AR_DIG(n.getFullYear())}
var appName=store.get('name','huda');
document.title=appName;
var prevColor=store.get('prevColor','#8fe3ff');
function dedName(){var d=store.get('ded',null);return d===null?'هدى غريب':(d||'')}

/* ---------- Khatma ---------- */
var PAGES=604;
var kht=store.get('kht',null);
function khtSave(){store.set('kht',kht)}
function khtToday(){var n=new Date();return n.getFullYear()+'-'+pad(n.getMonth()+1)+'-'+pad(n.getDate())}
function khtDay(){if(!kht||!kht.start)return 1;var p=kht.start.split('-'),t0=new Date(+p[0],+p[1]-1,+p[2]),n=new Date(),t1=new Date(n.getFullYear(),n.getMonth(),n.getDate());return Math.max(1,Math.floor((t1-t0)/864e5)+1)}
function khtPer(){return Math.max(1,Math.ceil(PAGES/Math.max(1,(kht&&kht.days)||30)))}
function khtExp(){return Math.min(PAGES,khtDay()*khtPer())}
function khtWard(){if(!kht)return 0;return Math.max(0,Math.min(khtPer(),khtExp()-(kht.done||0)))}
if(!kht){kht={days:30,start:khtToday(),done:0,last:0};khtSave()}

/* ---------- Dua of the day (text from Hisn al-Muslim, unchanged) ---------- */
var DUAP=[[34,0],[34,1],[35,0],[35,1],[35,2],[35,3],[41,0],[41,1],[43,0],[44,0],[49,0],[51,0],[53,0],[55,0],[55,1],[55,2],[55,3],[57,0],[60,0],[92,0],[106,0],[122,0],[123,0],[129,0],[129,1],[129,2],[129,3],[129,4],[129,5],[130,0],[130,1],[130,2],[130,3],[130,4],[130,5],[130,6],[130,7],[130,8],[130,9],[130,10],[130,11],[132,0]];
function duaToday(){var n=Math.floor((new Date()-new Date(new Date().getFullYear(),0,0))/864e5),x=DUAP[n%DUAP.length],c=window.ADHKAR[x[0]],z=c[1][x[1]];return{t:z[0],src:c[0]}}

/* ---------- Thawab ---------- */
var thaw=store.get('thaw',0);

/* ---------- Prayer time math (praytimes.org algorithm) ---------- */
var D2R=Math.PI/180,R2D=180/Math.PI;
function sin(d){return Math.sin(d*D2R)}function cos(d){return Math.cos(d*D2R)}function tan(d){return Math.tan(d*D2R)}
function asin(x){return Math.asin(x)*R2D}function acos(x){return Math.acos(x)*R2D}function atan2(y,x){return Math.atan2(y,x)*R2D}
function acot(x){return Math.atan(1/x)*R2D}
function fixa(a){a=a%360;return a<0?a+360:a}function fixh(a){a=a%24;return a<0?a+24:a}
function julian(y,m,d){if(m<=2){y-=1;m+=12}var A=Math.floor(y/100),B=2-A+Math.floor(A/4);return Math.floor(365.25*(y+4716))+Math.floor(30.6001*(m+1))+d+B-1524.5}
function sunPos(jd){var D=jd-2451545.0,g=fixa(357.529+0.98560028*D),q=fixa(280.459+0.98564736*D),L=fixa(q+1.915*sin(g)+0.020*sin(2*g)),e=23.439-0.00000036*D,RA=atan2(cos(e)*sin(L),cos(L))/15;RA=fixh(RA);return{decl:asin(sin(e)*sin(L)),eqt:q/15-RA}}
function computeDay(date,lat,lon,mk){
  var m=METHODS[mk]||METHODS.egypt,tz=-date.getTimezoneOffset()/60;
  var jd=julian(date.getFullYear(),date.getMonth()+1,date.getDate())-lon/(15*24);
  function mid(t){return fixh(12-sunPos(jd+t).eqt)}
  function ang(a,t,ccw){var d=sunPos(jd+t).decl,n=mid(t),v=acos((-sin(a)-sin(d)*sin(lat))/(cos(d)*cos(lat)))/15;return n+(ccw?-v:v)}
  function asr(t){var d=sunPos(jd+t).decl,a=-acot(1+tan(Math.abs(lat-d)));return ang(a,t,false)}
  var t={fajr:5/24,sunrise:6/24,dhuhr:.5,asr:13/24,maghrib:18/24,isha:18/24},r={};
  for(var i=0;i<2;i++){
    r.fajr=ang(m[1],t.fajr,true);r.sunrise=ang(0.833,t.sunrise,true);r.dhuhr=mid(t.dhuhr);r.asr=asr(t.asr);r.maghrib=ang(0.833,t.maghrib,false);
    r.isha=(m[2]==="90")?r.maghrib+1.5:ang(m[2],t.isha,false);
    for(var k in r)t[k]=r[k]/24;
  }
  var out={};
  for(var k2 in r){var h=r[k2]+tz-lon/15;if(k2==='dhuhr')h+=1/60;out[k2]=h}
  var res={};
  for(var k3 in out){var h2=out[k3];var dt=new Date(date.getFullYear(),date.getMonth(),date.getDate(),0,0,0,0);dt=new Date(dt.getTime()+Math.round(fixh(h2)*3600000));res[k3]=dt}
  return res;
}
function qiblaBearing(lat,lon){var a=21.4225,b=39.8262,dl=(b-lon)*D2R,p1=lat*D2R,p2=a*D2R;return (Math.atan2(Math.sin(dl),Math.cos(p1)*Math.tan(p2)-Math.sin(p1)*Math.cos(dl))*R2D+360)%360}
function pad(n){return (n<10?'0':'')+n}
var h12=store.get('h12',false);
function fmt(d){if(!h12)return pad(d.getHours())+':'+pad(d.getMinutes());var h=d.getHours(),s=h>=12?'م':'ص';return (h%12||12)+':'+pad(d.getMinutes())+' '+s}
var remCfg=store.get('rem',{on:false,every:120,from:8,to:22});if(!remCfg.mode){remCfg.mode='fixed';if(remCfg.every<=12)remCfg.every=remCfg.every*60}if(!remCfg.n)remCfg.n=10;
var adhCfg=store.get('adh',{on:true,m:20,e:20});if(adhCfg.m===undefined)adhCfg.m=20;if(adhCfg.e===undefined)adhCfg.e=20;
var customName=store.get('customName','');
var adhanSound=store.get('asound','adhan');
var duaCfg=store.get('dua',{on:true,name:''});
var preCfg=store.get('pre',{on:false,m:{fajr:15,dhuhr:0,asr:0,maghrib:15,isha:0}});
if(!preCfg.m)preCfg.m={fajr:15,dhuhr:0,asr:0,maghrib:15,isha:0};
var suhCfg=store.get('suh',{on:false,h:3,mi:30});
var imsCfg=store.get('ims',{on:false,off:10,pre:0});if(imsCfg.pre===undefined)imsCfg.pre=0;
var fastCfg=store.get('fast',{on:false,h:20,mi:0,white:true,mon:true,thu:true});
var friCfg=store.get('fri',{on:false,h:9,mi:0});
var travelCfg=store.get('travel',{on:false,km:50});if(travelCfg.km===undefined)travelCfg.km=50;
var ADHAN_SOUNDS=[['adhan','أذان الحرم المكي'],['adhan_orig','الأذان الأصلي (أول نسخة)'],['adhan_eg','أذان مصري'],['adhan_sy','أذان شامي (صباح فخري)']];
var PRAYERS5=[['fajr','الفجر'],['dhuhr','الظهر'],['asr','العصر'],['maghrib','المغرب'],['isha','العشاء']];
var POOL=null;
function pool(){if(POOL)return POOL;POOL=[];window.ADHKAR.forEach(function(c){if(/^فضل التسبيح|^الاستغفار|^فضل الصلاة على النبي/.test(c[0].trim()))c[1].forEach(function(z){if(z[0].length<300)POOL.push(z[0])})});return POOL}
var radioSel=0;
var UPD=null;
function updLine(){
  if(!UPD)return 'اضغط تشوف لو فيه إصدار أحدث.';
  var v=UPD.version?AR_DIG(UPD.version):'';
  if(UPD.state==='new')return 'فيه إصدار أحدث: '+v+'.';
  if(UPD.state==='current')return 'إنت على آخر إصدار'+(v?' ('+v+')':'')+'.';
  if(UPD.state==='error'){
    var r=UPD.reason||'net';
    if(r==='http')return 'خدمة التحديث مش بترد دلوقتي. جرّب تاني بعد شوية.';
    if(r==='noasset')return 'الإصدار الجديد مش فيه ملف تنزيل. قوللي وأنا أراجعه.';
    if(r==='noversion')return 'نص الإصدار على جيتهاب مفيهوش سطر versionCode، فمش قادر أقرر لو فيه تحديث. محتاج يتصلح في النص المنشور.';
    return 'مفيش نت دلوقتي. اتأكد من الاتصال وجرّب تاني.';
  }
  if(UPD.state==='perm')return 'فعّل «السماح من هذا المصدر» من الشاشة اللي فتحت، وارجع للتطبيق — هيكمّل التركيب لوحده.';
  if(UPD.state==='ready')return 'الملف نزل. سيبه يتركب فوق النسخة الحالية.';
  if(UPD.state==='downloading')return 'بنزّل التحديث... استنى شوية.';
  if(UPD.state==='fail')return 'التنزيل ما كملش. اتأكد من النت وجرّب تاني.';
  if(UPD.state==='busy')return 'فيه تنزيل شغال بالفعل. استنى لحد ما يخلص.';
  if(UPD.state==='permfail')return 'مقدرتش أفتح شاشة السماح على الموبايل ده. افتح إعدادات الموبايل ← التطبيقات ← huda ← «تثبيت تطبيقات غير معروفة» وفعّلها، وبعدين اضغط «نزّل التحديث» تاني.';
  if(UPD.state==='resume')return 'السماح اتفعّل. بنكمّل التركيب...';
  if(UPD.state==='badpkg')return 'الملف اللي نزّل مش للتطبيق ده. اتمسح ومش هيتثبت.';
  if(UPD.state==='badsig')return 'الملف اللي نزّل مش من نفس الناشر. اتمسح ومش هيتثبت.';
  if(UPD.state==='oldver')return 'الملف اللي نزّل أقدم من النسخة اللي عندك. اتمسح.';
  if(UPD.state==='badhash')return 'الملف نزل ناقص أو مش مطابق للنسخة الأصلية. اتمسح. جرّب تنزّله تاني.';
  return '';
}
function exportPayload(){
  var SK=['adh','asound','astream','autoLoc','customName','ded','dua','h12','ims','loc','method','name','placeSet','pre','prevColor','rem','sound','suh','wg','radio'];
  var DK=['kht','qfs','qlast','tasbih','thaw','lastAuto'];
  var o={settings:{},data:{}};
  function put(bag,k){var v=store.get(k,null);if(v===null)return;if(typeof v==='object')v=JSON.stringify(v);bag[k]=v}
  SK.forEach(function(k){put(o.settings,k)});
  DK.forEach(function(k){put(o.data,k)});
  return JSON.stringify(o);
}
window.onExport=function(o){
  var m=document.getElementById('expmsg');
  o=o||{};
  if(o.state==='working'){if(m)m.textContent='بنجهّز الملف...';return}
  if(o.state==='cancel'){if(m)m.textContent='اتلغى التصدير، مفيش حاجة اتحفظت.';return}
  if(o.state==='ok'){
    if(m)m.innerHTML='تم. الملف فيه التطبيق نفسه وإعداداتك واللي عملته. اتصدّر '+AR_DIG(o.applied)+' حقل، واترفض '+AR_DIG(o.refused)+' حقل مش في القائمة.<br><b style="color:var(--gold)">الملف غير مشفّر. احفظه في مكان آمن.</b>';
    return;
  }
  if(m)m.textContent='مقدرتش أكمّل التصدير. جرّب تاني.';
};
function cmpVer(a,b){var x=String(a||'').split(/[^0-9]+/),y=String(b||'').split(/[^0-9]+/);var n=Math.max(x.length,y.length);for(var i=0;i<n;i++){var p=x[i]?parseInt(x[i],10):0,q=y[i]?parseInt(y[i],10):0;if(p!==q)return p>q?1:-1}return 0}
function ensureUpdCard(){
  var slot=document.getElementById('updslot');if(!slot)return null;
  var d=document.getElementById('updwrap');if(d)return d;
  d=document.createElement('div');d.id='updwrap';
  d.innerHTML='<div class="card" style="margin:10px 12px 0;border:1px solid var(--gold)">'
   +'<b id="updt" style="color:var(--gold)"></b>'
   +'<div class="mut" id="upds2"></div>'
   +'<div style="display:flex;gap:8px;margin-top:10px">'
   +'<button class="btn alt" id="updlater" style="flex:1">لاحقًا</button>'
   +'<button class="btn" id="updnow" style="flex:2">تحديث</button></div></div>';
  slot.appendChild(d);
  document.getElementById('updlater').onclick=function(){store.set('updLater',UPD&&UPD.version?UPD.version:'');d.remove()};
  document.getElementById('updnow').onclick=function(){try{if(A&&A.installUpdate)A.installUpdate()}catch(e){}};
  return d;
}
window.onUpdate=function(o){
  UPD=o||null;
  var s=document.getElementById('upds');if(s)s.textContent=updLine();
  var m=document.getElementById('updm');if(m)m.textContent=updLine();
  try{
    var d=document.getElementById('updwrap');
    var show=o&&(o.state==='new'||o.state==='downloading'||o.state==='perm'||o.state==='resume'||o.state==='ready'||o.state==='busy'||o.state==='fail'||o.state==='badhash'||o.state==='badpkg'||o.state==='badsig'||o.state==='oldver'||o.state==='permfail');
    if(!show){if(d)d.remove();return}
    if(o.state==='new'){
      var dis=store.get('updLater','')||'';
      // "later" hides this version only; a newer one has to come back
      if(dis&&cmpVer(o.version,dis)<=0){if(d)d.remove();return}
    }
    d=ensureUpdCard();if(!d)return;
    document.getElementById('updt').textContent='فيه تحديث جديد'+(o.version?' — نسخة '+o.version:'');
    document.getElementById('upds2').textContent=updLine();
    var nb=document.getElementById('updnow');
    if(nb)nb.textContent=(o.state==='new'?'تحديث':'حاول تاني');
  }catch(e){}
};
var AR_DIG=function(s){return String(s).replace(/\d/g,function(d){return '٠١٢٣٤٥٦٧٨٩'[d]})};

/* ---------- Widget ---------- */
var wg=Object.assign({},window.WG.DEFAULT,store.get('wg',{}));
var wgT=null;
function widgetSave(){
  if(!A||!A.saveWidget)return;
  clearTimeout(wgT);
  wgT=setTimeout(function(){
    try{
      var cv=document.createElement('canvas');window.WG.draw(cv,wg);
      var png=cv.toDataURL('image/png').split(',')[1];
      var c2=document.createElement('canvas');window.WG.draw(c2,wg,900,560);var pngL=c2.toDataURL('image/png').split(',')[1];
      var c3=document.createElement('canvas');window.WG.draw(c3,wg,420,200);var pngT=c3.toDataURL('image/png').split(',')[1];
      var list=[],now=new Date();
      for(var i=-1;i<60;i++){var d=new Date(now.getFullYear(),now.getMonth(),now.getDate()+i,12,0,0),t=computeDay(d,loc.lat,loc.lon,method);
        ['fajr','dhuhr','asr','maghrib','isha'].forEach(function(k){list.push({n:NAMES[k],t:t[k].getTime()})})}
      var st={font:wg.font,text:wg.text,accent:wg.accent,h24:!h12,hadj:wg.hadj||0,prev:prevColor};
      A.saveWidget(JSON.stringify(st),png,pngL,pngT,JSON.stringify(list),loc.name,String(loc.lat),String(loc.lon));
    }catch(e){}
  },400);
}
function mountWidget(box){
  var G=window.WG;
  var h='<div class="card"><b style="color:var(--gold)">الويدجت (الشاشة الرئيسية)</b><div class="mut" style="margin:4px 0 8px">أضفه من الهاتف: اضغط مطولًا على مساحة فارغة في الشاشة الرئيسية، ثم الويدجت، ثم «huda». يعرض الساعة والطقس والوقت المتبقي للأذان، والأذان اللي فات، والأذان القادم.</div>';
  h+='<div class="wp" id="wp"><canvas id="wc"></canvas><div class="ov" id="wo"><div class="r r1"><div id="p1" style="font-weight:bold">١٠:٣٠</div><div id="p2" style="text-align:right">'+esc(loc.name)+'<br>١٦° غائم جزئيًا</div></div><div class="r r2"><div id="p3">المتبقي على أذان الظهر</div><div id="p4" style="font-weight:bold">1:12:00</div></div><div class="r r3"><div class="bar" id="p5"><i style="width:83%"></i></div><div class="nl" id="p7">القادمة: الظهر ١١:٤٢</div><div class="nl" id="p6">الأذان اللي فات: الفجر ٥:١٠</div></div></div></div>';
  h+='<label>الألوان الجاهزة</label><div>';
  G.THEMES.forEach(function(t,i){h+='<span class="sw'+(wg.t===i?' on':'')+'" data-i="'+i+'" style="background:linear-gradient(135deg,'+t[1]+' 50%,'+t[3]+' 50%)"></span>'});
  h+='</div><div class="cl"><label>الخلفية 1</label><input type="color" id="c1" value="'+wg.bg1+'"><label>الخلفية 2</label><input type="color" id="c2" value="'+wg.bg2+'"></div><div class="cl"><label>لون الزخرفة</label><input type="color" id="c3" value="'+wg.accent+'"><label>لون الكتابة</label><input type="color" id="c4" value="'+wg.text+'"></div>';
  h+='<label>الزخرفة</label><div class="chips" id="pc">';
  G.PATTERNS.forEach(function(p){h+='<button class="chip'+(wg.pattern===p[0]?' on':'')+'" data-p="'+p[0]+'">'+p[1]+'</button>'});
  h+='</div><label>قوة الزخرفة</label><select id="pa"><option value="0.09"'+(wg.alpha===0.09?' selected':'')+'>خفيفة</option><option value="0.16"'+(wg.alpha===0.16?' selected':'')+'>متوسطة</option><option value="0.28"'+(wg.alpha===0.28?' selected':'')+'>قوية</option></select>';
  h+='<label>تعديل التاريخ الهجري (حسب رؤية الهلال في بلدك)</label><select id="ha">';[-2,-1,0,1,2].forEach(function(v){h+='<option value="'+v+'"'+((wg.hadj||0)===v?' selected':'')+'>'+(v===0?'بدون تعديل':(v>0?'+':'')+AR_DIG(v)+' يوم')+'</option>'});h+='</select><div class="mut">التاريخ الهجري محسوب بتقويم أم القرى وقد يختلف يومًا عن دار الإفتاء. الويدجتات الصغيرة (هجري / ميلادي / الاثنان) وويدجت 4×3 تظهر في قائمة الويدجت بالهاتف بنفس الألوان والخط.</div>';
  h+='<label>الخط</label><div class="chips" id="fc">';
  G.FONTS.forEach(function(f){h+='<button class="chip'+(wg.font===f[0]?' on':'')+'" data-f="'+f[0]+'" style="font-family:'+G.CSSFONT[f[0]]+';font-size:17px">'+f[1]+'</button>'});
  h+='</div><div class="mut" style="margin-top:8px;line-height:1.8">الطقس من خدمة Open-Meteo المجانية (بدون مفتاح)، ويحتاج إنترنت. عند انقطاعه يظهر آخر قياس محفوظ. الزخارف مرسومة داخل التطبيق بأشكال هندسية، بلا صور مأخوذة من مصادر أخرى.</div></div>';
  box.innerHTML=h;
  function paint(){
    var cv=$('#wc');window.WG.draw(cv,wg);
    var o=$('#wo');o.style.color=wg.text;o.style.fontFamily=G.CSSFONT[wg.font];
    $('#p3').style.color=wg.accent;$('#p5').style.background=wg.text+'44';$('#p5').firstChild.style.background=wg.accent;$('#p6').style.color='#9cc2ff';
    $('#p1').textContent=h12?'١٠:٣٠ ص':'١٠:٣٠';
    var k=Math.min(1.4,$('#wp').clientWidth/360);
    [['p1',24],['p2',12],['p3',12],['p4',30],['p6',12],['p7',12]].forEach(function(x){$('#'+x[0]).style.fontSize=(x[1]*k)+'px'});
    var nl=$('#wo').querySelectorAll('.nl');for(var q=0;q<nl.length;q++)nl[q].style.fontSize=(11*k)+'px';
  }
  function save(){store.set('wg',wg);paint();widgetSave()}
  paint();
  $('#ha').onchange=function(){wg.hadj=+this.value;store.set('wg',wg);widgetSave()};
  box.querySelectorAll('.sw').forEach(function(s){s.onclick=function(){var t=G.THEMES[+s.dataset.i];wg.t=+s.dataset.i;wg.bg1=t[1];wg.bg2=t[2];wg.accent=t[3];wg.text=t[4];store.set('wg',wg);mountWidget(box);widgetSave()}});
  [['c1','bg1'],['c2','bg2'],['c3','accent'],['c4','text']].forEach(function(x){$('#'+x[0]).oninput=function(){wg[x[1]]=this.value;save()}});
  $('#pc').onclick=function(e){var p=e.target.dataset.p;if(!p)return;wg.pattern=p;store.set('wg',wg);mountWidget(box);widgetSave()};
  $('#fc').onclick=function(e){var f=e.target.dataset.f;if(!f)return;wg.font=f;store.set('wg',wg);mountWidget(box);widgetSave()};
  $('#pa').onchange=function(){wg.alpha=+this.value;save()};
}

/* ---------- Scheduling ---------- */
function pushStream(){if(!A)return;
  if(A.setAdhanStream)A.setAdhanStream(store.get('astream','media'));
  if(A.setAdhanSound)A.setAdhanSound(adhanSound);
  if(A.setDuaOn)A.setDuaOn(!!duaCfg.on);
  if(A.setTravel)A.setTravel(!!travelCfg.on,+travelCfg.km||50);}
function scheduleAll(){pushStream();
  if(!A||!A.schedulePrayers)return;
  var list=[],now=new Date();
  for(var i=0;i<14;i++){
    var d=new Date(now.getFullYear(),now.getMonth(),now.getDate()+i,12,0,0);
    var t=computeDay(d,loc.lat,loc.lon,method);
    ['fajr','dhuhr','asr','maghrib','isha'].forEach(function(k){list.push({n:NAMES[k],t:t[k].getTime()})});
  }
  if(adhCfg.on){for(var j=0;j<14;j++){var d2=new Date(now.getFullYear(),now.getMonth(),now.getDate()+j,12,0,0);var t2=computeDay(d2,loc.lat,loc.lon,method);
    list.push({n:'',t:t2.fajr.getTime()+adhCfg.m*60000,k:'m',soft:true});
    list.push({n:'',t:t2.asr.getTime()+adhCfg.e*60000,k:'e',soft:true});}}
  if(preCfg.on){for(var qi=0;qi<14;qi++){
    var dq=new Date(now.getFullYear(),now.getMonth(),now.getDate()+qi,12,0,0);
    var tq=computeDay(dq,loc.lat,loc.lon,method);
    PRAYERS5.forEach(function(kk){var mm=+(preCfg.m[kk[0]]||0);if(mm>0)list.push({n:NAMES[kk[0]],t:tq[kk[0]].getTime()-mm*60000,pre:mm})});
  }}
  if(suhCfg.on){ramadanDays().forEach(function(rd){
    var tt=new Date(rd.d.getFullYear(),rd.d.getMonth(),rd.d.getDate(),suhCfg.h,suhCfg.mi,0);
    list.push({n:'السحور',t:tt.getTime(),suh:true,x:'وقت السحور · الفجر '+fmt(computeDay(rd.d,loc.lat,loc.lon,method).fajr)});
  })}
  if(imsCfg.on&&imsCfg.pre>0){ramadanDays().filter(function(rd){return rd.d.getTime()-Date.now()<60*864e5}).forEach(function(rd){
    var f=computeDay(rd.d,loc.lat,loc.lon,method);
    var ims=new Date(f.fajr.getTime()-imsCfg.off*60000);
    var at=new Date(ims.getTime()-imsCfg.pre*60000);
    list.push({t:at.getTime(),ti:'الإمساك قرب',tx:'فاضل '+AR_DIG(imsCfg.pre)+' دقيقة للإمساك. الإمساك '+fmt(ims)+' والفجر '+fmt(f.fajr),ch:'pre_v1'});
  })}
  if(fastCfg.on){fastDays(60).forEach(function(fd){
    var tt=new Date(fd.d.getFullYear(),fd.d.getMonth(),fd.d.getDate()-1,+fastCfg.h,+fastCfg.mi,0);
    if(tt.getTime()<=Date.now())return;
    list.push({t:tt.getTime(),ti:'تذكير صيام',tx:'بكرة '+fd.why+' — لو ناوي تصومه.',ch:'dhikr_v1',inexact:true});
  })}
  if(friCfg.on){fridayDays().forEach(function(fd){
    var tt=new Date(fd.getFullYear(),fd.getMonth(),fd.getDate(),+friCfg.h,+friCfg.mi,0);
    list.push({t:tt.getTime(),ti:'صباح الجمعة',tx:'متنساش الصلاة على النبي وتقرأ سورة الكهف.',ch:'dhikr_v1',inexact:true});
  })}
  var rem={on:remCfg.on,mode:remCfg.mode,every:remCfg.every,n:remCfg.n,from:remCfg.from,to:remCfg.to,pool:remCfg.on?pool().map(function(z){return z+' (حصن المسلم)'}):[]};
  A.schedulePrayers(JSON.stringify(list),soundMode,JSON.stringify(rem));
  widgetSave();
}

/* ---------- Navigation ---------- */
var tab='times',stack=[];
var tabs=document.querySelectorAll('#tabs button');
tabs.forEach(function(b){b.onclick=function(){go(b.dataset.t)}});
function go(t){tab=t;stack=[];render()}
function push(name,fn){stack.push({name:name,fn:fn});render()}
window.goBack=function(){if(stack.length){stack.pop();render();return true}return false};
backBtn.onclick=function(){window.goBack()};
$('#setBtn').onclick=function(){push('الإعدادات',settings)};
function render(){
  stopTimers();
  tabs.forEach(function(b){b.classList.toggle('on',b.dataset.t===tab&&!stack.length||(stack.length&&stack[0].tabKeep===b.dataset.t))});
  backBtn.style.visibility=stack.length?'visible':'hidden';
  view.scrollTop=0;
  title.dataset.editable='';
  if(stack.length){var s=stack[stack.length-1];title.className=(s.tabKeep==='quran')?'qf':'';title.textContent=s.name;view.innerHTML='';s.fn(view);return}
  var map={quran:['القرآن الكريم',quran],times:[appName,times],qibla:['اتجاه القبلة',qibla],tasbih:['السبحة',tasbih],adhkar:['الأذكار',adhkar],hadith:['الأربعون النووية',hadith]};
  title.className='';title.textContent=map[tab][0];
  if(tab==='times')title.dataset.editable='1';
  view.innerHTML='';map[tab][1](view);
}
var timers=[];function stopTimers(){timers.forEach(clearInterval);timers=[];window.onHeading=null}
function esc(s){return String(s).replace(/[&<>]/g,function(c){return{'&':'&amp;','<':'&lt;','>':'&gt;'}[c]})}

/* ---------- App name (tap the title) ---------- */
var nameEd=$('#nameEd'),nameIn=$('#nameIn');
function setAppName(n){appName=n;store.set('name',n);document.title=n;if(title.dataset.editable)title.textContent=n;var s=$('#nm');if(s&&s.value!==n)s.value=n}
function openNameEditor(){if(!nameEd)return;nameIn.value=appName;nameEd.classList.add('on');setTimeout(function(){try{nameIn.focus();nameIn.select()}catch(e){}},60)}
function closeNameEditor(){if(nameEd)nameEd.classList.remove('on')}
title.onclick=function(){if(title.dataset.editable==='1')openNameEditor()};
if(nameEd){
  $('#nameSave').onclick=function(){var n=(nameIn.value||'').replace(/\s+/g,' ').trim();if(!n){nameIn.focus();return}setAppName(n);closeNameEditor();render()};
  $('#nameCancel').onclick=closeNameEditor;
  $('#nameReset').onclick=function(){setAppName('huda');nameIn.value=appName;closeNameEditor();render()};
  nameEd.onclick=function(e){if(e.target===nameEd)closeNameEditor()};
  nameIn.onkeydown=function(e){if(e.key==='Enter')$('#nameSave').click()};
}

/* ---------- Times ---------- */
function times(v){
  var now=new Date(),today=computeDay(now,loc.lat,loc.lon,method);
  var order=['fajr','sunrise','dhuhr','asr','maghrib','isha'],next=null,nextT=null;
  for(var i=0;i<order.length;i++){if(order[i]!=='sunrise'&&today[order[i]]>now){next=order[i];nextT=today[order[i]];break}}
  if(!next){var tm=computeDay(new Date(now.getFullYear(),now.getMonth(),now.getDate()+1,12),loc.lat,loc.lon,method);next='fajr';nextT=tm.fajr}
  var ded=dedName();
  var AORDER=['fajr','dhuhr','asr','maghrib','isha'],prev=null,prevT=null;
  AORDER.forEach(function(k){if(today[k]<=now){prev=k;prevT=today[k]}});
  if(!prev){var yD=new Date(now.getFullYear(),now.getMonth(),now.getDate()-1,12);var yT=computeDay(yD,loc.lat,loc.lon,method);prev='isha';prevT=yT.isha}
  var prevToday=sameDay(prevT,now),nxtToday=sameDay(nextT,now);
  var h='';
  h+='<section class="hero">';
  h+='<div class="hdate">'+dateLine(now)+'</div>';
  h+='<h1 class="am hcity">'+esc(loc.name)+'</h1>';
  h+='<div class="hnlab">الصلاة القادمة</div>';
  h+='<div class="hnname am">'+NAMES[next]+'</div>';
  h+='<div class="hcd" id="cd">--:--:--</div>';
  h+='<div class="hntime">'+(nxtToday?'':'بكرة · ')+AR_DIG(fmt(nextT))+'</div>';
  h+='</section>';
  h+='<section class="tl">';
  order.forEach(function(k){
    var passed=today[k]<=now,isCur=(k===prev),isNxt=(k===next&&nxtToday);
    h+='<div class="trow'+(isCur?' cur':'')+(isNxt?' nxt':'')+(passed&&!isCur?' past':'')+'" style="--c:'+PCOL[k]+';--i:'+PINK[k]+';--bgc:'+rgba(PCOL[k],0.17)+'">'
      +'<span class="tdot"></span><span class="tnm am">'+NAMES[k]+(isCur?'<i class="ttag">الآن</i>':'')+'</span><span class="ttm">'+AR_DIG(fmt(today[k]))+'</span></div>';
  });
  if(!nxtToday)h+='<div class="trow nxt" style="--c:'+PCOL[next]+';--i:'+PINK[next]+';--bgc:'+rgba(PCOL[next],0.17)+'"><span class="tdot"></span><span class="tnm am">'+NAMES[next]+'<i class="ttag2">بكرة</i></span><span class="ttm">'+AR_DIG(fmt(nextT))+'</span></div>';
  h+='</section>';
  if(prev)h+='<div class="hprev" style="color:'+prevColor+'">الأذان اللي فات: <b>'+NAMES[prev]+'</b> '+AR_DIG(fmt(prevT))+(prevToday?'':' (امبارح)')+'</div>';
  var slIdx=catIdx('أذكار النوم');
  if(slIdx>=0&&(now.getHours()>=20||now.getHours()<4)){
    h+='<div class="card"><div class="mut">قبل النوم</div><b style="color:var(--gold)">أذكار النوم</b><div class="mut">١٣ ذكرًا من حصن المسلم.</div><button class="btn alt" id="slb">اقرأها</button></div>';
  }
  var rdOn=false,rdSt=0,rdList=['إذاعة القرآن الكريم — مصر','إذاعة القرآن الكريم — السعودية','تراتيل','تفسير القرآن'];
  try{if(A&&A.radioPlaying)rdOn=!!A.radioPlaying();if(A&&A.radioStation)rdSt=+A.radioStation();if(A&&A.radioStations){var rl=JSON.parse(A.radioStations());if(rl&&rl.length)rdList=rl}}catch(e){}
  radioSel=(function(){try{var r=store.get('radio',null);return r===null?rdSt:+r}catch(e){return rdSt}})();
  h+='<div class="card"><div class="mut">إذاعة القرآن الكريم — بث مباشر</div><div class="chips" id="rds">'+rdList.map(function(n,i){return '<button class="chip'+(i===rdSt?' on':'')+'" data-s="'+i+'">'+esc(n)+'</button>'}).join('')+'</div><div class="mut" style="font-size:12px;line-height:1.8">بتشتغل جوه التطبيق، ومش محتاجة تفتح أي موقع. بث مباشر بيستهلك نت، ومحتاج اتصال شغال.</div><button class="btn" id="rdb">'+(rdOn?'■ إيقاف الإذاعة':'▶ تشغيل الإذاعة')+'</button><div class="mut" id="rdmsg"></div></div>';
  var ramToday=ramadanToday(),ramTarget=null;
  if(ramToday){
    var f0=computeDay(now,loc.lat,loc.lon,method);
    var ims0=new Date(f0.fajr.getTime()-imsCfg.off*60000);
    ramTarget=f0.maghrib.getTime();
    h+='<div class="card"><div class="mut">'+(ramToday.n?'رمضان '+AR_DIG(ramToday.n):'رمضان')+' · '+esc(loc.name)+'</div>'
      +'<div class="row"><span>الإمساك (السحور)</span><span class="tm">'+AR_DIG(fmt(ims0))+'</span></div>'
      +'<div class="row"><span>الإفطار</span><span class="tm">'+AR_DIG(fmt(f0.maghrib))+'</span></div>'
      +'<div class="center" id="rc" style="font-size:28px;font-weight:bold;color:var(--gold);margin-top:10px">--:--:--</div>'
      +'<div class="mut center" id="rcl">'+(imsCfg.pre>0?'تنبيه قبل الإمساك بـ '+AR_DIG(imsCfg.pre)+' دقيقة':'مفيش تنبيه قبل الإمساك، تفعّله من الإعدادات')+'</div>'
      +'<button class="btn alt" id="rims">افتح الامساكية</button></div>';
  }
  var ppIdx=catIdx('الأذكار بعد السلام');
  if(ppIdx>=0&&prevT&&(now-prevT)/60000<150){
    var ppProg=store.get('ppAdh',null),ppUse=null;
    if(ppProg&&ppProg.i===ppIdx&&ppProg.ts&&(now-ppProg.ts)<8*3600000){
      var ppLeft=ppProg.left||{},ppDone=0;
      window.ADHKAR[ppIdx][1].forEach(function(z,j){if((ppLeft[j]!==undefined?ppLeft[j]:z[1])<=0)ppDone++});
      ppUse={done:ppDone,all:window.ADHKAR[ppIdx][1].length};
    }
    h+='<div class="card"><div class="mut">بعد أذان '+NAMES[prev]+'</div><b style="color:var(--gold)">أذكار ما بعد الصلاة</b>'
      +'<div class="mut" id="ppmsg">'+(ppUse?('خلصت '+AR_DIG(ppUse.done)+' من '+AR_DIG(ppUse.all)):'٨ أذكار قصيرة بعد كل صلاة')+'</div>'
      +'<button class="btn" id="ppb">'+(ppUse&&ppUse.done?'كمّل من حيث وقفت':'اقرأ الأذكار')+'</button></div>';
  }
  var canRes=false;try{canRes=!!(A&&A.hasResume&&A.hasResume())}catch(e){}
  if(canRes){var rn='';try{rn=A.resumeName?A.resumeName():''}catch(e){}
    h+='<div class="card"><b style="color:var(--gold)">'+(rn?'أذان '+esc(rn)+' متوقف':'الأذان متوقف')+'</b><div class="mut">وقف قبل ما يخلص. تقدر تكمّل من نفس النقطة اللي وقف عندها.</div><button class="btn" id="rsum">استكمال من حيث وقف</button><button class="btn alt" id="rdrop">إلغاء</button></div>'}
  if(!store.get('placeSet',false))h+='<div class="card"><b style="color:var(--gold)">حدد مكانك</b><div class="mut">المواقيت دلوقتي محسوبة على «'+esc(loc.name)+'». تقدر تخلي التطبيق يجيب مكانك تلقائيًا، أو تختار من كل مدن وقرى القائمة.</div><button class="btn" id="askloc">استخدم موقعي</button><button class="btn alt" id="askpick">اختار المكان</button><div class="mut" id="askmsg"></div></div>';
  if(imsCfg.on)h+='<button class="btn" id="imsb">امساكية رمضان</button>';
  var dayN=Math.floor((new Date()-new Date(new Date().getFullYear(),0,0))/864e5),hd=window.HADITH[dayN%window.HADITH.length];
  var P2=pool();h+='<div class="card"><div class="mut">ذكر الآن</div><div class="zk" style="font-size:19px">'+esc(P2[(new Date().getDate()*5+new Date().getHours())%P2.length])+'</div><div class="src">حصن المسلم</div></div>';
  h+='<div class="card"><div class="mut">حديث اليوم</div><div class="hd clip">'+esc(hd[1])+'</div><div class="src">الأربعون النووية، حديث رقم '+AR_DIG(hd[0])+'</div><button class="btn alt" id="hmore">قراءة الحديث كاملًا</button></div>';
  var D2=duaToday();
  h+='<div class="card"><div class="mut">دعاء النهاردة</div><div class="hd clip">'+esc(D2.t)+'</div><div class="src">حصن المسلم · '+esc(D2.src)+'</div><button class="btn alt" id="dmore">صفحة الدعاء</button></div>';
  h+='<div class="mut center">المواقيت حسابية تقريبية. قارنها بالتقويم المحلي عندك.</div>';
  v.innerHTML=h;
  $('#hmore').onclick=function(){stack=[{name:'حديث رقم '+AR_DIG(hd[0]),tabKeep:'hadith',fn:function(v2){v2.innerHTML='<div class="card"><div class="hd">'+esc(hd[1])+'</div><div class="src">الأربعون النووية للإمام النووي، حديث رقم '+AR_DIG(hd[0])+'</div></div>'}}];render()};
  $('#dmore').onclick=function(){push('دعاء النهاردة',duaScreen)};
  if($('#imsb'))$('#imsb').onclick=function(){push('امساكية رمضان',imsakiya)};
  if($('#askloc'))$('#askloc').onclick=function(){var m=$('#askmsg');if(m)m.textContent='جارٍ تحديد الموقع...';if(A&&A.requestLocation)A.requestLocation();else if(m)m.textContent='تحديد الموقع متاح داخل التطبيق فقط'};
  if($('#askpick'))$('#askpick').onclick=function(){push('الإعدادات',settings)};
  if($('#rsum'))$('#rsum').onclick=function(){if(A&&A.resumeAdhan)A.resumeAdhan();render()};
  if($('#rdrop'))$('#rdrop').onclick=function(){if(A&&A.dropResume)A.dropResume();render()};
  if($('#rims'))$('#rims').onclick=function(){push('امساكية رمضان',imsakiya)};
  if($('#rds'))$('#rds').onclick=function(e){
    var c=e.target.closest('.chip');if(!c)return;
    var i=+c.dataset.s;radioSel=i;try{store.set('radio',i)}catch(x){}
    var all=this.querySelectorAll('.chip');for(var k=0;k<all.length;k++)all[k].classList.remove('on');c.classList.add('on');
    if($('#rdmsg'))$('#rdmsg').textContent='';
    if($('#rdb')&&(($('#rdb').textContent||'').indexOf('إيقاف')>=0)){try{A&&A.radioPlay&&A.radioPlay(String(i))}catch(x){}}
  };
  if($('#rdb'))$('#rdb').onclick=function(){
    var b=this,t=b.textContent||'';
    if(t.indexOf('إيقاف')>=0){try{A&&A.radioStop&&A.radioStop()}catch(e){}b.textContent='▶ تشغيل الإذاعة'}
    else{b.textContent='... جارٍ التشغيل';try{if(A&&A.radioPlay)A.radioPlay(String(radioSel));else if(A&&A.radioStart)A.radioStart();else{b.textContent='▶ تشغيل الإذاعة';var m=$('#rdmsg');if(m)m.textContent='التشغيل متاح جوه التطبيق فقط'}}catch(e){b.textContent='▶ تشغيل الإذاعة'}}
  };
  window.onRadio=function(st,msg){
    var b=$('#rdb'),m=$('#rdmsg');
    if(b){if(st==='playing')b.textContent='■ إيقاف الإذاعة';else if(st==='stopped')b.textContent='▶ تشغيل الإذاعة';else if(st==='error')b.textContent='▶ جرّب تاني'}
    if(m&&msg)m.textContent=msg;
  };
  if($('#ppb'))$('#ppb').onclick=function(){openCat(catIdx('الأذكار بعد السلام'),'ppAdh')};
  if($('#slb'))$('#slb').onclick=function(){openCat(catIdx('أذكار النوم'))};
  function tick(){var s2=Math.max(0,Math.floor((nextT-new Date())/1000));if(s2===0){render();return}$('#cd').textContent=AR_DIG(pad(Math.floor(s2/3600))+':'+pad(Math.floor(s2%3600/60))+':'+pad(s2%60));
    var rc=document.getElementById('rc');
    if(rc&&ramTarget!==null){var nw=Date.now(),left=Math.floor((ramTarget-nw)/1000);if(left<0)left+=86400;rc.textContent=AR_DIG(pad(Math.floor(left/3600))+':'+pad(Math.floor(left%3600/60))+':'+pad(left%60));var rl=document.getElementById('rcl');if(rl&&nw>ramTarget)rl.textContent='الإفطار خلص — فاضل للإمساك بكرة'}}
  tick();timers.push(setInterval(tick,1000));
}

/* ---------- Qibla ---------- */
function qibla(v){
  var b=qiblaBearing(loc.lat,loc.lon),has=!A||!A.hasCompass||A.hasCompass();
  var h='<div class="center mut">اتجاه القبلة من '+esc(loc.name)+': <b style="color:var(--gold)">'+AR_DIG(Math.round(b))+'°</b> من الشمال</div><div id="qw"><div class="dial"><div class="pointer"></div><div class="ring" id="ring">';
  [['ش',0],['شر',45],['ق',90],['جر',135],['ج',180],['جب',225],['غ',270],['شب',315]].forEach(function(x){
    var a=x[1],r=118;h+='<b style="transform:translate('+(r*Math.sin(a*D2R)).toFixed(1)+'px,'+(-r*Math.cos(a*D2R)).toFixed(1)+'px);'+(a%90?'font-size:13px;color:#b9d3c8':'')+'">'+x[0]+'</b>'});
  h+='<div class="qm" id="qm" style="transform:rotate('+b+'deg)"><div><span class="kb"></span></div></div></div></div></div>';
  h+='<div class="center" id="qs" style="font-size:20px;min-height:30px">'+(has?'أدر الهاتف حتى تتجه العلامة الذهبية للأعلى':'')+'</div>';
  if(!has)h+='<div class="card warn center">جهازك لا يحتوي على حساس البوصلة. استخدم الزاوية المكتوبة بالأعلى مع بوصلة خارجية.</div>';
  h+='<div class="mut center" style="margin-top:8px">ضع الهاتف أفقيًا وأبعده عن المعادن والمغناطيس. إذا بدت القراءة غير دقيقة، حرّك الهاتف على شكل رقم ٨.</div>';
  v.innerHTML=h;
  var ring=$('#ring'),qw=$('#qw'),qs=$('#qs'),was=false;
  window.onHeading=function(hd){
    ring.style.transform='rotate('+(-hd)+'deg)';
    var diff=Math.abs(((hd-b+540)%360)-180);
    var ok=diff<4;qw.className=ok?'ok':'';
    qs.textContent=ok?'أنت متجه نحو القبلة':'أدر الهاتف حتى تتجه العلامة الذهبية للأعلى';
    if(ok&&!was&&A&&A.vibrate)A.vibrate(60);was=ok;
  };
}

/* ---------- Tasbih ---------- */
var PRESETS=[["سبحان الله",33],["الحمد لله",33],["الله أكبر",34],["لا إله إلا الله",100],["أستغفر الله",100],["لا حول ولا قوة إلا بالله",100],["اللهم صل وسلم على نبينا محمد",100],["سبحان الله وبحمده",100]];
function tasbih(v){
  var st=store.get('tasbih',{i:0,c:0,total:0,custom:0});
  function save(){store.set('tasbih',st)}
  function target(){return st.custom>0?st.custom:PRESETS[st.i][1]}
  function draw(){
    var h='<div class="chips" id="chips">';
    PRESETS.forEach(function(p,i){h+='<button class="chip'+(i===st.i?' on':'')+'" data-i="'+i+'">'+p[0]+'</button>'});
    h+='</div><div class="card center"><div style="font-size:26px;color:#fff;line-height:1.8">'+PRESETS[st.i][0]+'</div><div class="mut">الهدف: '+AR_DIG(target())+' &middot; الإجمالي: '+AR_DIG(st.total)+'</div></div>';
    h+='<button class="tsb" id="tb">'+st.c+'</button>';
    h+='<div class="center mut" id="tmsg" style="min-height:24px"></div>';
    h+='<button class="btn alt" id="reset">تصفير العداد</button>';
    h+='<div class="card"><label>هدف مخصص (اتركه صفرًا لاستخدام الهدف الافتراضي)</label><input id="cust" type="number" min="0" inputmode="numeric" value="'+st.custom+'"></div>';
    var dn=dedName();
    h+='<div class="card"><div class="mut">ثوابك</div><div class="row"><span>تسبيح</span><span class="tm">'+AR_DIG(thaw)+'</span></div><div class="row"><span>صفحات قرآن</span><span class="tm">'+AR_DIG(kht.done)+'</span></div>'+(dn?'<div class="center" style="color:var(--gold);margin-top:8px">صدقة جارية عن: '+esc(dn)+'</div>':'')+'<div class="mut" style="margin-top:6px">العدد بيتجمع مع الوقت على الجهاز.</div></div>';
    v.innerHTML=h;
    $('#chips').onclick=function(e){var i=e.target.dataset.i;if(i===undefined)return;st.i=+i;st.c=0;save();draw()};
    $('#tb').onclick=function(){
      st.c++;st.total++;save();thaw++;store.set('thaw',thaw);$('#tb').textContent=st.c;
      var t=target();
      if(st.c>=t){if(A&&A.vibrate)A.vibrate(300);$('#tmsg').textContent='أتممت '+AR_DIG(t)+'. تقبّل الله منك';st.c=0;save();setTimeout(function(){var b=$('#tb');if(b)b.textContent=0},400)}
      else if(A&&A.vibrate)A.vibrate(15);
    };
    $('#reset').onclick=function(){st.c=0;save();draw()};
    $('#cust').onchange=function(){st.custom=Math.max(0,parseInt(this.value)||0);save();draw()};
  }
  draw();
}

/* ---------- Adhkar ---------- */
function adhkar(v){
  var quick=[['الصباح','أذكار الصباح'],['المساء','أذكار المساء'],['النوم','أذكار النوم'],['بعد الصلاة','الأذكار بعد السلام'],['الاستيقاظ','أذكار الاستيقاظ']];
  var h='<div class="chips" id="aq">'+quick.map(function(q){return '<button class="chip" data-n="'+q[1]+'">'+q[0]+'</button>'}).join('')+'</div>';
  h+='<input id="q" placeholder="ابحث في الأذكار..." type="search"><div id="mu" class="mut center" style="margin-bottom:8px">أذكار وأدعية من كتاب حصن المسلم</div><div class="list" id="lst"></div>';
  v.innerHTML=h;
  $('#aq').onclick=function(e){var b=e.target.closest('.chip');if(!b)return;var i=catIdx(b.dataset.n);if(i>=0)openCat(i)};
  function show(f){
    var o='',n=0;
    window.ADHKAR.forEach(function(c,i){if(f&&c[0].indexOf(f)<0)return;n++;o+='<div class="item" data-i="'+i+'"><span>'+esc(c[0])+'</span><small>'+AR_DIG(c[1].length)+'</small></div>'});
    $('#lst').innerHTML=o||'<div class="mut center">لا توجد نتائج</div>';
  }
  show('');
  $('#q').oninput=function(){show(this.value.trim())};
  $('#lst').onclick=function(e){var it=e.target.closest('.item');if(!it)return;openCat(+it.dataset.i)};
}
function openCat(i,saveAs){
  var c=window.ADHKAR[i];
  stack=[{name:c[0],tabKeep:'adhkar',fn:function(v){
    var saved=saveAs?store.get(saveAs,null):null;
    var left=(saved&&saved.i===i&&saved.left)?saved.left:{};
    var h='';
    c[1].forEach(function(z,j){
      var n=(left[j]!==undefined?left[j]:z[1]);
      h+='<div class="card"><div class="zk">'+esc(z[0])+'</div>'+(z[1]>1?'<button class="cnt'+(n<=0?' done':'')+'" data-j="'+j+'" data-n="'+Math.max(0,n)+'">'+(n<=0?'تم':'التكرار: '+AR_DIG(n))+'</button>':'')+'</div>';
    });
    h+='<div class="mut center">المصدر: حصن المسلم</div>';
    v.innerHTML=h;
    v.onclick=function(e){var b=e.target.closest('.cnt');if(!b)return;var n=+b.dataset.n-1;b.dataset.n=n;
      if(saveAs){var cur=store.get(saveAs,null);var lf=(cur&&cur.i===i&&cur.left)?cur.left:{};lf[+b.dataset.j]=Math.max(0,n);store.set(saveAs,{i:i,left:lf,ts:Date.now()})}
      if(n<=0){b.textContent='تم';b.classList.add('done')}else b.textContent='المتبقي: '+AR_DIG(n);if(A&&A.vibrate)A.vibrate(12)};
  }}];
  render();
}

/* ---------- Hadith ---------- */
function hadith(v){
  var h='<div class="card"><b style="color:var(--gold)">أسئلة وأجوبة</b><div class="mut">'+AR_DIG((window.QA||[]).length)+' سؤالًا وجوابًا، ملخصات منسوبة لدار الإفتاء المصرية، مع رقم الفتوى والمفتي ولينك الفتوى الأصلية.</div><button class="btn alt" id="qab">افتح القسم</button></div>';
  h+='<div class="mut center" style="margin-bottom:8px">الأحاديث الأربعون للإمام النووي (٤٢ حديثًا). اضغط على الحديث لقراءته كاملًا.</div>';
  window.HADITH.forEach(function(x,i){h+='<div class="card" data-i="'+i+'"><div class="hd clip">'+esc(x[1])+'</div><div class="src">الأربعون النووية، حديث رقم '+AR_DIG(x[0])+'</div></div>'});
  v.innerHTML=h;
  v.onclick=function(e){
    if(e.target&&e.target.id==='qab'){push('أسئلة وأجوبة',qaScreen);return}
    var c=e.target.closest('.card');if(!c||c.id==='qacard')return;var d=c.querySelector('.hd');if(d)d.classList.toggle('clip')};
}

/* ---------- Questions & answers (Dar al-Ifta summaries) ---------- */
function qaScreen(v){
  var cats=[];(window.QA||[]).forEach(function(q){if(cats.indexOf(q.cat)<0)cats.push(q.cat)});
  var h='<div class="card"><div class="mut">'+AR_DIG((window.QA||[]).length)+' سؤالًا وجوابًا</div><div style="font-size:14px;line-height:1.9">دي ملخصات منسوبة لدار الإفتاء المصرية، مش فتوى من التطبيق. تحت كل جواب رقم الفتوى وتاريخها والمفتي ولينك الفتوى الأصلية.</div></div>';
  h+='<input id="qq" placeholder="ابحث في الأسئلة..." type="search"><div class="chips" id="qc"><button class="chip on" data-c="">الكل</button>'+cats.map(function(c){return '<button class="chip" data-c="'+esc(c)+'">'+esc(c)+'</button>'}).join('')+'</div><div class="list" id="ql"></div>';
  v.innerHTML=h;
  var curCat='';
  function show(){
    var f=document.getElementById('qq')?document.getElementById('qq').value.trim():'';
    var out='',n=0;
    (window.QA||[]).forEach(function(q,i){
      if(curCat&&q.cat!==curCat)return;
      if(f&&q.q.indexOf(f)<0&&q.a.indexOf(f)<0)return;
      n++;out+='<div class="item" data-i="'+i+'"><span>'+esc(q.q)+'</span><small>'+esc(q.cat)+'</small></div>';
    });
    document.getElementById('ql').innerHTML=out||'<div class="mut center">مفيش نتائج</div>';
  }
  show();
  document.getElementById('qq').oninput=show;
  document.getElementById('qc').onclick=function(e){var b=e.target.closest('.chip');if(!b)return;curCat=b.dataset.c||'';var all=this.querySelectorAll('.chip');for(var i=0;i<all.length;i++)all[i].classList.remove('on');b.classList.add('on');show()};
  document.getElementById('ql').onclick=function(e){var it=e.target.closest('.item');if(!it)return;qaDetail(+it.dataset.i)};
}
function qaDetail(i){
  var q=(window.QA||[])[i];if(!q)return;
  push('سؤال وجواب',function(v){
    var h='<div class="card"><div class="zk">'+esc(q.q)+'</div><div style="font-size:15px;line-height:2;margin-top:10px">'+esc(q.a)+'</div></div>';
    h+='<div class="card"><div class="mut">المصدر</div><div>'+esc(q.src)+'</div><div class="mut">رقم الفتوى: '+esc(q.num)+(q.date?' · '+esc(q.date):'')+'</div>'+(q.mufti?'<div class="mut">المفتي: '+esc(q.mufti)+'</div>':'')+'<button class="btn alt" id="qopen">افتح الفتوى الأصلية</button></div>';
    h+='<div class="mut center">ملخص بكلامنا منسوب للمصدر، مش فتوى من التطبيق.</div>';
    v.innerHTML=h;
    v.onclick=function(e){if(e.target&&e.target.id==='qopen'){try{if(A&&A.openUrl)A.openUrl(q.url)}catch(x){}}};
  });
}

/* ---------- Quran ---------- */
function norm(s){return String(s).replace(/[\u064B-\u065F\u0670\u06D6-\u06ED\u0640]/g,'').replace(/[أإآٱ]/g,'ا').replace(/ى/g,'ي').replace(/ة/g,'ه')}
function quran(v){
  var last=store.get('qlast',null);
  var kpct=Math.min(100,Math.round(kht.done/PAGES*1000)/10);
  var h='<div class="card"><div class="mut">الختمة</div><div style="font-size:19px;color:#fff;margin:2px 0">ورد النهاردة: '+AR_DIG(khtWard())+' صفحة</div><div class="pb"><i style="width:'+kpct+'%"></i></div><div class="mut">'+AR_DIG(kht.done)+' من '+AR_DIG(PAGES)+' صفحة · '+AR_DIG(kpct)+'٪</div><button class="btn alt" id="khtb">افتح الختمة</button></div>';
  if(last&&window.QURAN[last.s])h+='<button class="btn" id="qc">تابع القراءة: سورة '+esc(window.QURAN[last.s][0])+'، آية '+AR_DIG(last.v+1)+'</button>';
  h+='<input id="qs" type="search" placeholder="ابحث باسم السورة أو رقمها..."><div class="list" id="ql"></div><div class="mut center" style="margin-top:10px;line-height:1.8">نص القرآن الكريم برواية حفص، مشروع تنزيل (tanzil.net)، بدون أي تعديل. الخط: Amiri Quran.</div>';
  v.innerHTML=h;
  function show(f){
    var o='',nf=norm(f);
    window.QURAN.forEach(function(s,i){if(f&&norm(s[0]).indexOf(nf)<0&&String(i+1)!==f.trim())return;o+='<div class="item" data-i="'+i+'"><span><small style="margin-left:10px">'+AR_DIG(i+1)+'</small> سورة '+esc(s[0])+'</span><small>'+AR_DIG(s[1].length)+' آية</small></div>'});
    $('#ql').innerHTML=o||'<div class="mut center">لا توجد نتائج</div>';
  }
  show('');
  $('#qs').oninput=function(){show(this.value)};
  $('#ql').onclick=function(e){var it=e.target.closest('.item');if(it)openSurah(+it.dataset.i,-1)};
  if($('#qc'))$('#qc').onclick=function(){openSurah(last.s,last.v)};
  $('#khtb').onclick=function(){push('الختمة',khatmaScreen)};
}
function openSurah(i,vi){
  var s=window.QURAN[i];
  stack=[{name:'سورة '+s[0],tabKeep:'quran',fn:function(v){
    var fs=store.get('qfs',28),last=store.get('qlast',null);
    var bas=(i===0||i===8)?'':'<div class="qbas">'+esc(s[2]||window.BASM)+'</div>';
    var h='<div class="qbar"><button class="chip" id="fm">أ-</button><button class="chip" id="fp">أ+</button><span class="mut">آية '+AR_DIG(s[1].length)+'</span></div><div class="card"><div class="qtxt" id="qt" style="font-size:'+fs+'px">'+bas;
    s[1].forEach(function(t,k){h+='<span class="qv'+(last&&last.s===i&&last.v===k?' mk':'')+'" data-k="'+k+'">'+esc(t)+' <span class="qn">&#64830;'+AR_DIG(k+1)+'&#64831;</span></span> '});
    h+='</div></div><div class="mut center" style="margin-bottom:8px">اضغط على الآية لحفظ مكان توقفك</div><div style="display:flex;gap:8px">';
    if(i>0)h+='<button class="btn alt" id="pv">السورة السابقة</button>';
    if(i<113)h+='<button class="btn" id="nx">السورة التالية</button>';
    h+='</div><div class="mut center" style="margin-top:8px">نص القرآن: مشروع تنزيل (tanzil.net)</div>';
    v.innerHTML=h;
    var qt=$('#qt');
    function setfs(n){fs=Math.max(18,Math.min(54,n));store.set('qfs',fs);qt.style.fontSize=fs+'px'}
    $('#fm').onclick=function(){setfs(fs-3)};$('#fp').onclick=function(){setfs(fs+3)};
    qt.onclick=function(e){var sp=e.target.closest('.qv');if(!sp)return;var old=qt.querySelector('.mk');if(old)old.classList.remove('mk');sp.classList.add('mk');store.set('qlast',{s:i,v:+sp.dataset.k})};
    if($('#pv'))$('#pv').onclick=function(){openSurah(i-1,-1)};
    if($('#nx'))$('#nx').onclick=function(){openSurah(i+1,-1)};
    if(vi>=0){var el=qt.querySelector('[data-k="'+vi+'"]');if(el)setTimeout(function(){el.scrollIntoView({block:'center'})},50)}
  }}];
  render();
}

/* ---------- Khatma screen ---------- */
function khatmaScreen(v){
  function draw(){
    var per=khtPer(),ward=khtWard(),pct=Math.min(100,Math.round((kht.done||0)/PAGES*1000)/10);
    var h='<div class="card center"><div class="mut">الختمة</div><div style="font-size:20px;color:#fff;margin:2px 0">'+AR_DIG(kht.days)+' يوم · '+AR_DIG(per)+' صفحة كل يوم</div><div class="pb"><i style="width:'+pct+'%"></i></div><div class="mut">'+AR_DIG(kht.done||0)+' من '+AR_DIG(PAGES)+' صفحة ('+AR_DIG(pct)+'٪)</div><div class="mut">اليوم '+AR_DIG(khtDay())+' من '+AR_DIG(kht.days)+'</div></div>';
    h+='<div class="card center"><div class="mut">ورد النهاردة</div><div style="font-size:40px;color:var(--gold);font-weight:bold;line-height:1.3">'+AR_DIG(ward)+'</div><div class="mut" id="kmsg" style="min-height:22px">'+(ward>0?'عليك '+AR_DIG(ward)+' صفحة النهاردة':'أنت في الجدول أو متقدم')+'</div><button class="btn" id="kdone">خلصت ورد النهاردة</button><button class="btn alt" id="kundo">تراجع عن آخر ورد</button></div>';
    h+='<div class="card"><label>عدد أيام الختمة</label><input id="kdays" type="number" min="1" max="604" inputmode="numeric" value="'+kht.days+'"><button class="btn alt" id="kset">احفظ الخطة</button><button class="btn alt" id="knew">ابدأ ختمة جديدة من النهاردة</button><div class="mut" style="line-height:1.8">الحساب على مصحف ٦٠٤ صفحة (مصحف المدينة). لو الترقيم في مصحفك مختلف، عدّل عدد الأيام لحد ما الورد يظبط معاك.</div></div>';
    v.innerHTML=h;
    $('#kdone').onclick=function(){var w=khtWard();if(w<=0){$('#kmsg').textContent='أنت خلّصت ورد النهاردة بالفعل';return}kht.done=Math.min(PAGES,(kht.done||0)+w);kht.last=w;khtSave();if(A&&A.vibrate)A.vibrate(60);draw()};
    $('#kundo').onclick=function(){var d=kht.last||per;kht.done=Math.max(0,(kht.done||0)-d);kht.last=0;khtSave();draw()};
    $('#kset').onclick=function(){var n=Math.max(1,Math.min(604,parseInt($('#kdays').value)||30));kht.days=n;khtSave();draw()};
    $('#knew').onclick=function(){kht={days:kht.days,start:khtToday(),done:0,last:0};khtSave();draw()};
  }
  draw();
}

/* ---------- Dua screen ---------- */
function duaScreen(v){
  var d=duaToday(),dn=dedName();
  v.innerHTML='<div class="card"><div class="zk">'+esc(d.t)+'</div><div class="src">حصن المسلم · '+esc(d.src)+'</div></div>'+(dn?'<div class="card center" style="color:var(--gold)">صدقة جارية عن: '+esc(dn)+'</div>':'')+'<div class="mut center" style="line-height:1.9">الدعاء بيتغير كل يوم. النص من كتاب حصن المسلم زي ما هو، بدون تعديل.</div>';
}
window.openAdhkarCat=function(k){tab='adhkar';stack=[];openCat(k==='e'?1:0)};

/* ---------- Places: every city, town and village (GeoNames, CC BY 4.0) ---------- */
var PL=(function(){var s=window.PLACES||'',out=[],i,a,f;if(typeof s!=='string')return s||[];a=s.split('|');for(i=0;i<a.length;i++){f=a[i].split(',');if(f.length>=3&&f[0])out.push([f[0],+f[1],+f[2],+(f[3]||0)])}return out})();
function placeDist(a,b,c,d){var R=6371,dLat=(c-a)*Math.PI/180,dLon=(d-b)*Math.PI/180;var x=Math.sin(dLat/2)*Math.sin(dLat/2)+Math.cos(a*Math.PI/180)*Math.cos(c*Math.PI/180)*Math.sin(dLon/2)*Math.sin(dLon/2);return 2*R*Math.asin(Math.min(1,Math.sqrt(x)))}
function nearestPlace(lat,lon){var best=null,bd=1e9;for(var i=0;i<PL.length;i++){var p=PL[i];var d=placeDist(lat,lon,p[1],p[2]);if(d<bd){bd=d;best=p}}return best?{p:best,km:bd}:null}
function normAr(s){return (s||'').replace(/[\u064B-\u0652\u0670\u0640]/g,'').replace(/[\u0623\u0625\u0622\u0671]/g,'\u0627').replace(/\u0649/g,'\u064A').replace(/\u0629/g,'\u0647').replace(/\u0624/g,'\u0648').replace(/\u0626/g,'\u064A').replace(/\s+/g,' ').trim()}
var PLN=null;function plNorm(){if(!PLN){PLN=[];for(var i=0;i<PL.length;i++)PLN.push(normAr(PL[i][0]))}return PLN}
function searchPlaces(q,n){q=normAr(q);if(q.length<1)return [];var N=plNorm(),st=[],mid=[];for(var i=0;i<PL.length;i++){var k=N[i].indexOf(q);if(k===0)st.push(PL[i]);else if(k>0)mid.push(PL[i])}return st.concat(mid).slice(0,n||8)}
function setPlace(nm,la,lo,auto){loc={name:nm,lat:la,lon:lo,auto:!!auto};store.set('loc',loc);store.set('placeSet',true);if(A&&A.setDeclination)A.setDeclination(la,lo)}
window.onLocation=function(la,lo){
  var n=nearestPlace(la,lo),nm=n?n.p[0]:'موقعي الحالي';
  if(travelCfg.on){
    var moved=placeDist(loc.lat,loc.lon,la,lo);
    if(moved<(+travelCfg.km||50)){
      var tm=$('#tvmsg')||$('#lmsg')||$('#askmsg');
      if(tm){tm.textContent='انت في نطاق '+AR_DIG(+travelCfg.km||50)+' كم من '+loc.name+'، مفيش تغيير.';tm.style.color=''}
      return;
    }
    var tm2=$('#tvmsg');
    if(tm2){tm2.textContent='ابتعدت '+AR_DIG(Math.round(moved))+' كم — المواقيت اتحدّثت على '+nm;tm2.style.color='var(--gold)'}
  }
  setPlace(nm,la,lo,true);
  store.set('loc',loc);scheduleAll();
  var m=$('#lmsg')||$('#askmsg');if(m){m.textContent='تم تحديد مكانك: '+nm;m.style.color=''}
  var c=document.querySelector('.hcity');if(c)c.textContent=nm;
  var st=$('#lstate');if(st)st.textContent='بيتحدّث تلقائيًا من موقعك';
  if(!stack.length)render();
};
window.onLocationError=function(e){
  var t=e==='denied'?'لم يتم السماح بالوصول للموقع. اختر مدينتك من القائمة.':e==='off'?'خدمة الموقع مغلقة. شغّلها أو اختر مدينتك.':'تعذر تحديد الموقع';
  var m=$('#lmsg')||$('#askmsg');if(m){m.textContent=t;m.style.color='var(--gold)'}
};

function autoLocate(force){if(!autoLoc&&!travelCfg.on)return;if(!A||!A.hasLocationPermission)return;var ok=false;try{ok=A.hasLocationPermission()}catch(e){ok=false}if(!ok)return;if(!force&&Date.now()-(+store.get('lastAuto',0))<30*60000)return;store.set('lastAuto',Date.now());if(A.autoLocate)A.autoLocate()}

/* ---------- Ramadan (hijri via the same Umm al-Qura calendar as the widgets) ---------- */
function hijriRange(days){try{if(!A||!A.hijriRange)return [];return JSON.parse(A.hijriRange(days,wg.hadj||0))||[]}catch(e){return []}}
function ramadanDays(){
  var hr=hijriRange(400),out=[],t0=new Date();t0.setHours(12,0,0,0);
  for(var i=0;i<hr.length;i++){if(hr[i][1]===9)out.push({d:new Date(t0.getTime()+i*864e5),hd:hr[i][2]})}
  return out;
}
var HM=['محرم','صفر','ربيع الأول','ربيع الآخر','جمادى الأولى','جمادى الآخرة','رجب','شعبان','رمضان','شوال','ذو القعدة','ذو الحجة'];
function ramadanToday(){var hr=hijriRange(1);if(hr.length&&hr[0][1]===9)return{n:hr[0][2]};return null}
function fastDays(n){
  var hr=hijriRange(n||60),out=[],t0=new Date();t0.setHours(12,0,0,0);
  for(var i=0;i<hr.length;i++){
    var d=new Date(t0.getTime()+i*864e5),dow=d.getDay(),hd=hr[i][2],white=(hd>=13&&hd<=15);
    var ok=(fastCfg.white&&white)||(fastCfg.mon&&dow===1)||(fastCfg.thu&&dow===4);
    if(ok)out.push({d:d,why:white?'يوم أبيض ('+AR_DIG(hd)+' '+HM[hr[i][1]-1]+')':dow===1?'الاثنين':'الخميس'});
  }
  return out;
}
function fridayDays(n){
  var out=[],t0=new Date();t0.setHours(12,0,0,0);
  for(var i=0;i<(n||63);i++){var d=new Date(t0.getTime()+i*864e5);if(d.getDay()===5)out.push(d)}
  return out;
}
function catIdx(name){var a=window.ADHKAR||[];for(var i=0;i<a.length;i++)if(a[i][0].indexOf(name)>=0)return i;return -1}
function imsakiya(v){
  var days=ramadanDays(),t0=new Date();t0.setHours(12,0,0,0);
  var h='<div class="card"><div class="hcity">امساكية رمضان · '+esc(loc.name)+'</div><div class="mut center">الإمساك قبل الفجر بـ '+AR_DIG(imsCfg.off)+' دقيقة، والإفطار عند المغرب. التاريخ الهجري بتقويم أم القرى وممكن يختلف يوم عن رؤية الهلال في بلدك.</div></div>';
  if(!days.length){v.innerHTML=h+'<div class="card center mut">مفيش أيام رمضان في الفترة الجاية.</div>';return}
  h+='<div class="card"><div class="ims"><div class="imsr imsh"><span>رمضان</span><span>التاريخ</span><span>الإمساك</span><span>الفجر</span><span>الإفطار</span></div>';
  days.forEach(function(dd){
    var t=computeDay(dd.d,loc.lat,loc.lon,method);
    var ims=new Date(t.fajr.getTime()-imsCfg.off*60000);
    var today=dd.d.getFullYear()===t0.getFullYear()&&dd.d.getMonth()===t0.getMonth()&&dd.d.getDate()===t0.getDate();
    h+='<div class="imsr'+(today?' imsn':'')+'"><span>'+AR_DIG(dd.hd)+'</span><span>'+AR_DIG(dd.d.getDate())+' '+GMO[dd.d.getMonth()]+'</span><span>'+AR_DIG(fmt(ims))+'</span><span>'+AR_DIG(fmt(t.fajr))+'</span><span>'+AR_DIG(fmt(t.maghrib))+'</span></div>';
  });
  h+='</div></div><div class="mut center">المواقيت حسابية تقريبية. قارنها بالتقويم المحلي عندك.</div>';
  v.innerHTML=h;
}

/* ---------- Settings ---------- */
function hourOpts(sel){var o='';for(var i=0;i<24;i++){var d=new Date(2000,0,1,i,0);o+='<option value="'+i+'"'+(i===sel?' selected':'')+'>'+fmt(d)+'</option>'}return o}
/* ---------- Settings backup (export / import) ---------- */
var BK_KEYS=['adh','asound','astream','autoLoc','customName','ded','dua','h12','ims','kht','lastAuto','loc','method','name','placeSet','pre','prevColor','qfs','qlast','rem','sound','suh','tasbih','thaw','wg'];
function bkDump(){var o={};BK_KEYS.forEach(function(k){var v=store.get(k,null);if(v!==null)o[k]=v});return o}
function bkStatus(t,err){var e=document.getElementById('bkmsg');if(e){e.textContent=t;e.style.color=err?'#ff9b9b':''}}
function closeImport(){var m=document.getElementById('impM');if(m&&m.parentNode)m.parentNode.removeChild(m)}
window.onExportDone=function(name,size){bkStatus('اتحفظ: '+(name||'الملف')+' ('+AR_DIG(Math.max(1,Math.round(size/1024)))+' كيلوبايت)')};
window.onExportError=function(c){bkStatus(c==='cancel'?'اتلغى التصدير، مفيش حاجة اتغيرت.':'مقدرتش أكتب الملف. جرّب مكان تاني.',c!=='cancel')};
window.onImportError=function(c){
  closeImport();
  var m={app:'الملف ده مش ملف إعدادات huda.',schema:'الملف مش مفهوم أو ناقص.',newer:'الملف من نسخة أحدث من التطبيق. حدّث التطبيق الأول.',shape:'الملف مش صالح.',empty:'الملف فاضي.',nothing:'الملف مفيهوش أي إعداد من إعدادات huda، فمفيش حاجة اتغيرت.',read:'مقدرتش أقرا الملف.',apply:'حصلت مشكلة وأنا بطبق الملف. الإعدادات القديمة زي ما هي.',open:'مقدرتش أفتح شاشة الملفات.'}[c]||'الملف مش صالح.';
  if(c!=='cancel')m+=' مفيش أي إعداد اتغير.';
  bkStatus(m,c!=='cancel');
};
window.onImportSummary=function(s){
  closeImport();
  var cur=(loc&&loc.name)?loc.name:'';
  var rows=[];
  rows.push(['نسخة الملف',(s.appVersion||'؟')+(s.exportedAt?(' · '+String(s.exportedAt).slice(0,10)):'')]);
  rows.push(['المكان',s.place||'—']);
  if(s.place&&cur&&s.place!==cur)rows.push(['هيتغير من',cur]);
  if(s.appName)rows.push(['الاسم',s.appName]);
  rows.push(['إعدادات هتتطبق',AR_DIG(s.applied||s.settings||0)]);
  if(s.refused)rows.push(['حقول هتترفض',AR_DIG(s.refused)+' (مش من إعدادات huda)']);
  rows.push(['الويدجت',s.hasWidget?'متضمّن (الشكل والخط والألوان)':'شكل الويدجت بس، من غير صور']);
  rows.push(['أصوات مخصصة','مش بتتنقل، التطبيق هيرجع للأذان المرفق']);
  var h='<div class="modal on" id="impM"><div class="mbox"><h2>استيراد الإعدادات</h2><div class="mut" style="margin-bottom:8px">ده اللي في الملف. لو وافقت، هيتغيّر الإعدادات اللي في الملف بس، وأي إعداد مش موجود فيه هيفضل زي ما هو.</div>';
  h+='<table class="imt">'+rows.map(function(r){return '<tr><td>'+esc(r[0])+'</td><td>'+esc(String(r[1]))+'</td></tr>'}).join('')+'</table>';
  h+='<button class="btn" id="impYes">تطبيق الإعدادات</button><button class="btn alt" id="impNo">إلغاء</button></div></div>';
  document.body.insertAdjacentHTML('beforeend',h);
  document.getElementById('impYes').onclick=function(){closeImport();bkStatus('جارٍ التطبيق...');try{if(A&&A.applyImport)A.applyImport()}catch(e){}};
  document.getElementById('impNo').onclick=function(){closeImport();try{if(A&&A.cancelImport)A.cancelImport()}catch(e){}bkStatus('اتلغى الاستيراد، مفيش حاجة اتغيرت.')};
};
window.applyLocal=function(o){
  try{
    BK_KEYS.forEach(function(k){try{localStorage.removeItem('sj_'+k)}catch(e){}});
    if(o)Object.keys(o).forEach(function(k){try{localStorage.setItem('sj_'+k,JSON.stringify(o[k]))}catch(e){}});
    sessionStorage.setItem('sj_imported','1');
  }catch(e){}
  location.reload();
};
function settings(v){
  var h='<div class="card"><label>المكان</label><div class="hcity" style="font-size:22px">'+esc(loc.name)+'</div><div class="mut"><span id="lstate">'+(loc.auto?'بيتحدّث تلقائيًا من موقعك':'مختار يدويًا')+'</span> · '+AR_DIG(PL.length)+' مكان في القائمة (مدن وقرى)</div><input id="plq" placeholder="اكتب اسم مدينة أو قرية" autocomplete="off"><div class="plr" id="plr"></div><button class="btn alt" id="gps">استخدم موقعي الحالي</button><label style="margin-top:12px">تحديث المكان تلقائيًا</label><select id="autoloc"><option value="1"'+(autoLoc?' selected':'')+'>مفعّل</option><option value="0"'+(autoLoc?'':' selected')+'>مغلق</option></select><div class="mut" id="lmsg">المكان الحالي: '+esc(loc.name)+'</div></div>';
  h+='<div class="card"><label>طريقة حساب المواقيت</label><select id="meth">';
  for(var k in METHODS)h+='<option value="'+k+'"'+(k===method?' selected':'')+'>'+METHODS[k][0]+'</option>';
  h+='</select></div>';
  h+='<div class="card"><label>تنبيه الصلاة</label><select id="snd"><option value="adhan"'+(soundMode==='adhan'?' selected':'')+'>صوت الأذان</option>'+(customName?'<option value="custom"'+(soundMode==='custom'?' selected':'')+'>ملفي: '+esc(customName)+'</option>':'')+'<option value="default"'+(soundMode==='default'?' selected':'')+'>نغمة التنبيه العادية</option><option value="silent"'+(soundMode==='silent'?' selected':'')+'>إشعار صامت</option><option value="off"'+(soundMode==='off'?' selected':'')+'>إيقاف التنبيهات</option></select><label>مستوى صوت الأذان</label><select id="astr"><option value="media"'+(store.get('astream','media')==='media'?' selected':'')+'>صوت الوسائط (الافتراضي)</option><option value="alarm"'+(store.get('astream','media')==='alarm'?' selected':'')+'>صوت المنبه</option></select><button class="btn alt" id="test">تجربة التنبيه</button><button class="btn alt" id="pick">اختيار ملف أذان من الهاتف</button><button class="btn alt" id="unpick" style="'+(customName?'':'display:none')+'">الرجوع إلى الأذان الأصلي</button><button class="btn alt" id="talarm">اختبار منبه حقيقي بعد ١٠ ثوان</button><button class="btn alt" id="batt">استثناء التطبيق من توفير البطارية</button><div class="mut" id="pmsg"></div><div class="warn" id="perm"></div></div>';
  h+='<div class="card"><label>صوت الأذان</label><select id="asnd">'+ADHAN_SOUNDS.map(function(x){return '<option value="'+x[0]+'"'+(adhanSound===x[0]?' selected':'')+'>'+x[1]+'</option>'}).join('')+'</select><div class="mut">الأصوات دي مرفقة جوه التطبيق ومرخّصة للنشر. لو عايز صوت تاني اختار «ملف أذان من الهاتف» تحت.</div><button class="btn alt" id="asndtest">اسمع الصوت المختار</button></div>';
  h+='<div class="card"><label>صوت بعد الأذان</label><select id="duon"><option value="0"'+(duaCfg.on?'':' selected')+'>مغلق</option><option value="1"'+(duaCfg.on?' selected':'')+'>مفعّل</option></select><div class="mut">بيشتغل أوتوماتيك بعد ما الأذان يخلص. الصوت الافتراضي دعاء للشيخ الشعراوي (٣٥ ثانية) — تسجيل طرف تالت مش مرخّص لإعادة النشر، ومرفق بطلب منك. لو اخترت ملف من موبايلك، ملفك هو اللي بيشتغل بدل المرفق.</div><button class="btn alt" id="dpick">اختيار ملف الصوت</button><button class="btn alt" id="dplay">تجربة الصوت</button><button class="btn alt" id="drem" style="'+(duaCfg.name?'':'display:none')+'">إزالة ملفي والرجوع للمرفق</button><div class="mut" id="dmsg">'+(duaCfg.name?'الملف الحالي: '+esc(duaCfg.name):'الصوت الافتراضي: دعاء الشعراوي (مرفق جوه التطبيق)')+'</div></div>';
  h+='<div class="card"><label>تنبيه قبل الصلاة</label><select id="pron"><option value="0"'+(preCfg.on?'':' selected')+'>مغلق</option><option value="1"'+(preCfg.on?' selected':'')+'>مفعّل</option></select><div id="prx">';
  PRAYERS5.forEach(function(pp){
    h+='<label>قبل أذان '+pp[1]+' بـ</label><select class="prm" data-k="'+pp[0]+'">'+[[0,'مغلق'],[5,'٥ دقائق'],[10,'١٠ دقائق'],[15,'١٥ دقيقة'],[20,'٢٠ دقيقة'],[30,'٣٠ دقيقة'],[45,'٤٥ دقيقة'],[60,'ساعة']].map(function(o){return '<option value="'+o[0]+'"'+((preCfg.m[pp[0]]||0)===o[0]?' selected':'')+'>'+o[1]+'</option>'}).join('')+'</select>';
  });
  h+='</div><div class="mut">إشعار قبل الأذان بالمدة اللي تختارها، لكل صلاة لوحدها (الفجر والمغرب مثلًا). محتاج إذن الإشعارات ومنبه دقيق.</div></div>';
  h+='<div class="card"><label>تنبيه السحور (رمضان)</label><select id="suon"><option value="0"'+(suhCfg.on?'':' selected')+'>مغلق</option><option value="1"'+(suhCfg.on?' selected':'')+'>مفعّل</option></select><div id="sux"><label>الساعة</label><select id="suh">'+Array.apply(null,Array(24)).map(function(_,i){return '<option value="'+i+'"'+(suhCfg.h===i?' selected':'')+'>'+AR_DIG(i)+'</option>'}).join('')+'</select><label>الدقيقة</label><select id="sum">'+[0,5,10,15,20,25,30,35,40,45,50,55].map(function(m){return '<option value="'+m+'"'+(suhCfg.mi===m?' selected':'')+'>'+AR_DIG(m)+'</option>'}).join('')+'</select><div class="mut">بيتنبّه في أيام رمضان بس، في الوقت اللي تحدده انت.</div></div></div>';
  h+='<div class="card"><label>امساكية رمضان</label><select id="imon"><option value="0"'+(imsCfg.on?'':' selected')+'>مغلقة</option><option value="1"'+(imsCfg.on?' selected':'')+'>مفعّلة</option></select><div id="imx"><label>الإمساك قبل الفجر بـ</label><select id="imoff">'+[0,5,10,15,20].map(function(m){return '<option value="'+m+'"'+(imsCfg.off===m?' selected':'')+'>'+AR_DIG(m)+' دقيقة</option>'}).join('')+'</select><button class="btn alt" id="imopen">افتح الامساكية</button></div><div class="mut">لما تفعّلها بيظهر قسم «امساكية رمضان» في شاشة المواقيت.</div></div>';
  h+='<div class="card"><label>تنبيه قبل الإمساك (رمضان)</label><select id="impre">'+[[0,'مغلق'],[5,'٥ دقائق'],[10,'١٠ دقائق'],[15,'١٥ دقيقة'],[20,'٢٠ دقيقة'],[30,'٣٠ دقيقة'],[45,'٤٥ دقيقة'],[60,'ساعة']].map(function(o){return '<option value="'+o[0]+'"'+((imsCfg.pre||0)===o[0]?' selected':'')+'>'+o[1]+'</option>'}).join('')+'</select><div class="mut">بيتنبّه قبل الإمساك بالوقت ده في أيام رمضان. محتاج إذن الإشعارات.</div></div>';
  h+='<div class="card"><label>تذكير الصيام</label><select id="fston"><option value="0"'+(fastCfg.on?'':' selected')+'>مغلق</option><option value="1"'+(fastCfg.on?' selected':'')+'>مفعّل</option></select><div id="fsx"><label>وقت التنبيه</label><div class="cl"><select id="fsh">'+Array.apply(null,Array(24)).map(function(_,i){return '<option value="'+i+'"'+(fastCfg.h===i?' selected':'')+'>'+AR_DIG(i)+'</option>'}).join('')+'</select><select id="fsmi">'+[0,15,30,45].map(function(m){return '<option value="'+m+'"'+(fastCfg.mi===m?' selected':'')+'>'+AR_DIG(m)+'</option>'}).join('')+'</select></div><label>الأيام</label><div class="chips" id="fsd"><button class="chip'+(fastCfg.white?' on':'')+'" data-k="white">الأيام البيض</button><button class="chip'+(fastCfg.mon?' on':'')+'" data-k="mon">الاثنين</button><button class="chip'+(fastCfg.thu?' on':'')+'" data-k="thu">الخميس</button></div><div class="mut">الأيام البيض ١٣ و١٤ و١٥ من الشهر الهجري (أم القرى). التنبيه بيوصلك قبل يوم الصيام.</div></div></div>';
  h+='<div class="card"><label>تذكير صباح الجمعة</label><select id="fion"><option value="0"'+(friCfg.on?'':' selected')+'>مغلق</option><option value="1"'+(friCfg.on?' selected':'')+'>مفعّل</option></select><div id="fix"><label>الوقت</label><div class="cl"><select id="fih">'+Array.apply(null,Array(24)).map(function(_,i){return '<option value="'+i+'"'+(friCfg.h===i?' selected':'')+'>'+AR_DIG(i)+'</option>'}).join('')+'</select><select id="fimi">'+[0,15,30,45].map(function(m){return '<option value="'+m+'"'+(friCfg.mi===m?' selected':'')+'>'+AR_DIG(m)+'</option>'}).join('')+'</select></div><div class="mut">تذكير بالصلاة على النبي وقراءة الكهف، كل جمعة.</div></div></div>';
  h+='<div class="card"><label>وضع السفر</label><select id="tvon"><option value="0"'+(travelCfg.on?'':' selected')+'>مغلق</option><option value="1"'+(travelCfg.on?' selected':'')+'>مفعّل</option></select><div id="tvx"><label>المسافة اللي تعتبر سفر</label><select id="tvkm">'+[30,50,80,100,150,200].map(function(k){return '<option value="'+k+'"'+(travelCfg.km===k?' selected':'')+'>'+AR_DIG(k)+' كم</option>'}).join('')+'</select><div class="mut">لما تبتعد أكتر من المسافة دي عن مكانك المحفوظ، التطبيق بيحدّث المواقيت على أقرب مدينة لك لوحده، من غير ما تغيّر حاجة. بيتأكد لما تفتح التطبيق، ولما يوصل تنبيه صلاة. محتاج إذن الموقع.</div><button class="btn alt" id="tvnow">حدّث مكاني دلوقتي</button><div class="mut" id="tvmsg"></div></div></div>';
  h+='<div class="card"><label>الأصوات المرفقة والتراخيص</label><div class="mut" style="line-height:2">أذان الحرم المكي: تسجيل Seyfula Islam، ويكيميديا كومنز، رخصة CC BY 3.0.<br>أذان شامي: صباح فخري، ملكية عامة (Public domain).<br>الأذان الأصلي: ملف «Beautiful adhan» من ويكيميديا كومنز (Adam-synagda)، رخصة CC0، وهو نفس أذان أول نسخة من التطبيق.<br>أذان مصري: تسجيل من أرشيف الإنترنت (archive.org)، رخصة Public Domain Mark 1.0 زي ما ذكرها اللي رافعه، والمصدر الأصلي مش موثّق.<br>الملفات أُعيد ترميزها mp3 أحادي القناة، والنسخ المعدّلة تحت نفس رخصة الأصل.<br><b style="color:var(--gold)">صوت بعد الأذان: دعاء الشيخ الشعراوي — تسجيل طرف تالت، غير مرخّص لإعادة النشر، مرفق بطلب من المستخدم.</b></div></div>';
  h+='<div class="card"><label>عرض الوقت</label><select id="tf"><option value="24"'+(h12?'':' selected')+'>٢٤ ساعة</option><option value="12"'+(h12?' selected':'')+'>١٢ ساعة (ص / م)</option></select></div>';
  h+='<div class="card"><label>تذكير دوري بالذكر</label><select id="ron"><option value="0"'+(remCfg.on?'':' selected')+'>مغلق</option><option value="1"'+(remCfg.on?' selected':'')+'>مفعّل</option></select><label>نوع التذكير</label><select id="rmd"><option value="fixed"'+(remCfg.mode==='fixed'?' selected':'')+'>كل فترة ثابتة</option><option value="random"'+(remCfg.mode==='random'?' selected':'')+'>أوقات عشوائية في اليوم</option></select><div id="rfx"><label>كل كم</label><select id="rev">'+[[5, "٥ دقائق"], [15, "١٥ دقيقة"], [30, "٣٠ دقيقة"], [60, "ساعة"], [90, "ساعة ونصف"], [120, "ساعتين"], [240, "٤ ساعات"], [360, "٦ ساعات"], [600, "١٠ ساعات"]].map(function(o){return '<option value="'+o[0]+'"'+(remCfg.every===o[0]?' selected':'')+'>كل '+o[1]+'</option>'}).join('')+'</select></div><div id="rrn"><label>عدد المرات في اليوم</label><select id="rnn">'+[5,10,20,25,30,40,50].map(function(n){return '<option value="'+n+'"'+(remCfg.n===n?' selected':'')+'>'+AR_DIG(n)+' مرة</option>'}).join('')+'</select></div><label>من الساعة</label><select id="rfr">'+hourOpts(remCfg.from)+'</select><label>إلى الساعة</label><select id="rto">'+hourOpts(remCfg.to)+'</select><div class="mut">لا تصلك تذكيرات خارج هذه الفترة. في الوضع العشوائي تتوزع المرات عشوائيًا داخل الفترة. الفترات القصيرة (٥ دقائق) وعدد ٥٠ مرة قد يتأخر أو يتخطى بعضها بسبب توفير البطارية في الهاتف. الأذكار من كتاب حصن المسلم.</div></div>';
  h+='<div id="wgbox"></div>';
  var PCOLORS=[['#8fe3ff','أزرق فاتح'],['#7dffc4','أخضر فاتح'],['#ffd166','ذهبي'],['#ff9ec4','وردي'],['#c9b6ff','موف'],['#ffffff','أبيض']];
  h+='<div class="card"><label>لون «الأذان اللي فات»</label><div class="chips" id="pcs">'+PCOLORS.map(function(x){return '<button class="chip'+(prevColor.toLowerCase()===x[0]?' on':'')+'" data-c="'+x[0]+'" style="border-color:'+x[0]+';color:'+x[0]+'">'+x[1]+'</button>'}).join('')+'</div><div class="cl"><label>لون مخصص</label><input type="color" id="pcv" value="'+prevColor+'"></div><div class="mut">نفس اللون في التطبيق وعلى الويدجت (٤×٢ و٤×٣).</div></div>';
  h+='<div class="card"><label>تذكير أذكار الصباح والمساء</label><select id="adon"><option value="0"'+(adhCfg.on?'':' selected')+'>مغلق</option><option value="1"'+(adhCfg.on?' selected':'')+'>مفعّل</option></select><div id="adx"><label>الصباح بعد الفجر بـ</label><select id="adm">'+[5,10,15,20,30,45,60].map(function(v){return '<option value="'+v+'"'+(adhCfg.m===v?' selected':'')+'>'+AR_DIG(v)+' دقيقة</option>'}).join('')+'</select><label>المساء بعد العصر بـ</label><select id="ade">'+[5,10,15,20,30,45,60].map(function(v){return '<option value="'+v+'"'+(adhCfg.e===v?' selected':'')+'>'+AR_DIG(v)+' دقيقة</option>'}).join('')+'</select></div><div class="mut">التنبيه بيوصلك بعد الأذان بالوقت اللي تختاره. محتاج إذن الإشعارات، وممكن يتأخر دقايق بسبب توفير البطارية. الأذكار من حصن المسلم.</div></div>';
  h+='<div class="card"><label>الاسم فوق في التطبيق</label><input id="nm" maxlength="30" value="'+esc(appName)+'"><div class="mut">تقدر كمان تدوس على الاسم فوق في أعلى الشاشة وتغيّره من هناك.</div></div>';
  h+='<div class="card"><label>إهداء الثواب (اختياري، يظهر في الشاشة الرئيسية)</label><input id="ded" placeholder="اكتب الاسم" value="'+esc(dedName())+'"></div>';
  var impFlag='';try{if(sessionStorage.getItem('sj_imported')){sessionStorage.removeItem('sj_imported');impFlag='اتطبّقت الإعدادات من الملف.'}}catch(e){}
  h+='<div class="card"><label>نسخة كاملة — فيها التطبيق نفسه</label><div class="mut" style="line-height:1.9">ملف واحد (ZIP) فيه التطبيق نفسه، وإعداداتك: مكانك وطريقة الحساب، حالة الأذكار والسبحة، المحطة اللي اخترتها، وموضعك في القرآن. إنت اللي بتختار مكان حفظه. مفيهوش أي كلمة سر ولا مفتاح.</div><div class="mut" id="expmsg"></div><button class="btn" id="expbtn">اعمل نسخة كاملة</button></div>';
  h+='<div class="card"><label>الإعدادات بس — للاستيراد على جهاز تاني</label><div class="mut" style="line-height:1.9">ملف واحد فيه إعداداتك اللي اخترتها بنفسك — الأذان وطريقة الحساب والصوت والتذكيرات والمكان اللي اخترته وشكل الويدجت — تختار مكانه بنفسك (درايف أو الجهاز)، وتستوردها على جهاز تاني. مش بيصدّر صور ولا أصوات ولا أي حاجة عن الجهاز. الاستيراد بيعرضلك اللي في الملف الأول، ومش بيغيّر حاجة غير لما توافق.</div><button class="btn" id="bkexp">تصدير الإعدادات</button><button class="btn alt" id="bkimp">استيراد الإعدادات</button><button class="btn alt" id="bkdrv">افتح درايف</button><div class="mut" id="bkmsg">'+impFlag+'</div></div>';
  h+='<div class="card mut" style="line-height:1.9"><b style="color:var(--gold)">المصادر</b><br>الأذكار والأدعية: كتاب حصن المسلم (مجموعة نصوص rn0x/Adhkar-json).<br>الأحاديث: الأربعون النووية (مجموعة fawazahmed0/hadith-api).<br>الأسئلة والأجوبة: ملخصات بكلامنا منسوبة لدار الإفتاء المصرية (dar-alifta.org)، مع رقم الفتوى وتاريخها والمفتي ولينك الفتوى.<br>القرآن الكريم: مشروع تنزيل (tanzil.net)، رواية حفص، نص عثماني حرفي دون تعديل، وأسماء السور من alquran.cloud. خط Amiri Quran (رخصة OFL).<br>أصوات الأذان: أذان الحرم المكي (CC BY 3.0)، والأذان الأصلي «Beautiful adhan» (CC0)، وأذان مصري (Public Domain Mark 1.0)، وأذان شامي (ملكية عامة).<br>حساب المواقيت: معادلات praytimes.org.<br>أسماء الأماكن وإحداثياتها: GeoNames (geonames.org)، رخصة CC BY 4.0.<br>راجع أهل العلم في الأحكام الشرعية.</div>';
  var dnA=dedName();
  h+='<div class="card center"><label>عن التطبيق</label><div class="mut">huda · نسخة <span id="av">—</span></div><div style="margin-top:12px"><a href="#" id="dev" class="devlink">تطوير Sameh Goba</a></div>'+(dnA?'<div class="mut" style="margin-top:8px">صدقة جارية عن: '+esc(dnA)+'</div>':'')+'</div>';
  h+='<div class="card"><label>التحديث</label><div class="mut" id="upds">'+updLine()+'</div><button class="btn alt" id="updchk">تحقق من التحديثات</button></div>';
  v.innerHTML=h;
  mountWidget($('#wgbox'));
  if(document.getElementById('bkexp'))document.getElementById('bkexp').onclick=function(){
    if(!A||!A.exportSettings){bkStatus('التصدير بيشتغل جوه التطبيق على الهاتف بس.',true);return}
    bkStatus('اختار مكان الملف...');try{A.exportSettings(JSON.stringify(bkDump()))}catch(e){bkStatus('مقدرتش أبدأ التصدير.',true)}
  };
  if(document.getElementById('bkdrv'))document.getElementById('bkdrv').onclick=function(){
    try{ if(A&&A.openDrive)A.openDrive(); else bkStatus('درايف بيتفتح من جوه التطبيق.',true) }catch(e){bkStatus('مقدرتش أفتح درايف.',true)}
  };
  if(document.getElementById('bkimp'))document.getElementById('bkimp').onclick=function(){
    if(!A||!A.importSettings){bkStatus('الاستيراد بيشتغل جوه التطبيق على الهاتف بس.',true);return}
    bkStatus('اختار ملف النسخة...');try{A.importSettings()}catch(e){bkStatus('مقدرتش أفتح شاشة الملفات.',true)}
  };
  function apply(){store.set('loc',loc);store.set('method',method);store.set('sound',soundMode);scheduleAll()}
  if($('#plq'))$('#plq').oninput=function(){
    var box=$('#plr'),res=searchPlaces(this.value,8);
    if(!this.value.trim()){box.innerHTML='';return}
    if(!res.length){box.innerHTML='<div class="mut" style="padding:8px 4px">مفيش مكان بالاسم ده</div>';return}
    box.innerHTML=res.map(function(p2){return '<button class="plb" data-n="'+esc(p2[0])+'" data-la="'+p2[1]+'" data-lo="'+p2[2]+'">'+esc(p2[0])+'</button>'}).join('');
  };
  if($('#plr'))$('#plr').onclick=function(e){
    var b=e.target;while(b&&b!==this&&!(b.className&&b.className.indexOf('plb')>=0))b=b.parentNode;
    if(!b||b===this)return;
    setPlace(b.getAttribute('data-n'),+b.getAttribute('data-la'),+b.getAttribute('data-lo'),false);
    apply();settings(v);
  };
  if($('#autoloc'))$('#autoloc').onchange=function(){autoLoc=this.value==='1';store.set('autoLoc',autoLoc);if(autoLoc)autoLocate(true)};
  $('#gps').onclick=function(){$('#lmsg').textContent='جارٍ تحديد الموقع...';if(A&&A.requestLocation)A.requestLocation();else $('#lmsg').textContent='تحديد الموقع متاح داخل التطبيق فقط'};
  $('#meth').onchange=function(){method=this.value;apply()};
  $('#astr').onchange=function(){store.set('astream',this.value);pushStream()};
  $('#snd').onchange=function(){soundMode=this.value;apply()};
  $('#test').onclick=function(){if(A&&A.testNotification)A.testNotification(soundMode==='off'?'default':soundMode);else alert('التجربة متاحة داخل التطبيق فقط')};
  $('#tf').onchange=function(){h12=this.value==='12';store.set('h12',h12);settings(v)};
  function remApply(){remCfg={on:$('#ron').value==='1',mode:$('#rmd').value,every:+$('#rev').value,n:+$('#rnn').value,from:+$('#rfr').value,to:+$('#rto').value};$('#rfx').style.display=remCfg.mode==='fixed'?'':'none';$('#rrn').style.display=remCfg.mode==='random'?'':'none';if(remCfg.to<remCfg.from){remCfg.to=remCfg.from;$('#rto').value=remCfg.to}store.set('rem',remCfg);scheduleAll()}
  ['#ron','#rmd','#rev','#rnn','#rfr','#rto'].forEach(function(s){$(s).onchange=remApply});$('#rfx').style.display=remCfg.mode==='fixed'?'':'none';$('#rrn').style.display=remCfg.mode==='random'?'':'none';
  $('#pick').onclick=function(){if(A&&A.pickAdhan)A.pickAdhan();else $('#pmsg').textContent='متاح داخل التطبيق فقط'};
  window.onAdhanPicked=function(name){customName=name;store.set('customName',name);soundMode='custom';apply();settings(v);$('#pmsg').textContent='تم اختيار الملف. اضغط تجربة التنبيه للاستماع.'};
  window.onAdhanError=function(e){var m=$('#pmsg');if(m)m.textContent=e==='cancel'?'':'تعذر استخدام هذا الملف'};
  $('#talarm').onclick=function(){if(A&&A.testAlarm){A.testAlarm();$('#pmsg').textContent='سيصلك إشعار بعد ١٠ ثوان. اقفل الشاشة وانتظر.'}};
  $('#batt').onclick=function(){if(A&&A.batteryExempt)A.batteryExempt()};
  $('#unpick').onclick=function(){customName='';store.set('customName','');soundMode='adhan';apply();settings(v)};
  if($('#asnd'))$('#asnd').onchange=function(){adhanSound=this.value;store.set('asound',adhanSound);soundMode='adhan';store.set('sound','adhan');pushStream();settings(v)};
  if($('#asndtest'))$('#asndtest').onclick=function(){if(A&&A.testNotification)A.testNotification('adhan')};
  if($('#duon'))$('#duon').onchange=function(){duaCfg.on=this.value==='1';store.set('dua',duaCfg);pushStream();settings(v)};
  if($('#dpick'))$('#dpick').onclick=function(){if(A&&A.pickDua)A.pickDua();else $('#dmsg').textContent='متاح داخل التطبيق فقط'};
  window.onDuaPicked=function(name){duaCfg={on:true,name:name};store.set('dua',duaCfg);pushStream();settings(v)};
  if($('#dplay'))$('#dplay').onclick=function(){if(A&&A.previewDua)A.previewDua();else $('#dmsg').textContent='متاح داخل التطبيق فقط'};
  if($('#drem'))$('#drem').onclick=function(){if(A&&A.clearDua)A.clearDua();duaCfg={on:false,name:''};store.set('dua',duaCfg);pushStream();settings(v)};
  if($('#pron'))$('#pron').onchange=function(){preCfg.on=this.value==='1';store.set('pre',preCfg);$('#prx').style.display=preCfg.on?'':'none';scheduleAll()};
  document.querySelectorAll('.prm').forEach(function(sel){sel.onchange=function(){preCfg.m[this.dataset.k]=+this.value;store.set('pre',preCfg);scheduleAll()}});
  if($('#suon'))$('#suon').onchange=function(){suhCfg.on=this.value==='1';store.set('suh',suhCfg);$('#sux').style.display=suhCfg.on?'':'none';scheduleAll()};
  if($('#suh'))$('#suh').onchange=function(){suhCfg.h=+this.value;store.set('suh',suhCfg);scheduleAll()};
  if($('#sum'))$('#sum').onchange=function(){suhCfg.mi=+this.value;store.set('suh',suhCfg);scheduleAll()};
  if($('#imon'))$('#imon').onchange=function(){imsCfg.on=this.value==='1';store.set('ims',imsCfg);$('#imx').style.display=imsCfg.on?'':'none';settings(v)};
  if($('#imoff'))$('#imoff').onchange=function(){imsCfg.off=+this.value;store.set('ims',imsCfg)};
  if($('#imopen'))$('#imopen').onclick=function(){push('امساكية رمضان',imsakiya)};
  if($('#prx'))$('#prx').style.display=preCfg.on?'':'none';
  if($('#sux'))$('#sux').style.display=suhCfg.on?'':'none';
  if($('#imx'))$('#imx').style.display=imsCfg.on?'':'none';  if($('#av')){try{$('#av').textContent=AR_DIG((A&&A.appVersion)?A.appVersion():'2.18')}catch(e){$('#av').textContent='2.18'}}
  if($('#dev'))$('#dev').onclick=function(e){e.preventDefault();try{if(A&&A.openUrl)A.openUrl('https://facebook.com/samehgoba');else window.open('https://facebook.com/samehgoba','_blank')}catch(x){}};
  if($('#impre'))$('#impre').onchange=function(){imsCfg.pre=+this.value;store.set('ims',imsCfg);scheduleAll()};
  function fsApply(){fastCfg.on=$('#fston').value==='1';fastCfg.h=+$('#fsh').value;fastCfg.mi=+$('#fsmi').value;$('#fsx').style.display=fastCfg.on?'':'none';store.set('fast',fastCfg);scheduleAll()}
  ['#fston','#fsh','#fsmi'].forEach(function(s2){if($(s2))$(s2).onchange=fsApply});
  if($('#fsd'))$('#fsd').onclick=function(e){var b=e.target.closest('.chip');if(!b)return;var k=b.dataset.k;fastCfg[k]=!fastCfg[k];b.classList.toggle('on');store.set('fast',fastCfg);scheduleAll()};
  function fiApply(){friCfg.on=$('#fion').value==='1';friCfg.h=+$('#fih').value;friCfg.mi=+$('#fimi').value;$('#fix').style.display=friCfg.on?'':'none';store.set('fri',friCfg);scheduleAll()}
  ['#fion','#fih','#fimi'].forEach(function(s2){if($(s2))$(s2).onchange=fiApply});
  if($('#tvon'))$('#tvon').onchange=function(){travelCfg.on=this.value==='1';$('#tvx').style.display=travelCfg.on?'':'none';store.set('travel',travelCfg);pushStream();if(travelCfg.on)autoLocate(true)};
  if($('#tvkm'))$('#tvkm').onchange=function(){travelCfg.km=+this.value;store.set('travel',travelCfg);pushStream()};
  if($('#expbtn'))$('#expbtn').onclick=function(){
    var m=$('#expmsg');
    try{
      if(!A||!A.exportStart){if(m)m.textContent='التصدير بيشتغل جوه التطبيق على الهاتف بس.';return}
      if(m)m.textContent='بيتصدّر بس اللي في القائمة دي: إعداداتك ومكانك وطريقة الحساب وحالة الأذكار والسبحة والمحطة وموضعك في القرآن. مفيش أي حاجة بتتبعت لأي مكان.';
      A.exportStart(exportPayload());
    }catch(e){if(m)m.textContent='مقدرتش أبدأ التصدير.'}
  };
  if($('#updchk'))$('#updchk').onclick=function(){
    var s=$('#upds');if(s)s.textContent='بنتحقق...';
    try{if(A&&A.checkUpdate)A.checkUpdate();else if(s)s.textContent='التحقق متاح جوه التطبيق بس'}catch(e){}
  };
  if($('#tvnow'))$('#tvnow').onclick=function(){var m=$('#tvmsg');if(A&&A.requestLocation){if(m)m.textContent='جارٍ تحديد موقعك...';A.requestLocation()}else if(m)m.textContent='متاح داخل التطبيق فقط'};
  if($('#fsx'))$('#fsx').style.display=fastCfg.on?'':'none';
  if($('#fix'))$('#fix').style.display=friCfg.on?'':'none';
  if($('#tvx'))$('#tvx').style.display=travelCfg.on?'':'none';


  $('#ded').onchange=function(){store.set('ded',this.value.trim())};
  $('#nm').onchange=function(){var n=this.value.replace(/\s+/g,' ').trim();if(!n){this.value=appName;return}setAppName(n)};
  $('#pcs').onclick=function(e){var c=e.target.dataset.c;if(!c)return;prevColor=c;store.set('prevColor',c);widgetSave();settings(v)};
  $('#pcv').oninput=function(){prevColor=this.value;store.set('prevColor',this.value);widgetSave()};
  function adhApply(){adhCfg={on:$('#adon').value==='1',m:+$('#adm').value,e:+$('#ade').value};$('#adx').style.display=adhCfg.on?'':'none';store.set('adh',adhCfg);scheduleAll()}
  ['#adon','#adm','#ade'].forEach(function(s){$(s).onchange=adhApply});$('#adx').style.display=adhCfg.on?'':'none';
  if(A){var msg=[];if(A.notificationsAllowed&&!A.notificationsAllowed())msg.push('الإشعارات غير مسموحة. فعّلها من إعدادات التطبيق.');if(A.batteryOk&&!A.batteryOk())msg.push('توفير البطارية قد يمنع الأذان. اضغط «استثناء التطبيق من توفير البطارية».');if(A.exactAlarmsAllowed&&!A.exactAlarmsAllowed())msg.push('التنبيهات الدقيقة غير مسموحة. قد يتأخر التنبيه قليلًا.');$('#perm').textContent=msg.join(' ');}
}

/* init */
if(A&&A.setDeclination)A.setDeclination(loc.lat,loc.lon);
scheduleAll();
render();
autoLocate(false);
try{if(A&&A.checkUpdateQuiet)A.checkUpdateQuiet()}catch(e){}
document.addEventListener('visibilitychange',function(){if(!document.hidden){autoLocate(false);try{if(A&&A.hasResume&&A.hasResume()&&!stack.length&&tab==='times'&&!document.getElementById('rsum'))render()}catch(e){}}});
window.__test={openSurah:openSurah,go:go,openCat:openCat,computeDay:computeDay,qiblaBearing:qiblaBearing,settings:function(){push('الإعدادات',settings)}};
})();
