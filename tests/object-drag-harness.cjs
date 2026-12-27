(async()=>{try{
 const check=(x,m)=>{if(!x)throw Error(m)},wait=ms=>new Promise(r=>setTimeout(r,ms)),frame=()=>new Promise(requestAnimationFrame);await wait(200);
 const root=await PermutaStudy.create([new File([await(await fetch('/interop.pdf')).arrayBuffer()],'Drag.pdf',{type:'application/pdf'})]);
 const image=document.createElement('canvas');image.width=image.height=128;const ic=image.getContext('2d');ic.fillStyle='#4567ab';ic.fillRect(0,0,128,128);ic.fillStyle='#fdcc45';ic.fillRect(10,10,90,90);const img=new Image();img.src=image.toDataURL();await img.decode();imageCache.set(img.src,img);
 const shape=(x,y,w=160)=>({id:uid(),type:'shape',shape:G.shape('triangle',{x,y},{x:x+w,y:y+150}),size:3,color:'#378e72',opacity:.8,fillEnabled:true,fillColor:'#378e72',fillOpacity:.65});
 const results=[];let readbacks=0,papers=0;const oldRead=CanvasRenderingContext2D.prototype.getImageData,oldPaper=paintPaper;
 CanvasRenderingContext2D.prototype.getImageData=function(...a){if(gesture?.kind==='move')readbacks++;return oldRead.apply(this,a)};paintPaper=function(...a){papers++;return oldPaper(...a)};
 function compareComposition(){const p=objectMovePresentation;check(p,'compositor not active');const expected=document.createElement('canvas'),actual=document.createElement('canvas');for(const c of [expected,actual]){c.width=board.width;c.height=board.height}
 const e=expected.getContext('2d');paintPaper(e,W,H,book.view,book,DPR);setup(e);drawVisibleObjects(e,{x:-book.view.x/book.view.z,y:-book.view.y/book.view.z,w:W/book.view.z,h:H/book.view.z});
 const a=actual.getContext('2d');a.drawImage(board,0,0);a.save();setup(a);clipPages(a);a.setTransform(1,0,0,1,0,0);a.drawImage(p.sprite,p.r.x+(gesture.last.x-p.origin.x)*book.view.z*DPR,p.r.y+(gesture.last.y-p.origin.y)*book.view.z*DPR);a.restore();a.drawImage(p.upper,p.upperX,p.upperY);
 const ea=oldRead.call(e,0,0,expected.width,expected.height).data,aa=oldRead.call(a,0,0,actual.width,actual.height).data;let bad=0,max=0;for(let i=0;i<ea.length;i++){const d=Math.abs(ea[i]-aa[i]);max=Math.max(max,d);if(d>4)bad++}check(bad/ea.length<.001,'composition differs '+JSON.stringify({bad,max,channels:ea.length}));return{bad,max};}
 try{for(const mode of ['board','pdf','scratch-half','scratch-full','note-half','note-full']){
 if(PermutaStudy.session)PermutaStudy.closeNote();if(mode==='pdf'){openBook(root)}else if(mode==='board'){const b=defaultBook('Drag regression');library.books.push(b);openBook(b)}else{openBook(root);fitPage(0);if(mode.startsWith('scratch'))PermutaStudy.scratch(0);else{PermutaStudy.arm();PermutaStudy.anchor({x:100,y:100})}if(mode.endsWith('full'))document.querySelector('[data-note-maximize]').click()}
 await wait(200);over.setPointerCapture=()=>{};book.view={x:0,y:0,z:1};book.bg='#ffffff';book.grid='hexagonal';if(mode!=='pdf')book.pageFormat=mode==='note-half'?'A4':'infinite';book.pageCount=1;setTool('select');
 for(const kind of ['shape','image','stroke']){const object=kind==='shape'?shape(130,130):kind==='image'?{id:uid(),type:'image',src:img.src,x:130,y:130,w:160,h:150,opacity:.9}:{id:uid(),type:'stroke',pen:'ballpoint',color:'#262626',opacity:1,size:3,points:Array.from({length:1500},(_,i)=>({x:130+i*.1,y:200+Math.sin(i*.03)*50,p:.6}))};
 // The unselected translucent object above must keep its z-order during translation.
 currentLayer().objects=[shape(80,90,200),object,shape(230,150,100)];reindex();selected=new Set([object.id]);selectionUI();render();renderOverlay();await frame();
 checkpoint();const before=objectBounds(selectedObjects()[0]),r=over.getBoundingClientRect(),event=(x,y)=>({pointerId:919,pointerType:'pen',clientX:r.left+book.view.x+x*book.view.z,clientY:r.top+book.view.y+y*book.view.z,buttons:1,pressure:.6,timeStamp:performance.now(),preventDefault(){}});gesture={kind:'move',id:919,last:{x:200,y:200}};papers=0;readbacks=0;const count=objectMoveStats.captures;
 for(let i=1;i<=24;i++){move(event(200+i*2,200+i));await frame()}
 check(objectMoveStats.captures>=count+1&&objectMoveStats.captures<=count+2,'scene recaptured during drag '+JSON.stringify({mode,kind,before:count,stats:objectMoveStats,papers,gesture:gesture?.kind,fullSceneFrame}));check(papers<=4,'background repainted per input');check(readbacks===0,'GPU readback during drag');const pixels=compareComposition();
 up({...event(260,230),type:'pointerup',buttons:0});await frame();const after=objectBounds(currentLayer().objects.find(o=>o.id===object.id));check(Math.abs(after.x-before.x-60)<.01&&Math.abs(after.y-before.y-30)<.01,'endpoint drift '+JSON.stringify({mode,kind,before,after,view:book.view}));check(!objectMovePresentation&&!document.querySelector('[data-compositor-drag]')&&over.style.opacity!=='0','presentation leaked');
 restore(history,future);await frame();const undo=objectBounds(currentLayer().objects.find(o=>o.id===object.id));check(Math.abs(undo.x-before.x)<.01,'undo drift');restore(future,history);await frame();
 results.push({mode,kind,pixels});
 }
 // An unrelated scene update or resize must return to the normal renderer safely.
 const o=currentLayer().objects.at(-1);selected=new Set([o.id]);selectionUI();gesture={kind:'move',id:919,last:{x:100,y:100}};const r=over.getBoundingClientRect();move({pointerId:919,pointerType:'pen',clientX:r.left+110,clientY:r.top+110,buttons:1,pressure:.6,preventDefault(){}});await frame();invalidate();await frame();check(!objectMovePresentation,'external invalidation left stale scene');finish();await frame();
 }
 }finally{paintPaper=oldPaper;CanvasRenderingContext2D.prototype.getImageData=oldRead}
 await fetch('/test-result',{method:'POST',body:'PASS object drag '+JSON.stringify({cases:results.length,composition:results,penGeometryUnchanged:true})});
 }catch(e){await fetch('/test-result',{method:'POST',body:'FAIL '+e.stack})}})();
