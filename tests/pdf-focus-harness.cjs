(async()=>{
 const wait=ms=>new Promise(r=>setTimeout(r,ms));
 const check=(v,msg)=>{if(!v)throw Error(msg)};
 const visible=q=>!!$(q)?.getClientRects().length;
 const settle=async()=>{await wait(200);await new Promise(requestAnimationFrame)};
 try{
  await wait(200);
  const file=new File([await(await fetch('/large.pdf')).arrayBuffer()],'Estudo.pdf',{type:'application/pdf'});
  const root=await PermutaStudy.create([file]);
  await settle();
  const p=PermutaStudy.pages()[149];
  fitPage(149);
  const checkPage=async label=>{
   await settle();
   const list=$('.study-page-list'),item=$('[data-study-page="149"].active');
   check(currentPageIndex()===149&&list&&item&&list.scrollTop>0,label+' missing page '+[currentPageIndex(),list?.scrollTop,item?.dataset.studyPage]);
   const a=list.getBoundingClientRect(),b=item.getBoundingClientRect();
   check(b.bottom>a.top&&b.top<a.bottom,label+' outside viewport');
  };
  await checkPage('initial');
  PermutaStudy.arm();
  const note=PermutaStudy.anchor({x:p.x+p.w*.5,y:p.y+p.h*.22});
  await settle();
  PermutaStudy.closeNote();
  await checkPage('note');
  const pin='#studyPins [data-note-id]';
  check(visible(pin),'note hidden on return');
  for(const layout of ['top','side']){
   toolbarPrefs.layout=layout;refreshToolbar();
   $('#appSettings').click();await wait(50);
   $('[data-settings-tab=focus]').click();
   $('#focusEnabled').click();
   await settle();
   check(!visible('#studySidebar')&&visible('#studyScratchArrow')&&visible('#studyNotesButton')&&visible(pin),'focus default');
   check(Math.abs(book.view.x+PermutaStudy.pages().fullWidth*book.view.z/2-W/2)<1,'not centered '+[book.view.x,W,book.view.z]);
   const select=id=>$('[name=focusPdfNotes][value='+id+']').click();
   select('hideActions');
   check(!visible('#studyScratchArrow')&&!visible('#studyNotesButton')&&visible(pin),'actions only');
   select('hideAll');
   check(!visible(pin)&&!visible('#studyNotesButton')&&getPreferences().toolbar.pdfNotes==='hideAll','hide all');
   select('show');$('#focusEnabled').click();$('#modalOK').click();
   await checkPage('exit focus');
   check(visible(pin)&&root.pdfStudy.notes.includes(note),'lost note');
   PermutaStudy.scratch(149);await settle();PermutaStudy.closeNote();await checkPage('scratch');
   openBook(defaultBook('Outro'));await settle();openBook(root);
   await checkPage('reopen');
   const list=$('.study-page-list');list.scrollTop=0;await settle();
   check(list.scrollTop===0,'manual browsing reset');
   fitPage(160);await settle();fitPage(149);await checkPage('follow navigation');
  }
  await fetch('/test-result',{method:'POST',body:'PASS PDF focus notes and page 150 after note, focus, scratch and reopen'});
 }catch(e){await fetch('/test-result',{method:'POST',body:'FAIL '+e.stack})}
})();