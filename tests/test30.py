"""Disposable Android 15 emulator, 1080x2400 at 320 dpi. Install the test player too."""
import shlex
from smoke import pkg, shell, shown, start, tap

assert shell('getprop','ro.kernel.qemu').strip() == '1'
lan = 'http://172.20.0.9:18080/sample/play.html?key=%2B&key=a+b#full'
bare = 'http://172.20.0.9:18080/sample/watch'
public = 'https://example.invalid/sample/watch'
plain = 'PlainWebActivity'
html = 'HtmlPageActivity'

def query(url, browser=False):
    categories = ['-c','android.intent.category.BROWSABLE'] if browser else []
    return shell('cmd','package','query-activities','--brief','-p',pkg,
                 '-a','android.intent.action.VIEW',*categories,'-d',shlex.quote(url))

def settings():
    start()
    tap('Web links')

def options():
    tap('Link handlers')
    tap('EMUI and LAN')

def launch(alias, url):
    shell('am','start','-W','-a','android.intent.action.VIEW','-n',
          pkg+'/com.aboutmycode.betteropenwith.'+alias,'-d',shlex.quote(url))

# A previously foregrounded player task can be brought back by NEW_TASK.
assert 'Success' in shell('pm','clear',pkg+'.test')
assert 'Success' in shell('pm','clear',pkg)
settings()
tap('Link handlers')
tap('Restore defaults')
assert 'MP4 link check' in shown()
assert plain not in query(lan) and html not in query(lan)
options()
tap('HTML pages')
assert 'MP4 link check' in shown()
assert html in query(lan, True) and plain not in query(lan)
assert html in query('https://example.invalid/v1.2/view.htm#part')
for url in [bare, public, public+'?file=video.html', public+'.html/other', 'file:///page.html']:
    assert html not in query(url)
options()
tap('EMUI compatibility')
assert 'MP4 link check' in shown()
for url in [lan,bare,public]:
    assert plain in query(url) and plain not in query(url, True)
assert plain not in query('file:///sample')
options()
tap('Compare web pages')
report = shown()
assert 'HTML page' in report and 'Extensionless' in report and '172.20.' not in report
shell('input','keyevent','BACK')
tap('Check next link')
launch(html,lan)
assert 'Test player' in shown()
tap('Test player')
assert 'Exact HTML delivered' in shown()
settings()
assert 'Received: HTML pages' in shown() and 'key=' not in shown()
options()
tap('Always ask for LAN pages')
assert 'MP4 link check' in shown()
launch(plain,bare)
tap('Test player',True)
tap('Auto-open for Links')
launch(plain,public)
assert 'Test player in ' in shown()
shell('input','keyevent','BACK')
launch(plain,bare)
ui = shown()
assert 'Test player' in ui and 'Cancel' not in ui
settings()
tap('Link handlers')
tap('Video links only')
assert 'MP4 link check' in shown()
assert plain not in query(lan) and html not in query(lan)
tap('Link handlers')
tap('Restore defaults')
assert 'MP4 link check' in shown()
assert 'SiteHandlerActivity' in query(lan) and html not in query(lan) and plain not in query(lan)
print('Optional handlers, plain vs browsable, HTML boundaries, exact URL, LAN pause and reset passed')
