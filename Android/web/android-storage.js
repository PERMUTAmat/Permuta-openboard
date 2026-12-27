/* Native private storage and system document export. Loaded before the app. */
'use strict';
(function(){
 const native=window.PermutaAndroid,originalFetch=window.fetch.bind(window);let failedRead=false;
 if(!native)return;
 const pendingWrites=new Map();let writeId=0;
 window.permutaStorageDone=(token,result)=>{const resolve=pendingWrites.get(token);if(resolve){pendingWrites.delete(token);resolve(result)}};
 function writeAsync(content){if(typeof native.writeStateAsync!=='function')return Promise.resolve(JSON.parse(native.writeState(content)));return new Promise((resolve,reject)=>{const token=String(++writeId);pendingWrites.set(token,resolve);try{native.writeStateAsync(token,content)}catch(error){pendingWrites.delete(token);reject(error)}})}
 if(typeof native.beginStateChunks==='function')window.permutaWriteStateParts=async function(chunks){
  if(failedRead)return new Response('',{status:500});
  const token='save-'+(++writeId),length=chunks.reduce((n,s)=>n+s.length,0);
  try{
   if(!native.beginStateChunks(token,length))throw Error('Falha ao preparar salvamento.');
   let start=performance.now();
   for(const chunk of chunks){
    while(!document.hidden&&typeof saveInputBusy==='function'&&saveInputBusy())await new Promise(r=>setTimeout(r,50));
    if(!native.appendStateChunks(token,chunk))throw Error('Falha ao enviar salvamento.');
    if(performance.now()-start>=3){await new Promise(r=>setTimeout(r,0));start=performance.now();}
   }
   const result=await new Promise((resolve,reject)=>{pendingWrites.set(token,resolve);try{native.finishStateChunks(token)}catch(e){pendingWrites.delete(token);reject(e)}});
   if(result.error)throw Error(result.error);return new Response(JSON.stringify(result),{status:200});
  }catch(e){pendingWrites.delete(token);native.cancelStateChunks(token);return new Response(JSON.stringify({error:e.message}),{status:500});}
 };

 window.fetch=async function(input,options={}){const url=new URL(typeof input==='string'?input:input.url,location.href);if(url.origin!==location.origin||url.pathname!=='/api/state')return originalFetch(input,options);
  try{let result;if((options.method||'GET').toUpperCase()==='PUT'){if(failedRead)throw Error('Preserve os dados: o salvamento está bloqueado.');result=await writeAsync(String(options.body||''))}else{result=JSON.parse(native.readState());if(result.error)failedRead=true}if(result.error)throw Error(result.error);return new Response(JSON.stringify(result),{status:200,headers:{'Content-Type':'application/json'}})}catch(error){if(failedRead)alert(error.message);return new Response(JSON.stringify({error:error.message}),{status:500})}
 };
 window.androidExport=async function(data,name,type){const blob=new Blob([data],{type:type||'application/json'});if(native.beginExportChunks){const token='out-'+Date.now();if(!native.beginExportChunks(token))throw Error('Falha ao preparar exportação.');for(let at=0;at<blob.size;at+=1048576){const encoded=await new Promise((resolve,reject)=>{const reader=new FileReader();reader.onload=()=>resolve(reader.result.split(',')[1]);reader.onerror=reject;reader.readAsDataURL(blob.slice(at,at+1048576))});if(!native.appendExportChunks(token,encoded))throw Error('Falha ao preparar exportação.')}native.finishExportChunks(token,name,type||'application/json');return;}const src=await new Promise((resolve,reject)=>{const reader=new FileReader();reader.onload=()=>resolve(reader.result);reader.onerror=reject;reader.readAsDataURL(blob)});native.exportFile(name,type||'application/json',src.slice(src.indexOf(',')+1))};
})();
