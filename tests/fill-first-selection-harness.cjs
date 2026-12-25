(async()=>{try{
 const wait=ms=>new Promise(r=>setTimeout(r,ms)),check=(v,m)=>{if(!v)throw Error(m)};await wait(100);
 library.books=[defaultBook('Preenchimento na seleção inicial')];openBook(library.books[0]);over.setPointerCapture=()=>{};
 const event=(x,y)=>({pointerId:87,pointerType:'pen',button:0,buttons:1,pressure:.5,clientX:x,clientY:y+over.getBoundingClientRect().top,preventDefault(){}});
 const originalDraw=drawObject;let painted=[];drawObject=(c,o)=>{if(c===ctx)painted.push(o.id);return originalDraw(c,o)};
 const visible=id=>{painted=[];render();check(painted.includes(id),'selected shape disappeared from scene '+id)};
 for(const android of [false,true]){
  if(android)window.PermutaAndroid={getInputCapabilities:()=>'{"stylus":false}'};else delete window.PermutaAndroid;
  for(const kind of ['triangle','rectangle','circle']){
   selected.clear();selectionUI();currentLayer().objects=[];reindex();setTool('shape');shapeKind=kind;fillEnabled=true;fillOpacity=.4;fillColor='#397969';
   down(event(200,180));move(event(430,390));up({pointerId:87});let object=currentLayer().objects.at(-1);const id=object.id;check(selected.has(id),'missing automatic first selection');visible(id);renderProps();
   const baseline={color:object.fillColor,opacity:object.fillOpacity,enabled:object.fillEnabled};
   $('#fillColor').value='#e03366';$('#fillColor').dispatchEvent(new Event('change',{bubbles:true}));visible(id);object=currentLayer().objects.at(-1);check(object.fillColor==='#e03366','fill color not updated');
   $('#fillOpacity').value='.73';$('#fillOpacity').dispatchEvent(new Event('input',{bubbles:true}));$('#fillOpacity').dispatchEvent(new Event('change',{bubbles:true}));visible(id);check(currentLayer().objects.at(-1).fillOpacity===.73,'fill opacity not updated');
   $('#fillEnabled').checked=false;$('#fillEnabled').dispatchEvent(new Event('change',{bubbles:true}));visible(id);check(!currentLayer().objects.at(-1).fillEnabled,'fill toggle not updated');
   restore(history,future);visible(id);check(currentLayer().objects.at(-1).fillEnabled,'undo fill toggle');
   restore(history,future);visible(id);check(currentLayer().objects.at(-1).fillOpacity===baseline.opacity,'undo fill opacity');
   restore(history,future);visible(id);check(currentLayer().objects.at(-1).fillColor===baseline.color,'undo fill color');
  }
 }
 drawObject=originalDraw;delete window.PermutaAndroid;
 await fetch('/test-result',{method:'POST',body:'PASS Windows/Android first automatic selection: color, fill opacity and fill toggle remain rendered immediately; triangle/rectangle/circle and undo verified without drawing another stroke'});
 }catch(e){await fetch('/test-result',{method:'POST',body:'FAIL '+e.stack})}})();
