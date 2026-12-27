(async()=>{try{
 const wait=ms=>new Promise(r=>setTimeout(r,ms)),check=(v,m)=>{if(!v)throw Error(m)};await wait(200);await fetch('/test-progress',{method:'POST',body:'Starting PDF scroll regression'});
 const bytes=await(await fetch('/large.pdf')).arrayBuffer();await importDocumentFile(new File([bytes],'Rolagem.pdf',{type:'application/pdf'}));const root=book;await fetch('/test-progress',{method:'POST',body:'PDF created'});fitPage(0);over.setPointerCapture=()=>{};autoShape=false;setTool('pen');selected.clear();
 for(let i=0;i<100&&PermutaPdfPages.stats().running;i++)await wait(20);
 const p=PermutaStudy.pages(root)[0],start=screen({x:p.x+100,y:p.y+100}),r=over.getBoundingClientRect();
 const e=(i)=>({pointerId:711,pointerType:'pen',button:0,buttons:1,pressure:.6,clientX:r.left+start.x+i*2,clientY:r.top+start.y+i,timeStamp:performance.now(),preventDefault(){}});
 await fetch('/test-progress',{method:'POST',body:'PDF settled'});const before=currentLayer().objects.length;down(e(0));check(active?.type==='stroke','pen did not start');
 let ready=false;const raster=PermutaPdfPages.request(root.pdfStudy.documents[0],2,2200,0).then(c=>{ready=true;return c});await wait(140);await fetch('/test-progress',{method:'POST',body:'Pen held; raster deferred='+!ready});check(!ready,'new PDF raster work ran during pen input');
 for(let i=1;i<=15;i++)move(e(i));up({...e(16),type:'pointerup',buttons:0,pressure:0});await fetch('/test-progress',{method:'POST',body:'Pen released '+JSON.stringify({active:!!active,gesture:gesture?.kind,stats:PermutaPdfPages.stats()})});await raster;await fetch('/test-progress',{method:'POST',body:'Raster resumed'});
 check(currentLayer().objects.length===before+1&&currentLayer().objects.at(-1).points.length>=15,'PDF scheduling lost pen samples');
 const target=PermutaStudy.pages(root)[1];fitPage(1);await PermutaPdfPages.prepareRect(root,target,2400);render();
 const c=renderExportPage(target,1200),data=c.getContext('2d').getImageData(0,0,c.width,c.height).data;let dark=0;for(let i=0;i<data.length;i+=4)if(data[i]<80&&data[i+1]<80&&data[i+2]<80)dark++;
 check(dark>100,'final PDF quality/content did not return');check(PermutaPdfPages.stats().queued<20,'unbounded raster queue');
 await fetch('/test-result',{method:'POST',body:'PASS PDF raster work yields to actual pen gesture; all stroke samples preserved; full-resolution page and exported text return after movement; bounded queue '+JSON.stringify(PermutaPdfPages.stats())});
 }catch(e){await fetch('/test-result',{method:'POST',body:'FAIL '+e.stack})}})();
