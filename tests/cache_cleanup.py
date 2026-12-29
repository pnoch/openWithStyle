"""Disposable AOSP emulator with the debuggable APK. Simulate interrupted downloads."""
from smoke import pkg, shell, start

assert shell('getprop','ro.kernel.qemu').strip() == '1'
shell('am','force-stop',pkg)
def private(*args):
    return shell('run-as',pkg,*args)

private('mkdir','-p','cache/preview-video')
private('touch','cache/preview-video/orphan.mp4','cache/unrelated-test24')
assert 'orphan.mp4' in private('ls','cache/preview-video')
start()
assert not private('ls','cache/preview-video').strip()
assert 'unrelated-test24' in private('ls','cache')
private('rm','cache/unrelated-test24')
print('Startup removed the orphaned Preview file and preserved unrelated cache entries')
