(async()=>{
 const check=(ok,msg)=>{if(!ok)throw Error(msg)};
 const wait=ms=>new Promise(r=>setTimeout(r,ms));
 const visible=q=>{const el=document.querySelector(q);return !!el&&el.getClientRects().length>0&&getComputedStyle(el).visibility!=='hidden'};
 const toggle=q=>{const e=document.querySelector(q);check(e,'missing '+q);e.click()};
 const tab=name=>toggle('[data-settings-tab="'+name+'"]');
 const close=async()=>{toggle('#modalOK');await wait(100)};
 const gear=async()=>{toggle('#appSettings');await wait(50)};
 const item=(id,focus=false)=>toggle('[data-settings-page="'+(focus?'focus':'tools')+'"] [data-bar-item="'+id+'"]');
 const key=id=>'#tools [data-tool="'+id+'"]';
 const inBounds=el=>{
  const r=el.getBoundingClientRect(),b=$('#editor').getBoundingClientRect();
  check(r.width>0&&r.height>0&&r.left>=b.left-1&&r.top>=b.top-1&&r.bottom<=b.bottom+1&&r.right<=b.right+1,el.id+' out of editor '+JSON.stringify([r,b]));
 };
 try{
  await wait(220);
  const drawSample=()=>{
   const r=over.getBoundingClientRect(),start=currentLayer().objects.length;
   const pg=pageRects()[currentPageIndex()];
   const x0=pg?book.view.x+(pg.x+pg.w/2)*book.view.z:r.width/2;
   const y0=pg?book.view.y+(pg.y+pg.h/2)*book.view.z:r.height/2;
   const event=(i,ms)=>({pointerId:710,pointerType:'pen',button:0,buttons:1,pressure:.2+.7*(i%8)/8,
    clientX:r.left+x0+i*.15,clientY:r.top+y0+Math.sin(i/14)*25,timeStamp:ms,preventDefault(){}});
   setTool('pen');over.setPointerCapture=()=>{};autoShape=false;recognizeCurves=false;
   down(event(0,0));
   for(let i=1;i<=490;i++)move(event(i,i*9));
   up({...event(490,4411),type:'pointerup',buttons:0,pressure:0});
   check(!active&&currentLayer().objects.length===start+1&&currentLayer().objects.at(-1).points.length>30,'continuous stroke failed '+[book.name,tool,start,currentLayer().objects.length,currentLayer().objects.at(-1)?.points?.length,active?.type,book.view.z,r.width,r.height]);
  };
  const root=await PermutaStudy.create([new File([await(await fetch('/interop.pdf')).arrayBuffer()],'Menu.pdf',{type:'application/pdf'})]);
  const boardBook=defaultBook('Barra');library.books.push(boardBook);openBook(boardBook);
  check(!$('#toolDock')&&visible(key('shape'))&&visible('#tools .quick-colors'),'default layout');
  await gear();tab('tools');check(document.querySelector('[data-settings-tab=data]').textContent==='Dados e backup','backup label');
  item('laser');toggle('[value=side][name=toolbarLayout]');await close();
  check(!visible(key('laser'))&&visible(key('shape')),'normal choice');
  const checkSide=()=>{
   const bar=$('#tools'),dock=$('#toolDock');
   check(getComputedStyle(bar).gridAutoFlow==='column'&&bar.scrollWidth<=bar.clientWidth+1&&bar.scrollHeight<=bar.clientHeight+1,'side overflow '+[bar.scrollWidth,bar.clientWidth,bar.scrollHeight,bar.clientHeight]);
   check(!visible('.editor-head')&&$('#stage').offsetTop===0&&$('#stage').offsetLeft>=dock.getBoundingClientRect().right-$('#editor').getBoundingClientRect().left,'side stage');
   for(const id of ['back','appSettings','layerToggle','clearBoardButton','export','undo','redo']){
    check(visible('#tools #'+id),'missing side action '+id);
   }
   for(const el of bar.querySelectorAll('button')){
    if(!el.getClientRects().length)continue;
    inBounds(el);
    const b=el.getBoundingClientRect(),d=dock.getBoundingClientRect();
    check(b.bottom<=d.bottom&&b.right<=d.right&&b.height>20,'clipped '+(el.id||el.dataset.tool));
   }
  };
  checkSide();
  drawSample();
  const openProps=id=>{setTool(id,true);if($('#properties').hidden)setTool(id,true);check(visible('#properties [data-bar-visibility]'),'menu checkbox '+id);inBounds($('#properties'))};
  openProps('shape');toggle('#properties [data-bar-visibility]');check(!visible(key('shape')),'footer hide');
  await gear();tab('tools');item('shape');toggle('[value=floating][name=toolbarLayout]');await close();
  await wait(90);inBounds($('#toolDock'));check(visible(key('shape')),'restore via settings');
  const grip=$('.bar-grip'),start=grip.getBoundingClientRect();
  grip.setPointerCapture=()=>{};
  const drag=(name,dx,dy)=>grip.dispatchEvent(new PointerEvent(name,{pointerId:43,clientX:start.left+5+dx,clientY:start.top+5+dy,bubbles:true,button:0}));
  drag('pointerdown',0,0);drag('pointermove',70,220);drag('lostpointercapture',70,220);
  check($('#toolDock').getBoundingClientRect().top>start.top+80,'bar did not move');
  openProps('pen');
  await gear();tab('focus');item('laser',true);toggle('#focusEnabled');await close();
  check(visible(key('laser'))&&!visible(key('shape'))&&visible('.bar-settings')&&!visible('#back'),'focus toolbar');
  check(!visible('#tools .quick-colors')&&!visible('#tools .quick-thickness'),'unselected controls in focus');
  check(!visible('#pageControls')&&!visible('#desktopBoardTabs')&&!visible('#androidBoardTabs'),'chrome in focus');
  drawSample();
  check(library.preferences.toolbar.focus,'focus not saved to library');
  const saved=JSON.parse(JSON.stringify(getPreferences()));
  applyPreferences(saved);check(getPreferences().toolbar.focus,'preferences lost');
  for(const mode of ['pdf','scratch','note']){
   if(PermutaStudy.session)PermutaStudy.closeNote();
   openBook(root);if(mode==='scratch')PermutaStudy.scratch(0);if(mode==='note'){PermutaStudy.arm();PermutaStudy.anchor({x:100,y:100})}
   await wait(130);
   check(visible('.bar-settings')&&!visible(key('shape'))&&visible(key('laser')),'focus '+mode);
   inBounds($('#toolDock'));openProps('eraser');
   check(!visible('#pageControls')&&!visible('#studySidebar')&&!visible('#tools .head-actions'),'clutter in focus '+mode);
   drawSample();
   toggle('.bar-settings');await wait(60);tab('focus');toggle('#focusEnabled');await close();
   check(visible(key('shape'))&&!visible(key('laser')),'profile restore '+mode);
   await gear();tab('tools');toggle('[value=side][name=toolbarLayout]');await close();await wait(70);
   inBounds($('#toolDock'));checkSide();openProps('shape');
   await gear();tab('tools');toggle('[value=floating][name=toolbarLayout]');tab('focus');toggle('#focusEnabled');await close();
  }
  toggle('.bar-settings');await wait(50);tab('focus');
  for(const box of document.querySelectorAll('[data-settings-page=focus] [data-bar-item]:checked'))box.click();
  check(visible('.bar-settings'),'cannot exit empty focus');
  toggle('#focusEnabled');tab('tools');toggle('[value=top][name=toolbarLayout]');await close();
  check(!$('#toolDock')&&visible('#appSettings')&&visible('#tools [data-tool=shape]'),'default restore');
  const choices=getPreferences().toolbar;
  check(choices.layout==='top'&&!choices.focus&&choices.hidden.includes('laser'),'normal profile corrupted');
  if(PermutaStudy.session)PermutaStudy.closeNote();
  openBook(boardBook);
  setTool('pen');
  openQuickThickness(0,$('[data-tip-slot]'));
  toggle('#quickThicknessMenu [data-bar-visibility]');
  check(!visible('#tools .quick-thickness'),'thickness hidden');
  setTool('shape');setTool('pen');
  check(!visible('#tools .quick-thickness'),'thickness reappeared on tool switch');
  for(const id of ['eraser','shape','highlighter','laser','pen','select','text']){
   openProps(id);
   const panel=$('#properties'),footer=panel.querySelector('.tool-visibility');
   check(footer===panel.lastElementChild&&footer.textContent.includes('Configurações'),'footer missing '+id);
   check(panel.scrollWidth<=panel.clientWidth+2,'horizontal overflow in '+[id,panel.scrollWidth,panel.clientWidth,panel.offsetHeight,footer.offsetTop,footer.offsetWidth,...[...panel.children].map(el=>(el.id||el.className)+'-'+el.offsetHeight+'@'+el.offsetLeft)]);
  }
  await fetch('/test-result',{method:'POST',body:'PASS menus, preferences, drag, side, focus and recovery in board/PDF/scratch/note'});
 }catch(e){await fetch('/test-result',{method:'POST',body:'FAIL '+e.stack})}
})();
