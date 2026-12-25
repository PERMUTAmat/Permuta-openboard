(async()=>{try{
 const check=(v,m)=>{if(!v)throw Error(m)},wait=ms=>new Promise(r=>setTimeout(r,ms));await wait(100);const originalFetch=window.fetch;
 await new Promise(r=>setTimeout(r,10));check(/^\d+\.\d+\.\d+$/.test(PermutaUpdates.current),'missing installed version');
 check(PermutaUpdates.newer('v0.1.100','0.1.92')&&!PermutaUpdates.newer('v0.1.9','0.1.92'),'numeric version comparison');
 const key='permuta-release-check-v1';localStorage.removeItem(key);let calls=0;window.fetch=async(url,options)=>{if(String(url).includes('api.github.com')){calls++;check(options.credentials==='omit'&&options.referrerPolicy==='no-referrer','unnecessary credentials');return{ok:true,json:async()=>({tag_name:'v999.0.0',draft:false,prerelease:false})}}return originalFetch(url,options)};
 await PermutaUpdates.check();const notice=$('#updateNotice'),link=notice?.querySelector('a');check(notice&&notice.textContent.includes('999.0.0'),'update notice missing');check(link.href==='https://github.com/PERMUTAmat/Permuta-openboard/releases/latest','unsafe download destination');
 await PermutaUpdates.check();check(calls===1,'repeated network request despite cache');let native=0;window.PermutaAndroid={openDownloadPage:()=>native++};link.click();check(native===1,'Android link did not open external download');delete window.PermutaAndroid;
 notice.remove();localStorage.removeItem(key);window.fetch=async(url,opts)=>String(url).includes('api.github.com')?{ok:true,json:async()=>({tag_name:'v'+PermutaUpdates.current})}:originalFetch(url,opts);await PermutaUpdates.check();check(!$('#updateNotice'),'same version notified');
 localStorage.removeItem(key);window.fetch=async(url,opts)=>{if(String(url).includes('api.github.com'))throw Error('offline');return originalFetch(url,opts)};await PermutaUpdates.check();check(!$('#updateNotice'),'offline notice');window.fetch=originalFetch;
 await fetch('/test-result',{method:'POST',body:'PASS visible home update notice, numeric version comparison, trusted download, native Android external link, cache, current version and offline behavior'});
 }catch(e){await fetch('/test-result',{method:'POST',body:'FAIL '+e.stack})}})();
