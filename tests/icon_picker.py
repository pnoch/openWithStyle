"""Disposable English AOSP 35 with DocumentsUI, test player and Pillow. Clears settings."""
import io
import subprocess
import tempfile
from PIL import Image
from smoke import pkg, shell, screen, tap, send, shown

assert shell('getprop','ro.kernel.qemu').strip() == '1'
assert 'Success' in shell('pm','clear',pkg)
color = (244,32,90)
path = '/sdcard/Download/ows33-icon-test.png'
with tempfile.NamedTemporaryFile(suffix='.png') as f:
    Image.new('RGB',(120,100),color).save(f.name)
    subprocess.run(['adb','push',f.name,path],check=True)

def pixels():
    assert 'Test player' in shown()
    raw = subprocess.check_output(['adb','exec-out','screencap','-p'])
    colors = Image.open(io.BytesIO(raw)).convert('RGB').getcolors(1 << 24)
    return sum(count for count, rgb in colors if rgb == color)

def choose():
    tap('Test player',True)
    tap('Custom icon')

try:
    shell('am','broadcast','-a','android.intent.action.MEDIA_SCANNER_SCAN_FILE','-d','file://'+path)
    send()
    choose()
    tap('Choose image')
    tap(next(n.get('content-desc') for n in screen().iter('node') if n.get('content-desc').startswith('ows33-icon-test.png,')))
    assert pixels() > 2000
finally:
    shell('rm','-f',path)
send()
assert pixels() > 2000
choose()
tap('Original icon')
assert pixels() < 100
print('Image picker, rendered pixels, private thumbnail persistence and removal passed')
