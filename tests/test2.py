"""Disposable English AOSP emulator. Run seed, check and backup in order."""
from smoke import shell, start, tap, shown, send, pkg, screen
import sys, re, json, subprocess, time

if sys.argv[1] == 'seed':
    assert 'Success' in shell('pm','clear',pkg)
    start()
    tap('Layout and preview')
    tap('Preview')
    tap('Filename only')
    tap('Compact mode')
    tap('Favorites row')
    tap('Back')
    tap('Sort')
    tap('Smart')
    send()
    tap('Test player',True)
    tap('Add favorite')
    assert '★' in shown()
elif sys.argv[1] == 'check':
    send()
    view = shown()
    assert '★' in view and 'a.mp4' in view and '10.0.0.8' not in view
    tap('Options')
    tap('Edit apps')
    tap('Test player')
    tap('Gallery')
    tap('Hide selected')
    assert 'Test player' not in shown() and 'Gallery' not in shown()
    tap('Options')
    tap('Hidden apps')
    tap('Test player')
    tap('RESTORE SELECTED')
    assert 'Test player' in shown() and 'Gallery' not in shown()
    tap('Options')
    tap('Create rule')
    form = shown()
    assert '10.0.0.8:8181' in form and 'mp4' in form and 'signature=' not in form
    tap('Choose apps')
    tap('Test player')
    tap('APPLY')
    tap('Save rule')
    assert 'Rule applied' in shown()
    tap('Options')
    tap('Ignore rule once')
    assert 'WebView Shell' in shown()
    send()
    assert 'WebView Shell' not in shown()
    print('Upgrade, preview, multi-hide, selective restore, quick rule and bypass passed')
elif sys.argv[1] == 'drag':
    assert 'Success' in shell('pm','clear',pkg)
    send()
    tap('Options')
    tap('Edit apps')
    items = [n for n in screen().iter('node') if n.get('content-desc')]
    def center(i):
        x,y,r,b=map(int,re.findall(r'\d+',items[i].get('bounds')))
        return [str((x+r)//2),str((y+b)//2)]
    assert len(items)>=3
    shell('input','draganddrop',*center(0),*center(2),'1100')
    tap('Done')
    send()
    order=[n.get('content-desc') for n in screen().iter('node') if n.get('content-desc')]
    assert order[:3] == [items[i].get('content-desc') for i in (1,2,0)]
    tap('List')
    shell('am','start','-W','-f','0x10008000','-n',pkg+'.test/.Sender','--ez','pdf','true')
    assert 'text="List"' in shown(), 'PDF must keep its grid layout'
    send()
    assert 'text="Grid"' in shown(), 'Video must remember list layout'
    print('Drag, persistent order and layout isolation passed')
elif sys.argv[1] == 'theme':
    import io
    from PIL import Image
    assert 'Success' in shell('pm','clear',pkg)
    send()
    for mode in ('Dark', 'Light'):
        tap('Options')
        tap('Settings and rules')
        tap('Theme')
        tap(mode)
        assert f'text="{mode}"' in shown()
        shell('input','keyevent','BACK')
        header=next(n for n in screen().iter('node') if n.get('text')=='Open with')
        x,y,r,b=map(int,re.findall(r'\d+',header.get('bounds')))
        image=Image.open(io.BytesIO(subprocess.check_output(['adb','exec-out','screencap','-p'])))
        assert (image.getpixel((x+3,y+3))[0]>150)==(mode=='Light')
    print('Live theme changes passed')
elif sys.argv[1] == 'backup':
    # Run after check, in a fresh read-only emulator with no previous export.
    def open_backup():
        start()
        if 'Settings backup' not in shown():
            shell('input','swipe','420','1250','420','380','320')
        tap('Settings backup')
    open_backup()
    tap('EXPORT')
    tap('SAVE')
    assert 'Content preferences' in shown()
    data = json.loads(shell('cat','/sdcard/Download/OpenWithStyle.json'))['settings']
    assert len(data['rules']) == 1 and 'signature=' not in str(data)
    assert data['Video/compact'] and data['Video/favoritesRow'] and data['Video/sort']==4
    assert 'Success' in shell('pm','clear',pkg)
    open_backup()
    tap('IMPORT')
    tap('OpenWithStyle.json')
    deadline=time.monotonic()+10
    while 'This backup contains' not in shown():
        assert time.monotonic()<deadline, 'Backup summary did not appear'
    assert '1 rule' in shown()
    tap('REPLACE')
    assert '1 saved' in shown()
    assert 'Smart' in shown()
    send()
    assert 'Rule applied' in shown()
    print('Document export and confirmed import passed')
