(async()=>{try{
 const check=(v,m)=>{if(!v)throw Error(m)};await new Promise(r=>setTimeout(r,200));const b=defaultBook('Grid regression');library.books.push(b);openBook(b);setTool('pen');const beforePen=penSize,beforeInk=inkColor,pending=openSettings();await new Promise(r=>setTimeout(r,20));
 for(const name of ['shapeSize','shapeColor','shapeOpacity','autoShape','recognizeCurves','showShapeCenters','fillEnabled','fillColor','fillOpacity','showAngles'])check(document.querySelector('[name="'+name+'"]'),'missing geometry preference '+name);
 const size=document.querySelector('[name=shapeSize]');size.value=8;size.dispatchEvent(new Event('input',{bubbles:true}));check(shapeStyle.size===8&&penSize===beforePen,'shape thickness changed pen');const colorInput=document.querySelector('[name=shapeColor]');colorInput.value='#123456';colorInput.dispatchEvent(new Event('input',{bubbles:true}));check(shapeStyle.color==='#123456'&&inkColor===beforeInk,'shape color changed pen');$('#modal').close();await pending;
 const canvas=document.createElement('canvas');canvas.width=canvas.height=256;const ctx=canvas.getContext('2d'),original=CanvasPattern.prototype.setTransform;let matrix;CanvasPattern.prototype.setTransform=function(m){matrix=m;return original.call(this,m)};
 function traced(c){const trace=[],widths=[];for(const name of ['moveTo','lineTo','rect']){const original=c[name].bind(c);c[name]=(...args)=>{trace.push([name,...args]);return original(...args)}}const stroke=c.stroke.bind(c);c.stroke=(...args)=>{widths.push(c.lineWidth);return stroke(...args)};return{trace,widths,clear(){trace.length=widths.length=0}}}
 const actual=traced(ctx),referenceCanvas=document.createElement('canvas');referenceCanvas.width=referenceCanvas.height=256;const reference=traced(referenceCanvas.getContext('2d')),report=[];
 try{for(const grid of ['dots','hexagonal','isometric','music','ruled','engineering','squares']){let unit;
  for(const z of [1,.02,.5,2,8,64]){matrix=null;actual.clear();const view={x:17.25,y:-23.5,z},paper={bg:'#ffffff',grid,gridSpacing:32,transparentPaper:true};paintInfinitePaper(ctx,256,256,view,paper,1);
   if(matrix){if(z===1)unit=matrix.a;check(Math.abs(matrix.a/unit-z)<1e-6,'cached grid spacing snapped '+grid+' zoom '+z)}
   else{reference.clear();paintInfinitePaperVector(referenceCanvas.getContext('2d'),256/z,256/z,{x:view.x/z,y:view.y/z,z:1},paper,1);check(actual.trace.length===reference.trace.length,'vector world geometry count '+grid+' zoom '+z);
    actual.trace.forEach((entry,i)=>{const target=reference.trace[i];check(entry[0]===target[0],'path type');for(let j=1;j<entry.length;j++)check(Math.abs(entry[j]-target[j]*z)<1e-6,'vector geometry did not scale proportionally '+grid+' z '+z)});
    check(actual.widths.length===reference.widths.length,'vector stroke count');actual.widths.forEach((w,i)=>check(Math.abs(w-reference.widths[i]*z)<1e-6,'line width did not scale '+grid));
   }
  }report.push(grid)
 }}finally{CanvasPattern.prototype.setTransform=original}
 await fetch('/test-result',{method:'POST',body:'PASS geometry settings independence; cached and vector world geometry/line widths scale continuously .02-64: '+report.join(', ')});
}catch(e){await fetch('/test-result',{method:'POST',body:'FAIL '+e.stack})}})();
