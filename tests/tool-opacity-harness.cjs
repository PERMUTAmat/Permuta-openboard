(async()=>{try{
 const wait=ms=>new Promise(r=>setTimeout(r,ms)),check=(v,m)=>{if(!v)throw Error(m)},near=(a,b)=>Math.abs(a-b)<.001;
 await wait(100);check(opacity===1&&shapeStyle.opacity===1&&fillEnabled&&fillOpacity===.4&&shapeStyle.fillEnabled&&shapeStyle.fillOpacity===.4,'defaults differ from 100% / filled 40%');
 library.books=[defaultBook('Opacidades independentes')];openBook(library.books[0]);
 const set=(value)=>{const input=$('#opacity');input.value=String(value);input.dispatchEvent(new Event('input',{bubbles:true}));input.dispatchEvent(new Event('change',{bubbles:true}));};
 for(const android of [false,true]){
  if(android)window.PermutaAndroid={getInputCapabilities:()=>'{"stylus":false}'};else delete window.PermutaAndroid;
  setTool('pen');set(1);setTool('shape');set(.5);setTool('pen');check(opacity===1,'shape opacity leaked into pen');
  set(.83);setTool('shape');check(opacity===.5,'pen opacity leaked into shape');set(.31);
  for(const t of ['eraser','highlighter','laser','text','select','pen'])setTool(t);
  check(near(opacity,.83),'indirect tool switch lost pen opacity');
  setTool('text');set(.72);setTool('laser');set(.64);setTool('pen');check(near(opacity,.83),'text/laser leaked');
  setTool('shape');const saved=structuredClone(getPreferences());check(near(saved.opacity,.83)&&near(saved.shapeStyle.opacity,.31),'saving shape overwrote pen');
  applyPreferences(saved);check(near(opacity,.31),'applying preferences changed current shape opacity');setTool('pen');check(near(opacity,.83),'preference roundtrip lost pen');setTool('text');check(near(opacity,.72),'text opacity lost');setTool('laser');check(near(opacity,.64),'laser opacity lost');
  setTool('shape');openSettings();const input=$('#pref-opacity');check(near(+input.value,.83),'settings displays shape as pen opacity');input.value='.91';input.dispatchEvent(new Event('input',{bubbles:true}));check(near(opacity,.31)&&near(shapeStyle.opacity,.31),'pen settings changed shape');
  const contour=$('#pref-shapeOpacity');contour.value='.43';contour.dispatchEvent(new Event('input',{bubbles:true}));check(near(opacity,.43)&&near(getPreferences().opacity,.91),'shape settings changed pen');$('#modal').close('cancel');await wait(30);
  setTool('pen');check(near(opacity,.91),'close settings lost pen');setTool('shape');check(near(opacity,.43),'close settings lost shape');
  over.setPointerCapture=()=>{};selected.clear();selectionUI();autoShape=false;
  const event=(x,y)=>({pointerId:77,pointerType:'pen',button:0,buttons:1,pressure:.5,clientX:x,clientY:y+over.getBoundingClientRect().top,preventDefault(){}});
  setTool('pen');down(event(100,150));move(event(240,180));up({pointerId:77});check(near(currentLayer().objects.at(-1).opacity,.91),'new ink used shape opacity');
  setTool('shape');down(event(350,150));move(event(480,300));up({pointerId:77});const shape=currentLayer().objects.at(-1);check(shape.type==='shape'&&near(shape.opacity,.43),'new shape used pen opacity');check(shape.fillEnabled&&near(shape.fillOpacity,.4),'new shape fill defaults lost');
  setTool('pen');autoShape=true;down(event(100,350));move(event(300,350));recognizeHeld();check(snapPreview&&near(snapPreview.opacity,.43),'recognized preview uses pen opacity');up({pointerId:77});const recognized=currentLayer().objects.at(-1);check(recognized.type==='shape'&&near(recognized.opacity,.43),'committed recognized shape uses pen opacity');check(near(opacity,.91),'recognition changed pen setting');
  selected.clear();selectionUI();autoShape=false;down(event(100,420));move(event(300,420));up({pointerId:77});const stroke=currentLayer().objects.at(-1);check(stroke.type==='stroke'&&near(stroke.opacity,.91),'ordinary handwriting changed');selected=new Set([stroke.id]);recognizeSelection();check(currentLayer().objects.at(-1).type==='shape'&&near(currentLayer().objects.at(-1).opacity,.43),'manual recognition uses pen opacity');
 }
 delete window.PermutaAndroid;await fetch('/test-result',{method:'POST',body:'PASS Windows/Android/Xiaomi: independent pen/shape/text/laser opacity, tool switching, save/reload, immediate settings and defaults 100% stroke / enabled 40% fill'});
 }catch(e){await fetch('/test-result',{method:'POST',body:'FAIL '+e.stack})}})();
