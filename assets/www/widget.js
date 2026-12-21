(function(){
var W=900,H=420;
var THEMES=[
 ['أخضر ملكي','#0b3d2e','#13614b','#e0b856','#f4f1e6'],
 ['ليل أزرق','#0a1a3a','#16336b','#f2c14e','#eef3ff'],
 ['ذهبي فاتح','#f6e7b8','#e0b856','#5a3d00','#3a2a00'],
 ['بنفسجي','#2b1055','#5b2a96','#f0c75e','#f5eeff'],
 ['فيروزي','#07494f','#0f8a8f','#ffe08a','#effffe'],
 ['بني تراثي','#3b2412','#7a4a24','#e8c27a','#fbf1e0'],
 ['أبيض ناصع','#ffffff','#e3efe9','#0b6b52','#0b3d2e'],
 ['أسود وذهبي','#0d0d0d','#2a2a2a','#e0b856','#f4f1e6'],
 ['وردي هادئ','#5a1f3a','#a1426c','#ffd9a0','#fff1f6']];
var PATTERNS=[['none','بدون'],['khatam','نجوم ثمانية'],['arches','أقواس'],['crescents','أهلة ونجوم'],['lattice','شبكة هندسية'],['skyline','قباب ومآذن'],['rosettes','وردات'],['arabesque','أغصان متموجة'],['octagons','مثمنات']];
var FONTS=[['sans','النظام'],['serif','نسخ النظام'],['amiriq','أميري قرآن'],['amiri','أميري'],['ruqaa','رقعة'],['katibeh','كتيبة'],['lalezar','لالزار'],['schez','شهرزاد']];
var CSSFONT={sans:'sans-serif',serif:'serif',amiriq:'AmiriQuran',amiri:'WAmiri',ruqaa:'WRuqaa',katibeh:'WKatibeh',lalezar:'WLalezar',schez:'WSchez'};
var DEFAULT={t:0,bg1:THEMES[0][1],bg2:THEMES[0][2],accent:THEMES[0][3],text:THEMES[0][4],pattern:'khatam',alpha:0.16,font:'amiri'};

function rgba(hex,a){var n=parseInt(hex.slice(1),16);return 'rgba('+(n>>16&255)+','+(n>>8&255)+','+(n&255)+','+a+')'}
function rr(c,x,y,w,h,r){c.beginPath();c.moveTo(x+r,y);c.arcTo(x+w,y,x+w,y+h,r);c.arcTo(x+w,y+h,x,y+h,r);c.arcTo(x,y+h,x,y,r);c.arcTo(x,y,x+w,y,r);c.closePath()}
function poly(c,cx,cy,pts,rot){c.beginPath();pts.forEach(function(p,i){var a=p[0]+rot,r=p[1],x=cx+r*Math.cos(a),y=cy+r*Math.sin(a);i?c.lineTo(x,y):c.moveTo(x,y)});c.closePath()}
function starPts(n,R,r){var p=[];for(var i=0;i<2*n;i++)p.push([-Math.PI/2+i*Math.PI/n,i%2?r:R]);return p}
function ngon(n,R){var p=[];for(var i=0;i<n;i++)p.push([-Math.PI/2+i*2*Math.PI/n,R]);return p}

var PAT={
 khatam:function(c,s){c.lineWidth=2.5;for(var y=0,j=0;y<H+90;y+=90,j++)for(var x=(j%2?45:0);x<W+90;x+=90){poly(c,x,y,starPts(8,36,26),0);c.stroke();poly(c,x+45,y+45,ngon(4,10),Math.PI/4);c.stroke()}},
 arches:function(c,s){c.lineWidth=3;for(var y=-20,j=0;y<H+120;y+=70,j++)for(var x=(j%2?45:0)-90;x<W+90;x+=90){c.beginPath();c.moveTo(x,y+110);c.lineTo(x,y+60);c.bezierCurveTo(x,y+30,x+30,y+8,x+45,y-4);c.bezierCurveTo(x+60,y+8,x+90,y+30,x+90,y+60);c.lineTo(x+90,y+110);c.stroke();c.beginPath();c.arc(x+45,y+52,6,0,7);c.stroke()}},
 crescents:function(c,s){for(var y=30,j=0;y<H+60;y+=100,j++)for(var x=(j%2?55:0)+20;x<W+60;x+=110){c.beginPath();c.arc(x,y,20,0,7);c.arc(x+8,y-2,17,0,7,true);c.fill('evenodd');poly(c,x+55,y+50,starPts(5,10,4),0);c.fill()}},
 lattice:function(c,s){c.lineWidth=2.5;for(var k=-H;k<W+H;k+=70){c.beginPath();c.moveTo(k,0);c.lineTo(k+H,H);c.stroke();c.beginPath();c.moveTo(k+H,0);c.lineTo(k,H);c.stroke()}for(var y=0;y<H+70;y+=70)for(var x=0;x<W+70;x+=70){c.beginPath();c.arc(x,y,6,0,7);c.stroke();poly(c,x+35,y+35,ngon(4,9),Math.PI/4);c.fill()}},
 skyline:function(c,s){
  function dome(cx,b,w,h){c.beginPath();c.moveTo(cx-w/2,b);c.bezierCurveTo(cx-w/2,b-h*1.15,cx+w/2,b-h*1.15,cx+w/2,b);c.closePath();c.fill();c.fillRect(cx-1.5,b-h*0.95-16,3,18)}
  function minaret(cx,b,h){c.fillRect(cx-9,b-h,18,h);c.fillRect(cx-14,b-h*0.72,28,6);c.beginPath();c.moveTo(cx-10,b-h);c.lineTo(cx,b-h-32);c.lineTo(cx+10,b-h);c.fill()}
  var b=H;c.fillRect(0,b-34,W,34);
  dome(450,b-34,230,105);dome(330,b-34,100,50);dome(570,b-34,100,50);dome(150,b-34,150,66);dome(750,b-34,150,66);
  minaret(235,b-34,150);minaret(665,b-34,150);minaret(40,b-34,100);minaret(860,b-34,100);
  for(var i=0;i<14;i++){var x=(i*137)%W,y=18+(i*53)%150;poly(c,x,y,starPts(5,6+(i%3)*2,2.5),0);c.fill()}
  c.beginPath();c.arc(820,60,26,0,7);c.arc(832,54,22,0,7,true);c.fill('evenodd')},
 rosettes:function(c,s){c.lineWidth=2;var r=34;for(var j=0;j<H/(r*0.87)+2;j++)for(var i=-1;i<W/r+2;i++){var x=i*r+(j%2?r/2:0),y=j*r*0.866;c.beginPath();c.arc(x,y,r,0,7);c.stroke()}},
 arabesque:function(c,s){c.lineWidth=3;for(var y=20,j=0;y<H+40;y+=62,j++){c.beginPath();for(var x=0;x<=W;x+=6){var yy=y+20*Math.sin(x/48+j*1.3);x?c.lineTo(x,yy):c.moveTo(x,yy)}c.stroke();for(var x2=0;x2<W;x2+=96){var ph=x2/48+j*1.3;if(Math.sin(ph)>0.9||true){var px=x2+24*(1.2),py=y+20*Math.sin(px/48+j*1.3);c.beginPath();c.ellipse(px,py-12,5,10,0,0,7);c.stroke()}}}},
 octagons:function(c,s){c.lineWidth=2.5;var sd=34,d=sd*(1+Math.SQRT2),R=sd/(2*Math.sin(Math.PI/8));for(var j=-1;j<H/d+2;j++)for(var i=-1;i<W/d+2;i++){poly(c,i*d,j*d,ngon(8,R),Math.PI/8);c.stroke();poly(c,i*d+d/2,j*d+d/2,ngon(4,sd/Math.SQRT2),Math.PI/4);c.stroke()}}
};

function draw(cv,st,w,h){
  W=w||900;H=h||420;var K=Math.min(1,H/420*1.0);if(H<300)K=H/420*1.6;
  cv.width=W;cv.height=H;var c=cv.getContext('2d');c.clearRect(0,0,W,H);
  c.save();rr(c,0,0,W,H,48*K);c.clip();
  var g=c.createLinearGradient(0,0,W,H);g.addColorStop(0,st.bg1);g.addColorStop(1,st.bg2);c.fillStyle=g;c.fillRect(0,0,W,H);
  if(st.pattern&&PAT[st.pattern]){c.save();c.strokeStyle=rgba(st.accent,st.alpha);c.fillStyle=rgba(st.accent,st.alpha);PAT[st.pattern](c,st);c.restore()}
  c.restore();
  c.strokeStyle=rgba(st.accent,0.75);c.lineWidth=4*K+1;rr(c,9*K,9*K,W-18*K,H-18*K,40*K);c.stroke();
  c.strokeStyle=rgba(st.accent,0.35);c.lineWidth=2;rr(c,20*K,20*K,W-40*K,H-40*K,30*K);c.stroke();
}
window.WG={THEMES:THEMES,PATTERNS:PATTERNS,FONTS:FONTS,CSSFONT:CSSFONT,DEFAULT:DEFAULT,draw:draw};
})();
