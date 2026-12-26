const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs'),path=require('node:path'),vm=require('node:vm');
function setup(){
 const source=fs.readFileSync(path.join(__dirname,'../app.js'),'utf8');
 let now=0,id=0;const jobs=new Map();
 const context={viewLocked:false,performance:{now:()=>now},window:{PermutaAndroid:{}},document:{hidden:false},panSensitivity:1.5,panInertia:true,panInertiaIntensity:40,book:{view:{x:0,y:0}},gesture:null,active:null,pinch:null,pointers:new Set(),maybeAppendPage(){},changed(){},invalidate(){},$:()=>({hidden:false,open:false}),requestAnimationFrame:fn=>{jobs.set(++id,fn);return id},cancelAnimationFrame:key=>jobs.delete(key)};
 const code=source.slice(source.indexOf('let panInertiaFrame=0'),source.indexOf("document.addEventListener('pointerdown',stopPanInertia"));
 vm.createContext(context);vm.runInContext(code+';globalThis.api={newPanMotion,recordPanMotion,panReleaseVelocity,startPanInertia,stopPanInertia,state:()=>({session:panInertiaSession,gesture,view:book.view})}',context);
 return {api:context.api,context,tick(time){now=time;const pending=[...jobs.values()];jobs.clear();for(const fn of pending)fn(now)}};
}
function drag(api,{angle=0,speed=1,hz=120,duration=160,jitter=0}={}){
 const g={last:{x:0,y:0},panMotion:api.newPanMotion({timeStamp:0})};
 for(let time=1000/hz;time<duration+.001;time+=1000/hz){const e={timeStamp:time,clientX:Math.cos(angle)*speed*time+jitter*Math.sin(time*2),clientY:Math.sin(angle)*speed*time+jitter*Math.cos(time*2),pointerType:'touch'};api.recordPanMotion(g,e);g.last={x:e.clientX,y:e.clientY}}
 return g;
}
test('release follows 384 directions/speeds/event-rate combinations without sideways rebounds',()=>{
 const {api}=setup();let count=0;
 for(const hz of [30,60,120,240])for(const speed of [.4,.8,1.2])for(let i=0;i<32;i++){
  const angle=i*Math.PI/16,g=drag(api,{angle,speed,hz,duration:200}),v=api.panReleaseVelocity(g.panMotion,{timeStamp:g.panMotion.time+1});
  assert.ok(v,`no fling at ${hz} Hz, ${speed}, ${i}`);
  assert.ok(v.vx*Math.cos(angle)+v.vy*Math.sin(angle)>0,'reversed direction');
  const deviation=Math.abs(v.vx*Math.sin(angle)-v.vy*Math.cos(angle))/Math.hypot(v.vx,v.vy);
  assert.ok(deviation<.13,'lateral deflection');
  assert.ok(g.panMotion.samples.length<30,'unbounded event buffer');count++;
 }
 assert.equal(count,384);
});
test('32 ms pause cancels fling, including stationary sensor noise',()=>{
 const {api}=setup();
 for(const pause of [32,40,50,80,120])for(const noisy of [false,true]){
  const g=drag(api),end=g.panMotion.time,origin={...g.last};
  if(noisy)for(let dt=4;dt<=pause;dt+=4){const e={timeStamp:end+dt,clientX:origin.x+.18*Math.sin(dt),clientY:origin.y+.18*Math.cos(dt),pointerType:'touch'};api.recordPanMotion(g,e);g.last={x:e.clientX,y:e.clientY}}
  assert.equal(api.panReleaseVelocity(g.panMotion,{timeStamp:end+pause}),null,`pause ${pause}, noise ${noisy}`);
 }
});
test('brief braking smoothly reduces momentum instead of launching old velocity',()=>{
 const {api}=setup(),g=drag(api),time=g.panMotion.time;
 const speeds=[1,12,24,31].map(pause=>{const v=api.panReleaseVelocity(g.panMotion,{timeStamp:time+pause});return v?Math.hypot(v.vx,v.vy):0});
 for(let i=1;i<speeds.length;i++)assert.ok(speeds[i]<speeds[i-1]);
});
test('tiny gestures and stale samples never fling',()=>{
 const {api}=setup();for(const duration of [4,8,16,20]){const g=drag(api,{speed:.2,duration,hz:240});assert.equal(api.panReleaseVelocity(g.panMotion,{timeStamp:duration+1}),null)}
});
test('a deliberate last direction change does not fling in the old direction',()=>{
 const {api}=setup(),g=drag(api,{speed:1,duration:120});let time=g.panMotion.time;
 for(let i=1;i<=4;i++){const e={timeStamp:time+i*8,clientX:120-i*18,clientY:0,pointerType:'touch'};api.recordPanMotion(g,e);g.last={x:e.clientX,y:e.clientY}}
 const v=api.panReleaseVelocity(g.panMotion,{timeStamp:time+33});assert.ok(v&&v.vx<0);assert.equal(v.vy,0);
});
test('inertia has equal displacement at 60/90/120 Hz and a new touch stops it',()=>{
 const distances=[];
 for(const hz of [60,90,120]){const {api,context,tick}=setup(),g=drag(api);api.startPanInertia(g.panMotion,{timeStamp:g.panMotion.time+1});for(let time=1000/hz;time<=300+.001;time+=1000/hz)tick(time);distances.push(api.state().view.x);context.pointers.add(1);const x=api.state().view.x;tick(316);assert.equal(api.state().session,null);assert.equal(api.state().view.x,x)}
 assert.ok(Math.max(...distances)-Math.min(...distances)<.001);
});
test('no motion while held, no animation after long frame suspension',()=>{
 const {api,context,tick}=setup(),g=drag(api);for(let i=0;i<10;i++)tick(i*16);assert.equal(api.state().view.x,0);
 context.pointers.add(1);api.startPanInertia(g.panMotion,{timeStamp:g.panMotion.time+1});tick(170);assert.equal(api.state().session,null);assert.equal(api.state().view.x,0);
 context.pointers.clear();api.startPanInertia(g.panMotion,{timeStamp:g.panMotion.time+1});tick(1000);assert.equal(api.state().session,null);assert.equal(api.state().view.x,0);
});

test('PDF and board share the same inertia calculation with independent navigation preferences',()=>{
 const normal=setup(),pdf=setup(),values={panSensitivity:1.5,panInertia:true,panInertiaIntensity:40};pdf.context.book.pdfStudy={};pdf.context.window.PermutaStudy={navigation:b=>b.pdfStudy?values:null};
 const g1=drag(normal.api,{angle:Math.PI/2}),g2=drag(pdf.api,{angle:Math.PI/2});normal.api.startPanInertia(g1.panMotion,{timeStamp:g1.panMotion.time+1});pdf.api.startPanInertia(g2.panMotion,{timeStamp:g2.panMotion.time+1});
 for(let time=16;time<=600;time+=16){normal.tick(time);pdf.tick(time)}assert.ok(Math.abs(normal.context.book.view.y-pdf.context.book.view.y)<.0001);
 pdf.api.stopPanInertia();normal.api.stopPanInertia();values.panSensitivity=3;const g3=drag(pdf.api,{angle:Math.PI/2});assert.ok(Math.abs(g3.panMotion.y-g2.panMotion.y*2)<.0001);assert.equal(normal.context.panSensitivity,1.5);values.panInertia=false;pdf.api.startPanInertia(g3.panMotion,{timeStamp:g3.panMotion.time+1});assert.equal(pdf.api.state().session,null);
});
