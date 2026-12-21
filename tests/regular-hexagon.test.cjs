const test=require('node:test'),assert=require('node:assert/strict'),G=require('../geometry-core');
test('ready-made hexagon has six equal sides and 120 degree angles for wide, tall and reverse drags',()=>{
 for(const [a,b] of [[{x:0,y:0},{x:400,y:90}],[{x:500,y:600},{x:430,y:100}],[{x:-60,y:30},{x:160,y:250}]]){
  const s=G.shape('hexagon',a,b),p=s.points;assert.equal(p.length,6);assert.equal(s.closed,true);
  const lengths=p.map((v,i)=>G.distance(v,p[(i+1)%6]));for(const n of lengths)assert(Math.abs(n-lengths[0])<1e-7);
  for(let i=0;i<6;i++)assert(Math.abs(G.interiorAngle(p,i)-120)<1e-7);
 }
});
