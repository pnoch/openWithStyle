"""Offline GitHub release page registration and forwarding on a disposable AOSP emulator."""
import shlex
from smoke import pkg, shell, start, tap, shown

page = 'https://github.com/pnoch/openWithStyle/releases/tag/v2.0.0-test17'
asset = 'https://github.com/pnoch/openWithStyle/releases/download/v2.0.0-test17/OpenWithStyle-2.0.0-test17.apk'
alias = 'GitHubReleaseActivity'

def query(url):
    return shell('cmd','package','query-activities','--brief','-p',pkg,
                 '-a','android.intent.action.VIEW','-c','android.intent.category.BROWSABLE',
                 '-d',shlex.quote(url))

def change(option):
    tap('Link handlers')
    tap(option)
    assert 'MP4 link check' in shown()

assert 'Success' in shell('pm','clear',pkg)
start()
tap('Web links')
change('Restore defaults')
for url in [page, page+'?x=%2F&x=a+b#assets', 'http://github.com/a/b/releases/tag/x',
            'https://github.com/other/project.name/releases/tag/beta/v1.2.3']:
    assert alias in query(url), query(url)
for url in [asset, page.replace('github.com','github.com.example.org'),
            page.replace('releases/tag','tree'),page.replace('releases/tag','other/releases/tag'),
            'https://github.com/a/b/releases/tag/', 'https://github.com/a/b/issues/3',
            'https://github.com/a/b?next=/releases/tag/v1']:
    assert alias not in query(url), url
change('GitHub release pages')
assert alias not in query(page) and 'DownloadLinkActivity' in query(asset)
change('Video links only')
assert alias not in query(page)
change('GitHub release pages')
assert alias in query(page) and 'SiteHandlerActivity' not in query(page)
change('Download links')
assert alias in query(page) and 'DownloadLinkActivity' not in query(asset)
change('Restore defaults')
tap('Check next link')
shell('am','start','-W','-a','android.intent.action.VIEW','-d',shlex.quote(page+'?x=%2F&x=a+b#assets'),
      '-n',pkg+'/com.aboutmycode.betteropenwith.'+alias)
assert 'Links  ·' in shown()
tap('Test player')
assert 'Exact page delivered' in shown()
start()
tap('Web links')
assert 'Received: GitHub release pages' in shown() and 'github.com' not in shown()
shell('input','swipe','400','1150','400','350','300')
tap('Compare GitHub release handlers')
report = shown()
assert 'GitHub release handlers' in report and alias in report and 'github.com' not in report
print('GitHub release tags, registration boundaries, switches, exact forwarding and diagnostics passed')
