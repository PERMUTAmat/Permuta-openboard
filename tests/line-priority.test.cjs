const test=require('node:test'),assert=require('node:assert/strict'),G=require('../geometry-core');
test('slightly bent diagonal strokes become lines before curve fitting, in either direction',()=>{
 for(const angle of [0,.6,1.4,2.5])for(const n of [8,40,130]){
  const ps=Array.from({length:n},(_,i)=>{const t=i/(n-1),x=t*240,y=7*Math.sin(2*Math.PI*t)+1.2*Math.sin(i*3);return{x:100+x*Math.cos(angle)-y*Math.sin(angle),y:100+x*Math.sin(angle)+y*Math.cos(angle)}});
  for(const input of [ps,[...ps].reverse()]){
   const shape=G.recognize(input,{curves:true});assert.equal(shape?.kind,'line');assert.equal(G.recognizeCurve(input),null);
   assert.deepEqual(shape.points,[input[0],input.at(-1)]);
  }
 }
});
test('deliberate broad arches remain curves',()=>{
 const ps=Array.from({length:100},(_,i)=>{const t=i/99;return{x:t*240,y:85*Math.sin(Math.PI*t)}});
 assert.equal(G.recognizeLine(ps),null);assert.equal(G.recognize(ps,{curves:true})?.curve,true);
});
