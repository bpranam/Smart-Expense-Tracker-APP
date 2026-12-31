"""Sign locally using Android SDK build-tools. Never send or store passwords here."""
from pathlib import Path
import os, subprocess, sys, re, tempfile
root=Path(__file__).resolve().parent
os.chdir(root)
if len(sys.argv)!=2:
    sys.exit('Run python sign_update.py PATH_TO_ORIGINAL_KEYSTORE')
expected='b5240b8081e5fd0833d4aae445708cb80f505d322ce98ab7e24942bb9d460164'
tool=os.environ.get('APKSIGNER','apksigner.bat' if os.name=='nt' else 'apksigner')
def certificate(apk):
    text=subprocess.check_output([tool,'verify','--print-certs',str(apk)],text=True)
    hashes=re.findall(r'certificate SHA-256 digest: ([0-9a-f]+)',text,re.I)
    if not hashes or hashes[0].lower()!=expected:
        sys.exit('Wrong signing certificate. No update released. Keep the installed app.')
certificate('base.apk')
subprocess.run([sys.executable,'build.py'],check=True)
with tempfile.TemporaryDirectory(dir=root) as folder:
    apk=Path(folder)/'signed.apk'
    subprocess.run([tool,'sign','--ks',sys.argv[1],'--out',str(apk),'update-unsigned.apk'],check=True)
    certificate(apk)
    apk.replace('ADP-Tracker-1.8.apk')
print('Verified matching signer. Install ADP-Tracker-1.8.apk over version 1.7.')
