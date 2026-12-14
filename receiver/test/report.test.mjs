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
