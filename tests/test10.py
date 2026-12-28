"""Disposable English AOSP 35 emulator. Install upstream and the fixture too."""
from smoke import pkg, shell, shown, start, tap, send

url = 'http://192.0.2.33:18080/sample/clip.mp4'
def query(data=url, mime=None):
    return shell('cmd','package','query-activities','--brief','-p',pkg,
                 '-a','android.intent.action.VIEW','-d',data,*(['-t',mime] if mime else []))

def setup():
    start()
    tap('Web links')
    assert 'Link handlers' in shown(), 'Web links has no Link handlers controls'

def change(option):
    tap('Link handlers')
    tap(option)
    assert 'Link handlers' in shown() and 'MP4 link check' in shown()

assert 'Success' in shell('pm','clear',pkg)
setup()
change('Video links only')
assert 'SiteHandlerActivity' not in query() and 'VideoFileHandlerActivity' in query()
assert 'VideoStreamHandlerActivity' in query(url,'video/mp4')
assert pkg+'/' not in query('https://example.invalid/')
change('Video extensions')
assert pkg+'/' not in query()
assert pkg+'/' in query('content://example.invalid/sample','video/mp4')
assert 'VideoStreamHandlerActivity' in query(url,'video/mp4')
change('Typed video links')
assert pkg+'/' not in query(url,'video/mp4')
change('Restore defaults')
assert 'SiteHandlerActivity' in query() and 'VideoFileHandlerActivity' in query()
assert 'VideoStreamHandlerActivity' in query(url,'video/mp4')
tap('Compare handlers')
assert 'Non-browser' in shown()
shell('input','keyevent','BACK')
tap('Check next link')
assert 'Waiting' in shown()
shell('am','start','-W','-n',pkg+'/com.aboutmycode.openwith.app.VideoFileHandlerActivity',
      '-a','android.intent.action.VIEW','-d',url,'-c','android.intent.category.BROWSABLE','-f','0x10000400')
assert 'Test player' in shown()
send()
setup()
report=shown()
assert 'Received: Video extensions' in report and 'Non-browser: yes' in report
assert '192.0.2.' not in report and 'clip.mp4' not in report
tap('Clear check')
assert 'Received:' not in shown()
print('Independent registrations, local file isolation, reset and one-shot receipt passed')
