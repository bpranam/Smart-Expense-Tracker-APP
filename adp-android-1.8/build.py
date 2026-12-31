"""Repackage the supplied ADP 1.7 bridge and replace only scanner assets and manifest."""
from pathlib import Path
from hashlib import sha256
import struct as st, json, zipfile,sys
root=Path(__file__).resolve().parent
side='--separate' in sys.argv
base=root/'base.apk'
if sha256(base.read_bytes()).hexdigest()!='1fbd418c66ea13ec6467255382d4e6297072100d4a6ced0c1a65701b324203d8':
    raise ValueError('Expected original ADP Tracker 1.7 APK')
def u(n):return st.pack('<I',n)
def manifest(src):
    b=bytearray(src)
    i=8
    while i<len(b):
        t,h,n=st.unpack_from('<HHI',b,i)
        if t==1:
            count,styles,flags,start=st.unpack_from('<4I',b,i+8)
            assert not styles and not flags&256
            pool=bytearray()
            for j in range(count):
                k=i+h+4*j
                p=i+start+st.unpack_from('<I',b,k)[0]
                length=st.unpack_from('<H',b,p)[0]
                text=b[p+2:p+2+length*2].decode('utf-16le')
                if text=='1.7':text='1.8'
                if side:
                    text={'.Main':'com.adptracker.Main','.Alerts':'com.adptracker.Alerts','com.adptracker':'com.adptracker.scan','ADP Tracker':'ADP Scan 1.8','ADP Tracker payment alerts':'ADP Scan 1.8 alerts'}.get(text,text)
                b[k:k+4]=u(len(pool))
                pool+=st.pack('<H',len(text))+text.encode('utf-16le')+bytes(2)
            pool+=bytes(-len(pool)%4)
            b[i+start:i+n]=pool
            n=start+len(pool)
            b[i+4:i+8]=u(n)
        if t==258 and st.unpack_from('<I',b,i+20)[0]==30:
            assert b[i+40:i+44]==u(8) and b[i+52:i+56]==u(8)
            b[i+52:i+56]=u(9)
        i+=n
    b[4:8]=u(len(b))
    return b

def reader(js):
    worker=json.loads(js.split('window.workerSource=',1)[1].strip().rstrip(';'))
    # Feed the packaged WASM bytes directly. No network request or blob URL.
    prefix='data:application/octet-stream;base64,AGFzb'
    begin=worker.index(prefix)+len(prefix)-5
    end=worker.index('"',begin)
    data=worker[begin:end]
    worker=worker[:begin]+worker[end:]
    worker=worker.replace('await TesseractCore({TesseractProgress:',"await TesseractCore({wasmBinary:Uint8Array.from(atob('"+data+"'),c=>c.charCodeAt(0)),TesseractProgress:")
    assert 'wasmBinary:Uint8Array' in worker
    return """(function(scope){
async function read(input){
 let result
 const self={postMessage:value=>{result=value},location:scope.location}
"""+worker+"""
 await self.onmessage({data:input})
 return result
}
if(typeof document==='undefined')scope.onmessage=async e=>scope.postMessage(await read(e.data))
else scope.adpRead=read
})(globalThis);
"""
def page(s):
    start=s.index('let scanJob=')
    end=s.index('function receiptDate(',start)
    pixels=s[s.index('function imagePixels(',start):s.index('async function scanPhoto(',start)]
    s=s[:start]+(root/'reader-ui.js').read_text()+pixels+s[end:]
    old='const v=original|| (cur?reread:0)'
    assert old in s
    s=s.replace(old,"""// A leading rupee glyph sometimes becomes a digit in the full-line pass.
 const v=cur&&reread&&check.conf>=78?reread:original||(cur?reread:0)""")
    s=s.replace('The image was not clear enough to save automatically.','Compare this amount and date with the screenshot before saving.')
    return s

out=root/('separate-unsigned.apk' if side else 'update-unsigned.apk')
with zipfile.ZipFile(base) as src,zipfile.ZipFile(out,'w') as dst:
    for entry in src.namelist():
        if entry.startswith('META-INF/'):continue
        data=src.read(entry)
        if entry=='AndroidManifest.xml':data=manifest(data)
        if entry=='assets/index.html':data=page(data.decode()).encode()
        if entry=='assets/engine.js':data=reader(data.decode()).encode()
        z=zipfile.ZipInfo(entry)
        if entry=='resources.arsc':
            pad=(-(dst.fp.tell()+30+len(entry)))%4
            if pad:z.extra=st.pack('<HH',0xcafe,pad)+bytes(pad)
        else:z.compress_type=zipfile.ZIP_DEFLATED
        dst.writestr(z,data)
print(out)
