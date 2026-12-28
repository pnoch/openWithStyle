"""Exercise offline sample read grants on a disposable emulator with the test APK."""
from smoke import pkg, shell, shown, start, tap

assert 'Success' in shell('pm','clear',pkg)
start()
tap('HarmonyOS experiments')
assert 'Local samples' not in shown()
tap('Enable system tools')
tap('Huawei entries')
tap('Exported activities')
assert 'FeatureFramework' in shown()
shell('input','keyevent','BACK')
for title, kind in [('PDF','application/pdf'), ('Video','video/mp4'), ('Audio','audio/mpeg'), ('Image','image/jpeg')]:
    start()
    tap('HarmonyOS experiments')
    tap('Local samples')
    tap(title)
    view = shown()
    assert 'Open with' in view and 'Huawei Preview' not in view
    tap('Test player')
    assert 'Read sample ' + kind in shown(), kind
print('Local PDF, MP4, MP3 and JPEG samples readable with read-only grants')
