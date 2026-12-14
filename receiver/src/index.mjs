import { sanitize } from "./report.mjs";
const TTL=7*24*60*60*1000;
const headers={"Cache-Control":"no-store","X-Content-Type-Options":"nosniff","X-Robots-Tag":"noindex, nofollow"};
const plain=(s,status=200)=>new Response(s,{status,headers:{...headers,"Content-Type":"text/plain; charset=utf-8"}});
const ack=(id)=>new Response(JSON.stringify({id}),{headers:{...headers,"Content-Type":"application/json"}});
export default {
  async fetch(request,env) {
    const path=new URL(request.url).pathname;
    if (path==="/latest.txt" && request.method==="GET") {
      if(env.PUBLIC_READ!=="true") return plain("Not enabled",404);
    } else if(path==="/report" && request.method==="POST") {
      if(!env.WRITE_TOKEN || request.headers.get("Authorization")!=="Bearer "+env.WRITE_TOKEN) return plain("Unauthorized",401);
    } else return plain("Not found",404);
    return env.REPORTS.get(env.REPORTS.idFromName("audi-single-channel")).fetch(request);
  }
};
export class Reports {
  constructor(ctx,env) { this.ctx=ctx; this.env=env; }
  async fetch(request) {
    const storage=this.ctx.storage;
    if(request.method==="GET") {
      const last=await storage.get("latest");
      return last && last.expires>Date.now()?plain(last.text):plain("No current report",404);
    }
    let input;
    try {
      const reader=request.body?.getReader();
      if(!reader) return plain("Missing body",400);
      const chunks=[]; let size=0;
      while(true) {
        const {done,value}=await reader.read(); if(done) break;
        size+=value.byteLength; if(size>16384){await reader.cancel();return plain("Too large",413);}
        chunks.push(value);
      }
      const bytes=new Uint8Array(size);let offset=0;
      for(const chunk of chunks){bytes.set(chunk,offset);offset+=chunk.byteLength;}
      input=sanitize(JSON.parse(new TextDecoder().decode(bytes)));
    } catch { return plain("Invalid report",400); }
    const result=await storage.transaction(async tx=>{
      const now=Date.now();
      const last=await tx.get("latest");
      let seen=await tx.get("seen")??[];
      seen=seen.filter(x=>x.expires>now).slice(-99);
      if(seen.some(x=>x.id===input.id)) return "duplicate";
      if(last && now-last.created<10000) return "limited";
      const expires=now+TTL;
      await tx.put("latest",{text:input.text,created:now,expires});
      await tx.put("seen",[...seen,{id:input.id,expires}]);
      return "stored";
    });
    if(result==="limited") return plain("Retry later",429);
    if(result==="stored") await storage.setAlarm(Date.now()+TTL);
    return ack(input.id);
  }
  async alarm() {
    const s=this.ctx.storage;
    const last=await s.get("latest");
    if(last && last.expires>Date.now()) {await s.setAlarm(last.expires);return;}
    await s.deleteAll();
  }
}
