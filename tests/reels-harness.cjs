(async()=>{try{
 const check=(v,m)=>{if(!v)throw Error(m)},wait=ms=>new Promise(r=>setTimeout(r,ms)),frame=()=>new Promise(requestAnimationFrame),close=async promise=>{$('#modal').close('ok');await promise};
 await wait(200);const baseline=defaultBook('Untouched infinite');library.books.push(baseline);openBook(baseline);
 const pending=newBook();await wait(20);const selector=$('#paperFormat');check(!!selector.querySelector('option[value=reels]'),'Reels option missing');
 selector.value='reels';selector.dispatchEvent(new Event('change'));check($('#paperOrientation').disabled&&$('#paperFlow').disabled,'Reels exposes orientation/horizontal flow');
 $('#paperHex').value='#ffffff';$('#paperPattern').value='hexagonal';await close(pending);await frame();
 const reel=book;check(isReels()&&book.pageFormat==='reels','creation lost format');check(book.pageFlow==='vertical'&&book.pageOrientation==='portrait','invalid Reels orientation');
 check(Math.abs(W/H-9/16)<.0001,'recording viewport is not 9:16');check(Math.abs(H/book.view.z-1920)<.2,'100% does not show 1920 world units');render();check($('#zoomValue').textContent==='100%','initial displayed zoom not 100%');
 const minimum=book.view.z;zoomAt(W/2,H/2,.01);check(book.reelsZoom===1&&Math.abs(book.view.z-minimum)<1e-8,'zoom below 100%');check($('#zoomOut').disabled,'minus button enabled at minimum');
 for(let i=0;i<12;i++)over.dispatchEvent(new WheelEvent('wheel',{ctrlKey:true,deltaY:150,bubbles:true,cancelable:true}));render();check(book.reelsZoom===1&&$('#zoomValue').textContent==='100%','Ctrl+wheel escaped minimum');
 const obsScaleX=1080/W,obsScaleY=1920/H;check(Math.abs(obsScaleX/obsScaleY-1)<.0001,'OBS crop requires distortion/letterbox');
 for(const [x,y]of [[8,8],[W-8,8],[8,H-8],[W-8,H-8]]){const px=ctx.getImageData(Math.floor(x*DPR),Math.floor(y*DPR),1,1).data;check(!(px[0]===213&&px[1]===218&&px[2]===215),'dead gray inside minimum frame')}
 zoomAt(W/2,H/2,2);render();check($('#zoomValue').textContent==='200%'&&!$('#zoomOut').disabled,'relative zoom label');$('#zoomValue').click();render();check($('#zoomValue').textContent==='100%'&&book.reelsZoom===1,'100% button failed');
 const settings=openSettings();await wait(20);const zoomInput=document.querySelector('[name=currentZoom]');check(zoomInput.min==='100'&&zoomInput.value==='100','settings minimum');$('#modal').close('cancel');await settings;
 check(Math.abs(book.view.z-W/1080)<1e-8&&Math.abs(book.view.x)<1e-8,'initial width is not fitted');check(pageRects().length===0&&!pageSpec(book),'Reels materialized finite pages');
 const canvasSize=board.width*board.height;over.setPointerCapture=()=>{};autoShape=false;recognizeCurves=false;
 const ev=(x,y,type='mouse',id=995)=>{const r=over.getBoundingClientRect();return{pointerId:id,pointerType:type,button:0,buttons:1,pressure:.6,clientX:r.left+x,clientY:r.top+y,timeStamp:performance.now(),preventDefault(){}}};
 function locked(label){check(Math.abs(book.view.x-(W-1080*book.view.z)/2)<1e-7,'horizontal escape '+label);check(book.view.y<=0,'scrolled above start '+label)}
 // Exercise the same pointer handlers as Space/mouse, hand, touch, wheel and inertia.
 setTool('hand');down(ev(W*.5,H*.5));for(let i=1;i<=8;i++)move(ev(W*.5+i*50,H*.5-i*35));up({...ev(W*.5+400,H*.5-280),buttons:0});stopPanInertia();locked('hand');check(book.view.y<0,'vertical pointer pan blocked');
 const y=book.view.y;over.dispatchEvent(new WheelEvent('wheel',{deltaY:320,deltaX:120,bubbles:true,cancelable:true}));locked('wheel');
 if(desktopPenCursorEnabled()){const z=book.view.z;over.dispatchEvent(new WheelEvent('wheel',{deltaY:-120,bubbles:true,cancelable:true}));check(book.view.z>z,'Windows plain wheel did not zoom');const scrollY=book.view.y;over.dispatchEvent(new WheelEvent('wheel',{shiftKey:true,deltaY:320,bubbles:true,cancelable:true}));check(book.view.y===scrollY-320,'Windows Shift+wheel did not scroll')}else check(book.view.y===y-320,'non-Windows wheel scrolling changed');
 const beforeZoom=book.view.z;zoomAt(W*.17,H*.3,1.5);locked('zoom');check(book.view.z>beforeZoom,'zoom disabled');
 book.view.x+=5000;book.view.y=500;invalidate();locked('invalid view');check(book.view.y===0,'top limit not enforced');
 book.view.y=-1e7;invalidate();await frame();locked('deep scroll');check(board.width*board.height===canvasSize,'infinite canvas allocation');check(pageRects().length===0&&book.pageCount===1,'deep scroll creates pages');
 check(pointOnPage({x:0,y:0})&&pointOnPage({x:1080,y:1e8})&&!pointOnPage({x:-1,y:4})&&!pointOnPage({x:1081,y:4})&&!pointOnPage({x:4,y:-1}),'world bounds');
 // Verify clipping using independent canvas pixels, including objects crossing the edge.
 const c=document.createElement('canvas');c.width=1300;c.height=250;const g=c.getContext('2d');paintPaper(g,1300,250,{x:100,y:0,z:1},{...book,bg:'#ffffff',grid:'none'},1);
 const pixel=x=>[...g.getImageData(x,100,1,1).data];check(pixel(10)[0]===213&&pixel(1100)[0]===255&&pixel(1250)[0]===213,'paper leaks outside 1080');
 g.save();g.setTransform(1,0,0,1,100,0);clipPages(g);g.fillStyle='#000';g.fillRect(-100,0,1300,200);g.restore();check(pixel(10)[0]===213&&pixel(1100)[0]===0&&pixel(1250)[0]===213,'object clip leaks');
 book.view.y=0;constrainReelsView(book,true);invalidate();setTool('pen');pen='softPaint';size=penSize=4;opacity=1;selected.clear();const r=over.getBoundingClientRect(),inkEv=(x,y)=>({pointerId:996,pointerType:'pen',button:0,buttons:1,pressure:.7,clientX:r.left+book.view.x+x*book.view.z,clientY:r.top+book.view.y+y*book.view.z,timeStamp:performance.now(),preventDefault(){}});
 const initial=currentLayer().objects.length;down(inkEv(200,100));for(let i=1;i<=90;i++)move(inkEv(200+i*3,100+Math.sin(i*.2)*20));finish();await frame();check(currentLayer().objects.length===initial+1&&currentLayer().objects.at(-1).points.length===91,'Reels lost pen samples');
 restore(history,future);restore(future,history);check(currentLayer().objects.length===initial+1,'Reels undo/redo');
 const bounds=exportBounds('content');check(bounds.length===1&&bounds[0].w===1080&&bounds[0].h>=1920,'export width');
 const serialized=JSON.parse(JSON.stringify(reel));check(serialized.pageFormat==='reels'&&serialized.layers[0].objects.length>0,'backup format/content');
 await persist(true);check(!dirty,'save incomplete');
 openBook(baseline);check(!$('#stage').dataset.reelsFrame&&!$('#editor').classList.contains('reels-frame'),'portrait layout leaked to normal board');baseline.view={x:350,y:250,z:1};invalidate();check(baseline.view.x===350&&baseline.view.y===250,'ordinary infinite board constrained');zoomAt(W/2,H/2,.5);check(baseline.view.z===.5,'ordinary board minimum changed');
 openBook(reel);locked('reopen');let editing=editPaper();await wait(20);$('#paperFormat').value='A4';$('#paperFormat').dispatchEvent(new Event('change'));await close(editing);check(pageSpec(book)?.w===794&&currentLayer().objects.length===initial+1,'conversion loses content');
 editing=editPaper();await wait(20);$('#paperFormat').value='reels';$('#paperFormat').dispatchEvent(new Event('change'));await close(editing);locked('convert back');check(isReels()&&!pageSpec(book),'back to Reels');
 const p=viewLocked;viewLocked=true;const oldZ=book.view.z;zoomAt(30,30,2);check(book.view.z===oldZ,'navigation lock bypass');viewLocked=p;
 // Touch and pinch must obey the same horizontal frame as mouse and wheel.
 selected.clear();setTool('hand');down(ev(W*.5,H*.5,'touch',997));move(ev(W*.5+160,H*.5-160,'touch',997));up({...ev(W*.5+160,H*.5-160,'touch',997),buttons:0});await wait(80);locked('touch inertia');stopPanInertia();
 down(ev(W*.35,H*.5,'touch',998));down(ev(W*.65,H*.5,'touch',999));move(ev(W*.2,H*.4,'touch',998));move(ev(W*.8,H*.6,'touch',999));locked('pinch');up({...ev(W*.2,H*.4,'touch',998),buttons:0});up({...ev(W*.8,H*.6,'touch',999),buttons:0});stopPanInertia();
 // Keep the existing compositor path for shapes/images; clip its sprite to the strip.
 book.view.y=0;constrainReelsView(book,true);setTool('pen');selected.clear();
 const imageCanvas=document.createElement('canvas');imageCanvas.width=imageCanvas.height=32;imageCanvas.getContext('2d').fillRect(0,0,32,32);
 const shape={id:uid(),type:'shape',shape:G.shape('rectangle',{x:300,y:120},{x:430,y:240}),size:3,color:'#2462cc'},image={id:uid(),type:'image',src:imageCanvas.toDataURL(),x:550,y:120,w:120,h:120};
 currentLayer().objects.push(shape,image);reindex();await preparePageExport();render();renderOverlay();
 for(const object of [shape,image]){selected=new Set([object.id]);selectionRegion=null;const b=objectBounds(object),start={x:b.x+b.w/2,y:b.y+b.h/2};gesture={kind:'move',id:1001,last:start};let presented=false;
  for(let i=1;i<=8;i++){const v=book.view,r=over.getBoundingClientRect();move({pointerId:1001,pointerType:'pen',buttons:1,pressure:.5,clientX:r.left+v.x+(start.x+i*12)*v.z,clientY:r.top+v.y+(start.y+i*2)*v.z,timeStamp:performance.now(),preventDefault(){}});await frame();const host=document.querySelector('[data-compositor-drag]');if(host){presented=true;check(host.firstElementChild.style.clipPath.startsWith('inset('),'moving object escapes Reels clip')}}
  check(presented&&objectBounds(object).x>b.x+50,'Reels compositor drag absent '+object.type);finish();await frame();check(!document.querySelector('[data-compositor-drag]'),'drag sprite remains after release');
 }
 await fetch('/test-result',{method:'POST',body:'PASS Reels/Shorts creation, width 1080, locked horizontal pan/wheel/zoom, top limit, deep vertical scroll, bounded canvases, clipping, ink, undo/redo, persistence, export bounds and non-Reels isolation'});
}catch(e){await fetch('/test-result',{method:'POST',body:'FAIL '+e.stack})}})();
