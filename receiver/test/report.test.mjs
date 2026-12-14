import test from "node:test";
import assert from "node:assert/strict";
import {sanitize} from "../src/report.mjs";
const id="12345678-1234-1234-1234-123456789abc";
test("allowlist drops private fields and id",()=>{
 const r=sanitize({id,sdk:32,vin:"SECRET",events:[{state:"PLAYING",sessions:1,title:true,artist:true,raw:"PRIVATE"}]});
 assert.match(r.text,/PLAYING sessions=1 title=true artist=true/);
 assert.doesNotMatch(r.text,/SECRET|PRIVATE|12345678/);
});
test("reject injected state and oversized event list",()=>{
 assert.throws(()=>sanitize({id,sdk:32,events:[{state:"SECRET",sessions:1,title:true,artist:true}]}));
 assert.throws(()=>sanitize({id,sdk:32,events:Array(121).fill({})}));
});

test("track changes do not disclose metadata",()=>{
 const r=sanitize({id,sdk:32,events:[{state:"PLAYING",sessions:1,title:true,artist:true,trackChanged:true,track:"PRIVATE SONG"}]});
 assert.match(r.text,/trackChanged=true/); assert.doesNotMatch(r.text,/PRIVATE SONG/);
 assert.throws(()=>sanitize({id,sdk:32,events:[{state:"PLAYING",sessions:1,title:true,artist:true,trackChanged:"PRIVATE"}]}));
});

test("ZLINK probe fields are allowlisted and private extras are dropped",()=>{
 const e={state:"UNKNOWN",sessions:1,title:false,artist:false,owner:"ZLINK",signal:"CONNECTED",mode:"carplay_wireless",installed:true,listening:true,zlinkSessions:1,raw:"SECRET"};
 const r=sanitize({id,sdk:29,events:[e]});
 assert.match(r.text,/owner=ZLINK signal=CONNECTED mode=carplay_wireless/);
 assert.doesNotMatch(r.text,/SECRET/);
 for (const key of ["owner","signal","mode","installed","listening","zlinkSessions"]) {
   assert.throws(()=>sanitize({id,sdk:29,events:[{...e,[key]:"PRIVATE"}]}));
 }
 assert.throws(()=>sanitize({id,sdk:29,events:[{...e,zlinkSessions:2}]}));
});
