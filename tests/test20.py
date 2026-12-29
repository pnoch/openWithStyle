"""Disposable English emulator, 1080x2400 at 320 dpi, with the test player."""
import re
from smoke import pkg, screen, send, shell, shown, start, tap, fill

assert 'Success' in shell('pm','clear',pkg)
start()
home = shown()
tap('Layout and preview')
layout = shown()
start()
tap('HarmonyOS integration')
tap('Enable system tools')
tools = shown()
missing = [s for s, page in [('Open copied link',home), ('Expandable selector',layout),
           ('Recent apps row',layout), ('Button order',tools)] if s not in page]
start()
tap('Routing rules')
for ext in ['', 'mp4']:
    tap('Add rule')
    fill('Exact host or IP, optional :port','example.org')
    if ext:
        fill('Extension, e.g. mp4',ext)
    tap('Save rule')
if 'Covered by rule 1' not in shown():
    missing.append('shadowed rule warning')
assert not missing, missing

start()
tap('HarmonyOS integration')
tap('Button order')
tap('Copy URL')
tap('DONE')
send()
view = shown()
assert view.index('Copy URL') < view.index('System browser')
tap('Copy URL')
tap('COPY')
start()
tap('Open copied link')
tap('Test player')
assert 'System URL delivered' in shown()
start()
tap('Layout and preview')
tap('Expandable selector')
tap('Recent apps row')
send()
assert 'Recent apps' in shown()
tap('List')
node = next(n for n in screen().iter('node') if n.get('text') == 'Expand')
x,y,r,b = map(int,re.findall(r'\d+',node.get('bounds')))
shell('input','swipe',str(x+20),str(y+30),str(x+20),str(y-150),'250')
assert 'Collapse' in shown()
tap('Collapse')
assert 'Expand' in shown()
tap('Test player',True)
tap('Hide for Video')
assert 'Recent apps' not in shown()
print('Rule warning, button order, clipboard, recents, expansion and hiding passed')
