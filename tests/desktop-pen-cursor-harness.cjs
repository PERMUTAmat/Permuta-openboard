(async()=>{try{
 const check=(v,m)=>{if(!v)throw Error(m)},wait=ms=>new Promise(r=>setTimeout(r,ms));await wait(200);
 const b=defaultBook('Pen reference');library.books.push(b);openBook(b);setTool('pen');
 const p=getPreferences();delete p.penCursorShape;applyPreferences(p);check(penCursorShape==='dot','default stylus reference is not dot');
 const settings=openSettings();await wait(20);const input=document.querySelector('[name=penCursorShape]');check(!!input===desktopPenCursorEnabled(),'platform-specific pen preference');
 if(!desktopPenCursorEnabled()){$('#modal').close('cancel');await settings;check(!document.querySelector('#desktopContrastCursor')||!window.PermutaAndroid,'Android cursor created');await fetch('/test-result',{method:'POST',body:'PASS desktop pen reference defaults/preferences; Windows-only setting hidden on this platform'});return}
 const originalInk=inkColor,originalSize=penSize,originalMouse=mouseCursorShape;input.value='cross';input.dispatchEvent(new Event('input',{bubbles:true}));check(penCursorShape==='cross'&&inkColor===originalInk&&penSize===originalSize&&mouseCursorShape===originalMouse,'pen reference changed ink or mouse');$('#modal').close('ok');await settings;
 const hover=()=>{const r=over.getBoundingClientRect();over.dispatchEvent(new PointerEvent('pointermove',{bubbles:true,pointerType:'pen',buttons:0,pressure:0,clientX:r.left+W/2,clientY:r.top+H/2}))};
 const count=currentLayer().objects.length;hover();let cursor=document.querySelector('#desktopContrastCursor');check(cursor?.style.display==='block'&&cursor.dataset.pointerType==='pen'&&cursor.querySelector('path'),'pen cross hidden');check(cursor.innerHTML.includes('white')&&cursor.innerHTML.includes('black'),'contrast halo missing');
 const prefs=getPreferences();prefs.penCursorShape='dot';applyPreferences(prefs);hover();check(cursor.querySelector('circle[fill=black]'),'pen dot absent');check(currentLayer().objects.length===count&&!active,'hover creates ink');
 // Regression: the indicator must transfer devices rather than remain at the mouse position.
 const rect=over.getBoundingClientRect(),pointer=(type,x,y)=>over.dispatchEvent(new PointerEvent('pointermove',{bubbles:true,pointerType:type,buttons:0,pressure:0,clientX:rect.left+x,clientY:rect.top+y}));
 pointer('mouse',60,70);check(cursor.dataset.pointerType==='mouse'&&parseFloat(cursor.style.left)===rect.left+60,'mouse position');
 pointer('pen',160,170);check(cursor.dataset.pointerType==='pen'&&parseFloat(cursor.style.left)===rect.left+160&&parseFloat(cursor.style.top)===rect.top+170,'cursor stayed at mouse location');
 check(document.querySelectorAll('#desktopContrastCursor').length===1,'separate frozen cursor remained');
 pointer('mouse',260,270);check(cursor.dataset.pointerType==='mouse'&&parseFloat(cursor.style.left)===rect.left+260,'return to mouse');
 pointer('pen',360,370);check(cursor.dataset.pointerType==='pen'&&parseFloat(cursor.style.left)===rect.left+360,'second switch to pen');
 for(const bg of ['#000000','#ffffff','#9b6dff']){book.bg=bg;hover();check(cursor.style.display==='block'&&cursor.querySelector('circle'),'background hides pen reference')}
 const reel=defaultBook('Reels reference');reel.pageFormat='reels';library.books.push(reel);openBook(reel);hover();check(cursor.style.display==='block','Reels pen reference hidden');
 window.dispatchEvent(new Event('blur'));check(cursor.style.display==='none','cursor remains after blur');
 await persist(true);check(!dirty,'pen preference save failed');
 await fetch('/test-result',{method:'POST',body:'PASS Windows pen hover dot default, cross/dot preference, contrast on light/dark/purple, no ink from hover, independent mouse/ink defaults, Reels frame and blur cleanup'});
}catch(e){await fetch('/test-result',{method:'POST',body:'FAIL '+e.stack})}})();
