(async()=>{try{
 const check=(v,m)=>{if(!v)throw Error(m)},frame=()=>new Promise(requestAnimationFrame),wait=ms=>new Promise(r=>setTimeout(r,ms));await wait(200);if(window.PermutaAndroid&&typeof window.permutaInvalidateNavigation!=='function'){await new Promise((resolve,reject)=>{const script=document.createElement('script');script.src='android-navigation.js';script.onload=resolve;script.onerror=()=>reject(Error('Android navigation module failed to load'));document.head.append(script)})}
 const grids=['dots','hexagonal','isometric','music','ruled','engineering','squares'],report=[];
 for(const bg of ['#ffffff','#171b20'])for(const grid of grids)for(const dpr of [1,2,2.5])for(const z of [2,8,32]){
  const a=document.createElement('canvas'),b=document.createElement('canvas');a.width=b.width=Math.ceil(320*dpr);a.height=b.height=Math.ceil(220*dpr);const ca=a.getContext('2d'),cb=b.getContext('2d'),v={x:17.25,y:-23.5,z},paper={bg,grid,gridSpacing:32};
  let rasters=0;const create=ca.createPattern.bind(ca);ca.createPattern=(...args)=>{rasters++;return create(...args)};
  paintInfinitePaper(ca,320,220,v,paper,dpr);paintInfinitePaperVector(cb,320,220,v,paper,dpr);
  check(rasters===0,'magnified raster background '+grid+' zoom '+z+' DPR '+dpr);
  const aa=ca.getImageData(0,0,a.width,a.height).data,bb=cb.getImageData(0,0,b.width,b.height).data;let diff=0;for(let i=0;i<aa.length;i++)if(aa[i]!==bb[i])diff++;check(diff===0,'not native vector output '+grid+' z '+z+' dpr '+dpr+' samples '+diff);report.push(bg+':'+grid+':'+z+':'+dpr);
 }
 const boardTest=defaultBook('Native paper test');boardTest.grid='hexagonal';boardTest.bg='#ffffff';library.books.push(boardTest);openBook(boardTest);selected.clear();book.view={x:17,y:-23,z:4};render();renderOverlay();
 if(window.PermutaAndroid){for(const format of ['infinite','A4','reels']){book.pageFormat=format;book.reelsZoom=4;resize();book.view.z=isReels()?W/1080*4:4;render();
  pinch={x:W/2,y:H/2,distance:200};render();await frame();
  const host=$('#androidNavigation'),paper=host.children[0],snapshot=host.lastElementChild;
  check(paper.style.display!=='none'&&paper.width>=Math.floor(W*DPR),'pinch paper not native density');
  const pixels=snapshot.getContext('2d').getImageData(0,0,snapshot.width,snapshot.height).data;let alpha=0;for(let i=3;i<pixels.length;i+=4)alpha+=pixels[i];check(alpha===0,'grid baked into enlarged pinch image');
  const oldSnapshot=snapshot.width;if(isReels())book.reelsZoom=7;else book.view.z=7;render();await frame();check(paper.style.display!=='none'&&snapshot.width===oldSnapshot,'pinch grid requires scene recapture');
  pinch=null;gesture={kind:'pan',id:902,last:{x:0,y:0}};render();await frame();check(paper.style.display!=='none','grid removed while panning');gesture=null;render();await frame();check(board.style.opacity!=='0'&&host.style.display==='none','paper handoff did not restore scene');
 }}
 await fetch('/test-result',{method:'POST',body:'PASS sharp geometric paper: '+report.length+' vector-equivalent grid/zoom/DPR cases; Android live native-density paper independent from pinch snapshot and navigation handoff'});
}catch(e){await fetch('/test-result',{method:'POST',body:'FAIL '+e.stack})}})();
