"""Copy the entire synthetic diagnostic into an empty editor on a disposable emulator."""
from smoke import pkg, screen, shell, start, tap

start()
tap('Web links')
tap('Compare handlers')
nodes = list(screen().iter('node'))
report = next(n.get('text') for n in nodes if 'Android query order' in n.get('text', ''))
assert 'Plain link · MATCH_ALL' in report
assert any(n.get('text') == 'COPY' for n in nodes), 'MP4 handlers has no Copy button'
tap('COPY')
assert any(n.get('text') == 'CLOSE' for n in screen().iter('node'))
shell('am','start','-W','-n',pkg+'.test/.Player','--ez','editor','true')
shell('input','keyevent','PASTE')
pasted = next(n.get('text') for n in screen().iter('node') if n.get('class') == 'android.widget.EditText')
assert pasted == report, (len(pasted), len(report))
print('Clipboard paste matches all',len(report),'characters of the report')
