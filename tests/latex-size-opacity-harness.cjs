(async()=>{try{
 const wait=ms=>new Promise(r=>setTimeout(r,ms)),check=(v,m)=>{if(!v)throw Error(m)};
 await MathJax.startup.promise;await wait(100);
 library.books=[defaultBook('LaTeX tamanho e cor')];openBook(library.books[0]);
 const ready=async o=>{const m=mathImage(o);for(let i=0;i<150&&!m.image&&!m.error;i++)await wait(20);check(m.image&&!m.error,'LaTeX não renderizou');return m};
 for(const android of [false,true]){
  if(android)window.PermutaAndroid={getInputCapabilities:()=>'{"stylus":false}'};else delete window.PermutaAndroid;
  for(const tint of ['#000000','#2166dd','#d52d47']){
   opacity=.23;color=tint;textSize=60;textLatex=true;addText({x:40,y:60});
   $('#inlineTextInput').value='x^2+2x';updateInlineText();let last=0;
   for(const value of [60,70,100,150,300,60]){
    const field=$('#inlineTextSize');field.value=String(value);field.dispatchEvent(new Event('input',{bubbles:true}));
    check(textEditing.object.fontSize===value,'fonte rejeitada '+value);
    const m=await ready(textEditing.object);updateMathPreview(textEditing);
    const svg=$('#inlineMathPreview svg'),width=svg.getBoundingClientRect().width;
    check(Math.abs(width-m.w*book.view.z)<1,'prévia comprime fórmula '+value);
    if(value>60)check(width>last,'fonte maior encolheu '+value);last=width;
   }
   check(textEditing.object.opacity===1,'texto herdou transparência da caneta');
   check(getComputedStyle($('#inlineMathPreview')).opacity==='1','prévia apagada');
   finishInlineText();const o=currentLayer().objects.at(-1),m=await ready(o),canvas=document.createElement('canvas');canvas.width=Math.ceil(m.w+8);canvas.height=Math.ceil(m.h+8);const c=canvas.getContext('2d');drawObjectBase(c,{...o,x:2,y:2});
   const data=c.getImageData(0,0,canvas.width,canvas.height).data;let alpha=0;for(let i=3;i<data.length;i+=4)alpha=Math.max(alpha,data[i]);check(alpha===255,'texto perde opacidade ao concluir '+tint+' / '+alpha);
   const explicit={...o,opacity:.4};addText(explicit,explicit);check(textEditing.object.opacity===.4,'opacidade explícita alterada');check(Math.abs(+getComputedStyle($('#inlineMathPreview')).opacity-.4)<.01,'prévia ignora opacidade explícita');finishInlineText(false);
  }
 }
 delete window.PermutaAndroid;
 mathCache.clear();mathLayouts.clear();const changing={text:'y=x^3+7',fontSize:60,color:'#111111'},first=mathImage(changing);changing.fontSize=150;const second=mathImage(changing);await ready({...changing,fontSize:60});await ready(changing);check(Math.abs(second.w/first.w-2.5)<.001,'mudança rápida contaminou cache assíncrono');
 await fetch('/test-result',{method:'POST',body:'PASS Windows/Android: 60–300 px monotonic LaTeX, unclipped preview, opaque black/colored committed text, explicit opacity preserved and rapid async font cache isolated'});
 }catch(e){await fetch('/test-result',{method:'POST',body:'FAIL '+e.stack})}})();
