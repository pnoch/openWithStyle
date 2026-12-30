"""Run on a disposable emulator. Resets app settings and display overrides."""
import re
import time
from smoke import pkg, shell, screen, start, tap

assert shell('getprop', 'ro.kernel.qemu').strip() == '1'

def resize(size):
    shell('wm', 'size', size)
    time.sleep(1)

def labels():
    result = {}
    for n in screen().iter('node'):
        if n.get('text'):
            result.setdefault(n.get('text'), n)
    return result

def bounds(n):
    return list(map(int, re.findall(r'\d+', n.get('bounds'))))

try:
    shell('pm', 'clear', pkg)
    shell('wm', 'density', '320')
    resize('2048x1536')
    start()
    ui = labels()
    assert 'General' in ui, 'Missing settings sidebar'
    assert bounds(ui['General'])[2] <= bounds(ui['Theme'])[0]
    tap('Content type')
    tap('Audio')
    tap('App layout')
    ui = labels()
    assert 'Layout · Audio' in ui and 'Player' in ui
    assert ui['App layout'].get('selected') == 'true'
    shell('input', 'swipe', '1450', '1220', '1450', '300', '350')
    scrolled = labels()
    assert 'Recent apps row' in scrolled and 'Sample preview' not in scrolled
    assert bounds(ui['General']) == bounds(scrolled['General'])
    tap('Appearance')
    tap('Accent color')
    tap('Blue')
    assert '#1475EE' in labels()
    resize('1080x2400')
    ui = labels()
    assert 'General' not in ui and 'Style · Audio' in ui and 'Back' in ui
    resize('1200x1600')
    ui = labels()
    assert ui['Appearance'].get('selected') == 'true' and 'Player' in ui
    resize('2048x1536')
    tap('Quick access')
    assert 'Browser shortcut' in labels()
    tap('Backup')
    assert 'export' in {label.lower() for label in labels()}
    shell('input', 'keyevent', 'BACK')
    tap('HarmonyOS')
    assert 'Enable system tools' in labels()
    shell('input', 'keyevent', 'BACK')
    tap('Routing rules')
    assert 'Add rule' in labels()
    shell('input', 'keyevent', 'BACK')
    assert 'Theme' in labels()
    print('Settings navigation, independent scrolling, live sample and fold state passed')
finally:
    shell('wm', 'size', 'reset')
    shell('wm', 'density', 'reset')
