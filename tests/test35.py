"""Disposable AOSP 35 with test player, 1080x2400 at 320 dpi. Clears app data and resets font scale."""
import re
import statistics
from smoke import pkg, shell, screen, shown, start, send, tap, fill

assert shell('getprop','ro.kernel.qemu').strip() == '1'
def scroll_to(label):
    for _ in range(5):
        if label in shown():
            return
        shell('input','swipe','540','1900','540','600','300')
    raise AssertionError('Missing reachable control: '+label)

def bounds(node):
    return list(map(int, re.findall(r'\d+', node.get('bounds'))))

try:
    shell('wm','size','1080x2400')
    shell('wm','density','320')
    assert 'Success' in shell('pm','clear',pkg)
    send()
    tap('Test player',True)
    tap('Hide for Video')
    view=shown()
    assert 'content-desc="Test player"' not in view and 'Undo hiding Test player' in view
    tap('Undo hiding Test player')
    view=shown()
    assert 'content-desc="Test player"' in view and 'Undo hiding' not in view
    tap('Test player')
    assert 'Exact delivery' in shown()

    start()
    tap('Usage history')
    assert '1 app' in shown()
    tap('Clear usage counts')
    tap('CLEAR')
    assert '0 apps' in shown()
    shell('input','keyevent','BACK')
    assert 'Content preferences' in shown()
    tap('Quick access')
    tap('Suggested apps')
    shell('input','keyevent','BACK')
    send()
    tap('Test player')
    assert 'Exact delivery' in shown()
    start()
    tap('Usage history')
    assert '1 site use' in shown() and '1 app' in shown()
    tap('Clear suggested history')
    tap('CLEAR')
    view=shown()
    assert '0 site uses' in view and '1 app' in view
    shell('input','keyevent','BACK')
    tap('Quick access')
    assert 'Suggested apps' in shown() and 'text="On"' in shown()

    shell('input','keyevent','BACK')
    tap('Routing rules')
    tap('Add rule')
    fill('Exact host or IP, optional :port','example.org')
    tap('Save rule')
    assert '1. Rule 1' in shown()
    tap('1. Rule 1')
    scroll_to('Delete rule')
    tap('Delete rule')
    assert 'Undo delete rule 1' in shown()
    tap('Undo delete rule 1')
    assert '1. Rule 1' in shown()
    shell('input','keyevent','BACK')

    tap('Layout and preview')
    tap('Panel and screens')
    tap('Tile spacing')
    tap('Wide')
    tap('Back')
    tap('Back')
    tap('Reset current type')
    tap('Layout and appearance')
    tap('RESET')
    assert 'Content preferences' in shown()
    tap('Layout and preview')
    tap('Panel and screens')
    assert 'text="Standard"' in shown()
    tap('Back')
    tap('Back')

    send()
    tap('Test player',True)
    tap('Hide for Video')
    assert 'content-desc="Test player"' not in shown()
    start()
    tap('Reset current type')
    tap('App choices and routing')
    tap('RESET')
    assert 'Content preferences' in shown()
    send()
    assert 'Test player' in shown()

    shell('settings','put','system','font_scale','1.5')
    shell('am','force-stop',pkg)
    start()
    tree=screen()
    for desc in ['Content type, Video','Reset current type, Video','Usage history, Counts and suggestions','Theme, System']:
        node=next(n for n in tree.iter('node') if n.get('content-desc')==desc)
        x,y,r,b=bounds(node)
        assert x>=0 and r<=1080 and b-y>=96 and node.get('clickable')=='true' and node.get('focusable')=='true', desc
    send()
    tree=screen()
    cell=next(n for n in tree.iter('node') if n.get('content-desc')=='Test player')
    x,y,r,b=bounds(cell)
    assert b-y>=96 and 'Test player' in shown()
finally:
    shell('settings','put','system','font_scale','1.0')
    shell('wm','size','reset')
    shell('wm','density','reset')
    shell('am','force-stop',pkg)

times=[]
for _ in range(3):
    out=shell('am','start','-W','-n',pkg+'/com.aboutmycode.openwith.app.VideoFileHandlerActivity',
              '-a','android.intent.action.VIEW','-d','http://10.0.0.8:8181/a.mp4')
    times.append(int(re.search(r'TotalTime: (\d+)', out).group(1)))
    shell('am','force-stop',pkg)
median=statistics.median(times)
assert median < 4000, times
print('Undo, backup counts, per-type reset, separate history clearing, large text and startup passed; median',int(median),'ms')
