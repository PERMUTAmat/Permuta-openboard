/* Android-only compositor panning. Drawing and stored coordinates stay vector-based. */
'use strict';
if(window.PermutaAndroid){
 const stage=$('#stage'),host=document.createElement('div'),surface=document.createElement('div'),fallback=document.createElement('canvas'),paper=document.createElement('canvas');
 host.id='androidNavigation';Object.assign(host.style,{position:'absolute',inset:'0',overflow:'hidden',pointerEvents:'none',display:'none',zIndex:'1',contain:'strict'});
 Object.assign(surface.style,{position:'absolute',left:'0',top:'0',transformOrigin:'0 0',willChange:'transform'});
 for(const c of [paper,fallback])Object.assign(c.style,{position:'absolute',inset:'0',width:'100%',height:'100%',pointerEvents:'none'});
 host.append(paper,fallback,surface);stage.insertBefore(host,over);
 const tileSize=384,tiles=new Map();let generation=0,stamp='',job=0,panning=false,origin=null,clock=0,dirty=true,fallbackView=null,initialPending=false,paperStamp='';
 const nativeRender=render,nativeOverlay=renderOverlay;
 function key(){return book?book.id+':'+book.view.z+':'+W+':'+H+':'+generation:''}
 function cancelWarm(){if(job){clearTimeout(job);job=0}}
 function reset(){cancelWarm();tiles.clear();surface.replaceChildren();stamp='';dirty=true}
 window.permutaInvalidateNavigation=()=>{generation++;reset()};
 function syncScene(){const next=key();if(stamp!==next){reset();stamp=next}}
 function visibleTiles(v=book.view,margin=0){const x0=Math.floor((-v.x-margin)/tileSize),y0=Math.floor((-v.y-margin)/tileSize),x1=Math.floor((W-v.x+margin)/tileSize),y1=Math.floor((H-v.y+margin)/tileSize),result=[];for(let y=y0;y<=y1;y++)for(let x=x0;x<=x1;x++)result.push({x,y,key:x+','+y});const cx=(W/2-v.x)/tileSize,cy=(H/2-v.y)/tileSize;result.sort((a,b)=>Math.hypot(a.x-cx,a.y-cy)-Math.hypot(b.x-cx,b.y-cy));return result}
 function makeTile(t){const existing=tiles.get(t.key);if(existing){existing.used=++clock;return existing}const scale=Math.min(DPR,1.5),canvas=document.createElement('canvas');canvas.width=canvas.height=Math.round(tileSize*scale);Object.assign(canvas.style,{inset:'auto',left:t.x*tileSize+'px',top:t.y*tileSize+'px',width:tileSize+'px',height:tileSize+'px'});const c=canvas.getContext('2d'),v={x:-t.x*tileSize,y:-t.y*tileSize,z:book.view.z};paintPaper(c,tileSize,tileSize,v,{...book,transparentPaper:true},scale);c.setTransform(scale*v.z,0,0,scale*v.z,scale*v.x,scale*v.y);c.lineCap='round';c.lineJoin='round';drawVisibleObjects(c,{x:t.x*tileSize/v.z,y:t.y*tileSize/v.z,w:tileSize/v.z,h:tileSize/v.z});const tile={canvas,used:++clock};tiles.set(t.key,tile);surface.append(canvas);return tile}
 function trim(required){const keep=new Set(required.map(t=>t.key)),limit=Math.max(40,keep.size+6);if(tiles.size<=limit)return;const oldest=[...tiles.entries()].sort((a,b)=>a[1].used-b[1].used);for(const [id,tile]of oldest){if(tiles.size<=limit)break;if(!keep.has(id)){tile.canvas.remove();tiles.delete(id)}}}
 function warm(){cancelWarm();if(!book||$('#editor').hidden||gesture||pinch||active)return;syncScene();const expected=stamp,queue=visibleTiles(book.view,tileSize).filter(t=>!tiles.has(t.key));function step(){job=0;if(expected!==key()||gesture||pinch||active)return;const tile=queue.shift();if(tile)makeTile(tile);if(queue.length)job=setTimeout(step,8);else trim(visibleTiles(book.view,tileSize))}if(queue.length)job=setTimeout(step,24)}
 function background(){host.style.background=paperColor(book);if(!book.backgroundImage){paper.style.display='none';return}paper.style.display='block';const next=book.backgroundImage+':'+book.backgroundOpacity+':'+board.width+':'+board.height;if(paperStamp===next)return;paperStamp=next;paper.width=board.width;paper.height=board.height;paintPaper(paper.getContext('2d',{alpha:false}),W,H,book.view,{...book,grid:'none'},DPR)}
 function begin(){cancelWarm();syncScene();panning=true;window.permutaPanning=true;initialPending=visibleTiles().some(t=>!tiles.has(t.key));fallback.style.display=initialPending?'block':'none';if(initialPending){fallbackView={...(nativeRender.view||book.view)};fallback.width=board.width;fallback.height=board.height;fallback.getContext('2d',{alpha:false}).drawImage(board,0,0);fallback.style.willChange='transform'}background();host.style.display='block';board.style.opacity='0';over.style.opacity='0'}
 function present(){if(!panning)begin();const v=book.view;surface.style.transform='translate3d('+v.x+'px,'+v.y+'px,0)';if(initialPending)fallback.style.transform='translate3d('+(v.x-fallbackView.x)+'px,'+(v.y-fallbackView.y)+'px,0)';const needed=visibleTiles(v),missing=needed.filter(t=>!tiles.has(t.key));if(!missing.length)initialPending=false;fallback.style.display=initialPending?'block':'none';surface.style.visibility=initialPending?'hidden':'visible';const queue=missing.length?missing:visibleTiles(v,tileSize*.65).filter(t=>!tiles.has(t.key));if(queue.length&&!job){const expected=stamp;job=setTimeout(()=>{job=0;if(!panning||stamp!==expected)return;const t=queue[0];if(t&&!tiles.has(t.key))makeTile(t);invalidate()},0)}trim(visibleTiles(v,tileSize*.65));}
 function end(){if(!panning)return;panning=false;window.permutaPanning=false;cancelWarm();host.style.display='none';board.style.opacity='';over.style.opacity='';fallback.style.willChange='auto';origin=null}
 render=function(){if(book&&gesture?.kind==='pan'&&!textEditing&&!snapPreview){present();return}end();nativeRender();warm()};
 renderOverlay=function(){if(panning)return;nativeOverlay()};
 window.permutaNavigationBaseline=nativeRender;
 window.permutaNavigationStats=()=>({tiles:tiles.size,panning,compositor:true,tileResolution:Math.min(DPR,1.5)});
 document.addEventListener('visibilitychange',()=>{if(document.hidden){end();cancelWarm()}else invalidate()});
}
