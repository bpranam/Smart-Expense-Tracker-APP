const vm=require('node:vm'),fs=require('node:fs'),assert=require('node:assert/strict')
const {execFileSync}=require('node:child_process')
const read=path=>execFileSync(process.env.PYTHON||'python',['-c','import zipfile,sys;sys.stdout.buffer.write(zipfile.ZipFile(sys.argv[1]).read(sys.argv[2]))',process.argv[2]||'update-unsigned.apk','assets/'+path],{maxBuffer:15000000,encoding:'utf8'})
const engine=read('engine.js'),html=read('index.html')
const raw=require('node:zlib').inflateSync(Buffer.from(fs.readFileSync('receipt.txt','utf8'),'base64'))
const pixels={buffer:Uint8Array.from(raw).buffer,w:800,h:1100}
const env={atob,console,TextDecoder,TextEncoder,performance,setTimeout,clearTimeout,URL,location:{href:'file:///android_asset/engine.js'}}
const fields={}
const app=vm.createContext({...env,document:{getElementById:id=>id==='thumb'?null:(fields[id]??={}),body:{style:{}},createElement:()=>({}),head:{appendChild:script=>{vm.runInContext(engine,app);script.onload()}}}})
app.window=app
const code=html.slice(html.indexOf('const $=id=>'),html.lastIndexOf('</script>'))
new vm.Script(code)
vm.runInContext(code.slice(0,code.lastIndexOf('\nstart()')),app)
;(async()=>{
 let result
 const ctx=vm.createContext({...env,importScripts(){},postMessage:r=>result=r})
 vm.runInContext(engine,ctx)
 await ctx.onmessage({data:pixels})
 assert.ok(result.tsv,result.error)
 const value=app.interpretReceipt(result.tsv,pixels.h,result.check)
 assert.equal(value.v,125050)
 assert.equal(value.d,'2025-12-12')
 assert.equal(value.reliable,false)
 assert.equal(value.category,'Food')
 console.log('Worker: corrected rupee misread, confirmation required')
 // No Worker constructor or fetch in the simulated fallback WebView.
 const fallback=await app.readPixels(pixels,0)
 assert.equal(fallback.tsv,result.tsv)
 console.log('Offline fallback: identical receipt text')
 for(const status of ['Pending','Failed','Received','Refunded']){
  const tsv=result.tsv.replace('Payment',status)
  assert.equal(app.interpretReceipt(tsv,pixels.h,result.check).blocked,true)
 }
 const review=vm.runInContext('interpretReceipt',app)
 const confirmed=review(result.tsv.replace('41,250.50','1,250.50'),pixels.h,result.check)
 assert.equal(confirmed.reliable,true)
 let title,added=0
 app.sheet=t=>title=t
 app.commitScan=()=>added++
 app.scanResult(result.tsv,pixels.h,result.check)
 assert.equal(title,'Check payment')
 vm.runInContext("rows=[['abc','2025-12-12','Food',125050,'Lunch']]",app)
 app.scanResult(result.tsv.replace('41,250.50','1,250.50'),pixels.h,result.check)
 assert.equal(title,'Possible duplicate')
 assert.equal(added,0)
 console.log('Review, payment status and duplicate checks passed')
})().catch(e=>{console.error(e);process.exitCode=1})
