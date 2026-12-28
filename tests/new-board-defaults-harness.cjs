(async()=>{try{
 const check=(v,m)=>{if(!v)throw Error(m)},wait=ms=>new Promise(r=>setTimeout(r,ms));await wait(200);
 defaultPaper={bg:'#00ff00',grid:'hexagonal',gridSpacing:64,pageFormat:'A4',pageOrientation:'landscape',pageFlow:'horizontal'};
 const factory=defaultBook('Factory preset');check(factory.bg==='#ffffff'&&factory.grid==='none'&&factory.pageFormat==='infinite','factory defaults inherited old preferences');
 const original=defaultBook('Existing customized board','#9b6dff');original.grid='dots';original.pageFormat='reels';original.layers[0].objects.push({id:uid(),type:'stroke',color:'#20252b',size:3,points:[{x:100,y:100,p:.5},{x:200,y:200,p:.5}]});library.books.push(original);openBook(original);const before=JSON.stringify({bg:original.bg,grid:original.grid,format:original.pageFormat,layers:original.layers});
 let pending=newBook();await wait(20);check($('#paperFormat').value==='infinite'&&$('#paperHex').value.toLowerCase()==='#ffffff'&&$('#paperPattern').value==='none','creation dialog not white/plain/infinite');
 const options=[...$('#paperFormat').options];check(options.at(-1).value==='reels'&&options[0].value==='infinite','format option order');$('#modal').close('ok');await pending;
 check(book.bg==='#ffffff'&&book.grid==='none'&&book.pageFormat==='infinite','created defaults differ from form');check(!isReels()&&!$('#stage').dataset.reelsFrame,'new infinite board retains Reels layout');
 check(JSON.stringify({bg:original.bg,grid:original.grid,format:original.pageFormat,layers:original.layers})===before,'existing board changed');
 pending=newBook();await wait(20);$('#paperHex').value='#123456';$('#paperPattern').value='ruled';$('#paperFormat').value='A4';$('#paperFormat').dispatchEvent(new Event('change'));$('#modal').close('ok');await pending;check(book.bg==='#123456'&&book.grid==='ruled'&&book.pageFormat==='A4','explicit creation choices ignored');
 pending=newBook();await wait(20);check($('#paperFormat').value==='infinite'&&$('#paperHex').value==='#ffffff'&&$('#paperPattern').value==='none','next creation inherited last board');$('#modal').close('cancel');await pending;
 await persist(true);check(!dirty,'save failed');await fetch('/test-result',{method:'POST',body:'PASS white/plain/infinite factory and creation defaults despite old custom preferences, Reels last, explicit choices respected, existing boards/content preserved and subsequent dialog reset'});
}catch(e){await fetch('/test-result',{method:'POST',body:'FAIL '+e.stack})}})();
