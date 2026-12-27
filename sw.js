const CACHE="sohoj-arabic-v2-20261227";
const CORE=["./","./index.html","./vocabulary.json","./saudi-phrases.json","./manifest.webmanifest"];
self.addEventListener("install",e=>e.waitUntil(caches.open(CACHE).then(c=>c.addAll(CORE)).then(()=>self.skipWaiting())));
self.addEventListener("activate",e=>e.waitUntil(caches.keys().then(keys=>Promise.all(keys.filter(k=>k.startsWith("sohoj-arabic-")&&k!==CACHE).map(k=>caches.delete(k)))).then(()=>self.clients.claim())));
self.addEventListener("fetch",e=>{
 const req=e.request,url=new URL(req.url);
 if(req.method!=="GET"||url.origin!==self.location.origin||!url.href.startsWith(self.registration.scope))return;
 e.respondWith((async()=>{const cache=await caches.open(CACHE);
 try{const response=await fetch(req);if(response.ok)await cache.put(req,response.clone());return response}
 catch(err){const stored=await cache.match(req,{ignoreSearch:true});if(stored)return stored;if(req.mode==="navigate")return (await cache.match("./index.html"))||(await cache.match("./"));return new Response("Offline",{status:503})}
 })())
});
