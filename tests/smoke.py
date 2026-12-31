"""Run only on a disposable emulator with both selector APKs and the test APK installed."""
import os, re, subprocess, time, xml.etree.ElementTree as ET

assert os.environ['ANDROID_SERIAL'].startswith('emulator-')
pkg = 'app.openwithstyle.selector'
def shell(*args):
    return subprocess.check_output(['adb','shell',*args],text=True)

def screen():
    # During activity transitions a null root leaves the previous XML on disk.
    path = '/sdcard/selector-test.xml'
    for _ in range(3):
        shell('rm','-f',path)
        if 'dumped to' in shell('uiautomator','dump',path):
            return ET.fromstring(shell('cat',path))
    raise AssertionError('No current UI hierarchy available')

def tap(label,hold=False):
    tree = screen()
    for node in tree.iter('node'):
        if label in [node.get('text'),node.get('content-desc')]:
            x,y,r,b=map(int,re.findall(r'\d+',node.get('bounds')))
            point=[str((x+r)//2),str((y+b)//2)]
            if hold:
                # Let the selector's short entry animation finish before a long press.
                time.sleep(0.25)
                shell('input','swipe',*point,*point,'700')
            else:
                shell('input','tap',*point)
            return
    raise AssertionError((label,[n.get('text') for n in tree.iter('node') if n.get('text')]))

def start():
    shell('am','start','-W','-f','0x10008000','-n',pkg+'/com.aboutmycode.betteropenwith.HandlerListActivity')

def send():
    shell('am','start','-W','-f','0x10008000','-n',pkg+'.test/.Sender')

def fill(label, value):
    tap(label)
    shell('input','text',value)
    if 'mInputShown=true' in shell('dumpsys','input_method'):
        shell('input','keyevent','BACK')

def shown():
    return ET.tostring(screen(),encoding='unicode')

if __name__ == '__main__':
    assert 'Success' in shell('pm','clear',pkg)
    start()
    tap('Routing rules')
    tap('Add rule')
    fill('Exact host or IP, optional :port','10.0.0.8:8181')
    fill('Extension, e.g. mp4','mp4')
    tap('Always ask')
    tap('Show selected apps only')
    fill('Target packages, comma separated',pkg+'.test')
    tap('Save rule')
    assert 'Rule 1' in shown()
    send()
    view=shown()
    assert 'Rule applied' in view and 'Gallery' not in view and 'Better Open With' not in view
    tap('List')
    tap('Test player',True)
    tap('Add favorite')
    tap('Test player')
    assert 'Exact delivery' in ET.tostring(screen(),encoding='unicode')
    shell('am','start','-W','-f','0x10008000','-n',pkg+'.test/.Sender','--ez','pdf','true')
    tap('Test player')
    assert 'Grant delivered' in ET.tostring(screen(),encoding='unicode')
    send()
    tap('Test player',True)
    tap('Hide for Video')
    assert 'No matching apps' in shown()
    tap('Options')
    tap('Restore hidden apps')
    assert 'Test player' in shown()
    start()
    tap('Routing rules')
    tap('1. Rule 1')
    tap('Show selected apps only')
    tap('Open automatically')
    tap('Save rule')
    send()
    deadline=time.monotonic()+10
    while 'Exact delivery' not in shown():
        assert time.monotonic()<deadline, 'Countdown did not deliver'
    # Allow for UIAutomator waiting for the changing text to settle on cold starts.
    start()
    tap('Auto-open delay')
    tap('7 s')
    assert '7 s' in shown()
    send()
    cancel=next(n for n in screen().iter('node') if 'Cancel' in n.get('text',''))
    x,y,r,b=map(int,re.findall(r'\d+',cancel.get('bounds')))
    shell('input','tap',str((x+r)//2),str((y+b)//2))
    deadline=time.monotonic()+7.5
    while time.monotonic()<deadline:
        assert 'Test player' in shown(), 'Canceled countdown launched a player'
    # A new task returns to the fork's settings, not the sender's player task.
    start()
    shell('am','start','-W','-n',pkg+'/com.aboutmycode.openwith.app.VideoFileHandlerActivity',
          '-a','android.intent.action.VIEW','-d','http://10.0.0.8:8181/a.mp4','--ez','org.openwithstyle.selector.forwarded','true')
    assert 'Content preferences' in shown(), 'Forwarded request should finish immediately'
    print('Settings, allowlist, list/grid, favorite, hiding, restore, countdown, loop guard, signed URL and grant flags passed')
