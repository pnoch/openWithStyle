"""Disposable AOSP 35: both selector APKs and test fixture installed. Restore browser after checks."""
from smoke import pkg, shell, shown, start, tap

role = 'android.app.role.BROWSER'
upstream = 'com.aboutmycode.betteropenwith'
url = 'http://192.0.2.33:18080/dummy1234567/example-final-master-full30.mp4'
view = ['-a','android.intent.action.VIEW','-d',url]
categories = ['-c','android.intent.category.DEFAULT','-c','android.intent.category.BROWSABLE']
def resolve(*args):
    return shell('cmd','package','resolve-activity','--brief',*args)

def browser(package):
    shell('cmd','role','add-role-holder',role,package)
    assert shell('cmd','role','get-role-holders',role).strip() == package

assert 'Success' in shell('pm','clear',pkg)
original = shell('cmd','role','get-role-holders',role).strip()
assert original, 'Expected an initial browser on the test emulator'
try:
    for app in (upstream,pkg):
        for args,alias in [([], 'VideoFileHandlerActivity'), (['-t','video/mp4'],'VideoStreamHandlerActivity')]:
            matches = shell('cmd','package','query-activities','--brief',*view,*args)
            assert any(app+'/' in line and alias in line for line in matches.splitlines()), matches
    for app in (upstream,pkg):
        browser(app)
        result = resolve(*view,*categories)
        assert app+'/' in result, result
    shell('am','start','-W',*view,*categories)
    assert 'Test player' in shown() and 'Open with' in shown()
    print('Both selectors match a port and nested MP4 path. Browser role selects the browsable recipient.')
    share = ['-a','android.intent.action.SEND','-t','text/plain','-p',pkg]
    result = resolve(*share)
    assert pkg+'/' in result, 'Missing shared-link receiver: '+result
    tap('Test player',True)
    tap('Auto-open for Video')
    start()
    tap('Web links')
    assert 'Default browser: Open With Style' in shown()
    assert 'No link opened' in shown()
    shell('am','start','-W','-f','0x10008000','-n',pkg+'.test/.Sender','--ez','share','true')
    assert 'Cancel' not in shown(), 'A shared link started the auto-open timer'
    tap('Test player')
    assert 'System URL delivered' in shown()
    for value in ['file:///tmp/example.mp4','content://example.invalid/1','javascript:example','https://example.invalid/a%20b.mp4\\ https://example.invalid/other']:
        start()
        shell('am','start','-W',*share,'--es','android.intent.extra.TEXT',value)
        assert 'Content preferences' in shown()
    print('Setup status, shared signed URL delivery and non-link rejection passed')
finally:
    browser(original)
