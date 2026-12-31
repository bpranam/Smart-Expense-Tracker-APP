let scanJob=0, cancelReader=null, fallbackLoad=null
function haltScan(){
 scanJob++
 if(cancelReader)cancelReader()
}
function selectScreenshot(){
 closeSheet()
 if(native&&native.pickScreen)native.pickScreen()
 else $('photo').click()
}
$('photo').onchange=async e=>{
 const file=e.target.files[0];e.target.value=''
 if(!file)return
 const url=URL.createObjectURL(file)
 try{await scanPhoto(url)}finally{URL.revokeObjectURL(url)}
}
function pickedImage(){
 const data=native.screenshot()
 if(!data)return toast('Cannot open image. Choose a screenshot.')
 scanPhoto('data:image/jpeg;base64,'+data)
}
function loadPreview(img,url){
 return new Promise((resolve,reject)=>{
  img.onload=()=>resolve()
  img.onerror=()=>reject(Error('decode'))
  img.src=url
 })
}
function workerScan(payload){
 return new Promise((resolve,reject)=>{
  const worker=new Worker('engine.js')
  const finish=(data,error)=>{
   clearTimeout(timer)
   worker.terminate()
   cancelReader=null
   if(error)reject(Error('worker'))
   else resolve(data)
  }
  const timer=setTimeout(()=>finish(null,true),35000)
  cancelReader=()=>finish(null,true)
  worker.onerror=e=>{e.preventDefault();finish(null,true)}
  worker.onmessageerror=()=>finish(null,true)
  worker.onmessage=e=>finish(e.data,!e.data||typeof e.data.tsv!=='string')
  // Keep the original pixels for WebViews that fail after worker creation.
  worker.postMessage(payload)
 })
}
function loadFallback(){
 if(!fallbackLoad)fallbackLoad=new Promise((resolve,reject)=>{
  const script=document.createElement('script')
  script.onload=()=>typeof window.adpRead==='function'?resolve():reject(Error('reader'))
  script.onerror=()=>reject(Error('reader'))
  script.src='engine.js'
  document.head.appendChild(script)
 }).catch(e=>{fallbackLoad=null;throw e})
 return fallbackLoad
}
async function readPixels(payload,token){
 try{return await workerScan(payload)}
 catch(e){
  if(token!==scanJob)return
  await loadFallback()
  if(token!==scanJob)return
  const result=await window.adpRead(payload)
  if(!result||typeof result.tsv!=='string')throw Error('reader')
  return result
 }
}
async function scanPhoto(url){
 haltScan()
 const token=scanJob
 sheet('Reading payment','<div class="card pad center"><img id=thumb alt="Selected screenshot" style="max-width:100%;max-height:34vh;border-radius:14px"><h3>Checking amount and date…</h3><progress style="width:90%"></progress><small>Read on your phone. The screenshot is not saved.</small></div>'+cta('Cancel','closeSheet()','soft'))
 try{
  const img=$('thumb')
  await loadPreview(img,url)
  if(token!==scanJob)return
  const pixels=imagePixels(img)
  const result=await readPixels(pixels,token)
  if(token!==scanJob)return
  scanResult(result.tsv,pixels.h,result.check)
 }catch(error){
  if(token!==scanJob)return
  const message=error.message==='decode'?'Choose a PNG or JPEG image.':'The reader could not finish. Try cropping to the payment status, amount and date, or update Android System WebView.'
  sheet('Scan interrupted','<p>'+message+' No expense was added by this scan.</p>'+cta('Choose another screenshot','selectScreenshot()')+cta('Close','closeSheet()','soft'))
 }
}
