"""Use a disposable AOSP 35 emulator with the current test fixture. No network requests."""
import shlex
from smoke import pkg, shell, start, tap, shown

release = 'https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test16/OpenWithStyle-2.0.0-test16.apk'
alias = 'DownloadLinkActivity'

def query(url, mime=None):
    return shell('cmd','package','query-activities','--brief','-p',pkg,
                 '-a','android.intent.action.VIEW','-c','android.intent.category.BROWSABLE',
                 '-d',shlex.quote(url),*(['-t',mime] if mime else []))

def change(option):
    tap('Link handlers')
    tap(option)
    assert 'MP4 link check' in shown()  # Wait for the registration dialog to close.

assert 'Success' in shell('pm','clear',pkg)
start()
tap('Web links')
change('Restore defaults')
assert alias in query(release), query(release)
for ext in 'apk xapk apkm apks zip rar 7z tar gz pdf docx xlsx pptx iso img exe msi dmg torrent'.split():
    for url in ['http://example.invalid/a.'+ext, 'https://example.invalid/v1.2.3/a.b.c.d.e.'+ext+'?x=.mp4#f']:
        assert alias in query(url),url
for path in ['/', '/a.apk.txt','/a.zip/index','/a.mp4','/download?file=test.apk','/aapk']:
    assert alias not in query('https://example.invalid'+path),path
assert alias not in query('file:///download.apk')
change('Download links')
assert alias not in query(release)
assert 'VideoFileHandlerActivity' in query('http://example.invalid/v.mp4')
assert 'ExtraFileActivity' in query('content://example.invalid/a.apk','application/vnd.android.package-archive')
change('Video links only')
assert alias not in query(release)
change('Download links')
assert alias in query(release) and 'SiteHandlerActivity' not in query(release)
change('Restore defaults')
tap('Check next link')
shell('am','start','-W','-a','android.intent.action.VIEW','-d',shlex.quote(release+'?x=%2F&x=a+b#part'),'-n',pkg+'/com.aboutmycode.betteropenwith.'+alias)
assert 'Downloads  ·' in shown()
tap('Test player')
assert 'Exact download delivered' in shown()
start()
tap('Web links')
assert 'Received: Download links' in shown() and 'github.com' not in shown()
shell('input','swipe','400','1150','400','350','300')
tap('Compare APK handlers')
report=shown()
assert 'APK handlers' in report and 'DownloadLinkActivity' in report and 'github.com' not in report
print('GitHub URL, 19 extensions, isolation, toggle, receipt and exact download delivery passed')
