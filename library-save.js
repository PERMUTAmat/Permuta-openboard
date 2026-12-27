/* Serialize autosaves in short, interruptible tasks. Keep the on-disk JSON format. */
'use strict';
(function(){
 const sliceSize=4096,batchSize=32768;
 function* stringParts(value){
  yield '"';
  for(let at=0;at<value.length;){let end=Math.min(value.length,at+sliceSize);if(end<value.length&&value.charCodeAt(end-1)>=0xd800&&value.charCodeAt(end-1)<=0xdbff)end--;yield JSON.stringify(value.slice(at,end)).slice(1,-1);at=end;}
  yield '"';
 }
 const normalize=(value,key)=>value&&typeof value==='object'&&typeof value.toJSON==='function'?value.toJSON(key):value;
 const omitted=value=>value===undefined||typeof value==='function'||typeof value==='symbol';
 function* parts(value,ancestors){
  if(value===null||omitted(value)){yield 'null';return;}
  if(typeof value==='string'){yield* stringParts(value);return;}
  if(typeof value!=='object'){yield JSON.stringify(value);return;}
  // Points and other small flat records are safe bounded JSON islands. Avoid
  // a generator turn for every coordinate, without stringifying large images.
  const keys=Object.keys(value);
  if(!Array.isArray(value)&&typeof value.toJSON!=='function'&&keys.length<=16&&keys.every(k=>k.length<=128&&(value[k]===null||typeof value[k]!=='object')&&(typeof value[k]!=='string'||value[k].length<=1024))&&keys.reduce((n,k)=>n+k.length+(typeof value[k]==='string'?value[k].length:32),0)<=4096){yield JSON.stringify(value);return;}
  if(ancestors.has(value))throw new TypeError('Circular library');ancestors.add(value);
  try{
   if(Array.isArray(value)){yield '[';for(let i=0;i<value.length;i++){if(i)yield ',';yield* parts(normalize(value[i],String(i)),ancestors);}yield ']';}
   else{yield '{';let first=true;for(const key of keys){const item=normalize(value[key],key);if(omitted(item))continue;if(!first)yield ',';first=false;yield* stringParts(key);yield ':';yield* parts(item,ancestors);}yield '}';}
  }finally{ancestors.delete(value);}
 }
 window.permutaSerializeLibrary=async function(value,valid=()=>true,yieldTask=()=>new Promise(r=>setTimeout(r,0))){
  const chunks=[],buffer=[];let length=0,start=performance.now();
  for(const part of parts(normalize(value,''),new Set())){
   if(length&&length+part.length>65536){chunks.push(buffer.join(''));buffer.length=0;length=0;}
   buffer.push(part);length+=part.length;
   if(length>=batchSize){chunks.push(buffer.join(''));buffer.length=0;length=0;}
   if(performance.now()-start>=3){await yieldTask();if(!valid())return null;start=performance.now();}
  }
  if(!valid())return null;if(buffer.length)chunks.push(buffer.join(''));return chunks;
 };
})();
