(async()=>{try{const wait=ms=>new Promise(r=>setTimeout(r,ms)),check=(v,m)=>{if(!v)throw Error(m)};await wait(250);const b=defaultBook('Gallery test');library.books=[b];openBook(b);toolbarPrefs.layout='side';refreshToolbar();
 const checkGalleryPosition=()=>{
  const box=$('#fileGallery').getBoundingClientRect(),dock=$('#toolDock').getBoundingClientRect();
  check(box.top>=8&&box.bottom<=innerHeight-8&&box.left>=8&&box.right<=innerWidth-8,'gallery clipped '+JSON.stringify(box));
  if(innerWidth>=dock.right+360)check(box.left>=dock.right,'gallery covers side buttons');
  check($('#fileGallery footer').getBoundingClientRect().bottom<=box.bottom,'gallery footer clipped');
 };
  if(window.PermutaAndroid){
  check(PermutaFiles.mode==='recent','Android default changed');
  const file=await(await fetch(PermutaPdfPages.blank)).blob();
  window.PermutaAndroid.listGalleryRecent=token=>setTimeout(()=>permutaGalleryDone(token,{
   name:'Recentes',items:Array.from({length:24},(_,i)=>({id:String(i),name:'Imagem '+i+'.png',kind:'image',file}))
  }),20);
  const loading=PermutaFiles.open();
  checkGalleryPosition();
  await loading;await wait(80);
  check(document.querySelectorAll('.gallery-file').length===24,'Android gallery incomplete');
  checkGalleryPosition();
  await $('.gallery-file img').decode();
  checkGalleryPosition();
  const grid=$('.private-file-grid');
  check(grid.scrollHeight>grid.clientHeight,'expected scrolling thumbnails');
  $('[data-gallery-close]').click();
  check(!$('#fileGallery'),'close gallery');
  await fetch('/test-result',{method:'POST',body:'PASS Android side gallery stays inside viewport during load and after 24 images'});
  return;
 }
 check(PermutaFiles.mode==='native','Windows default picker changed');
 let full=0;$('#imageInput').click=()=>full++;await PermutaFiles.open();check(full===1&&!$('#fileGallery'),'Windows native default');let list=0,chosen=0,whole=0;window.PermutaAndroid={listGalleryFolder(token,offset){list++;setTimeout(()=>permutaGalleryDone(token,chosen?{name:'Pasta autorizada',items:Array.from({length:24},(_,i)=>({id:'item-'+(offset+i),name:i===0?'Documento.pdf':i===1?'Backup.permuta':'Imagem '+(offset+i)+'.png',kind:i===0?'pdf':i===1?'backup':'image'})),hasMore:offset===0,nextOffset:offset+24}:{needsFolder:true,items:[]}),0)},chooseGalleryFolder(token){chosen++;setTimeout(()=>permutaGalleryDone(token,{name:'Pasta autorizada',items:[]}),0)},listRecentImages(){whole++}};applyPreferences({fileSources:{mode:'folder',schema:2}});check(list===0&&whole===0,'gallery scanned before opening');await PermutaFiles.open();checkGalleryPosition();check($('#fileGallery')&&document.querySelectorAll('.gallery-file').length===0,'first-use leaked images');const choose=[...$('#fileGallery').querySelectorAll('button')].find(b=>b.textContent==='Escolher pasta ou álbum');check(choose,'folder choice missing');choose.click();await wait(20);$('[data-source-folder]').click();await wait(100);check(chosen===1&&list===2&&document.querySelectorAll('.gallery-file').length===24,'folder enumeration failed');
 checkGalleryPosition();
 toolbarPrefs.layout='top';refreshToolbar();
 check([...document.querySelectorAll('.gallery-file')].some(b=>b.textContent.includes('Documento.pdf')),'PDF hidden');const grid=$('.private-file-grid');check(getComputedStyle(grid).overflowY==='auto','gallery cannot scroll');grid.scrollTop=grid.scrollHeight;grid.onscroll();await wait(80);check(document.querySelectorAll('.gallery-file').length===48,'pagination failed');check(whole===0&&full===1,'full gallery opened implicitly');$('[data-gallery-settings]').click();check($('#modal').open&&$('[data-source-folder]')&&$('[data-source-album]')&&$('[data-source-all]'),'three source choices missing');$('#modal').close('cancel');$('#modal').dispatchEvent(new Event('close'));await wait(10);await PermutaFiles.open();$('[data-gallery-all]').click();check(full===2&&!$('#fileGallery'),'explicit full picker unavailable');check(getPreferences().fileSources.mode==='folder','mode preference not saved');await fetch('/test-result',{method:'POST',body:'PASS private gallery: Windows native default, first-use empty until folder choice, restricted bridge, compatible PDF/backup/image files, scroll pagination, gear settings, explicit whole-gallery picker and preferences'});}catch(e){await fetch('/test-result',{method:'POST',body:'FAIL '+e.stack})}})();
