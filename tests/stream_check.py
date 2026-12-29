"""Called by test21.py --stream with the local-only Preview stand-in installed."""
import http.server, re, shlex, threading, time
from smoke import pkg, shell, tap, shown, start

def check():
    requests = []
    def expect(message):
        deadline = time.monotonic()+20
        while message not in (view := shown()):
            assert time.monotonic() < deadline, (len(requests),re.findall('text="([^"]+)"',view)[:12])
    body = bytes(range(251)) * 10000
    class Video(http.server.BaseHTTPRequestHandler):
        def log_message(self, *args): pass
        def do_GET(self):
            requests.append(self.path)
            if self.path.startswith('/slow'):
                time.sleep(3)
            if self.path.startswith('/whole'):
                self.send_response(200)
                self.end_headers()
                return
            if self.path.startswith('/redirect'):
                self.send_response(302)
                self.send_header('Location', '/unexpected.mp4')
                self.end_headers()
                return
            a,b = map(int,re.fullmatch(r'bytes=(\d+)-(\d+)',self.headers['Range']).groups())
            b = min(b,len(body)-1)
            if self.path.startswith('/movie.mp4'):
                b = min(b,a+32767)
            self.send_response(206)
            self.send_header('Content-Type','video/mp4')
            self.send_header('Content-Length',str(b-a+1))
            self.send_header('Content-Range','bytes 1-1/4' if self.path.startswith('/bad') else f'bytes {a}-{b}/{len(body)}')
            self.end_headers()
            self.wfile.write(body[a:b+1])
    with http.server.ThreadingHTTPServer(('127.0.0.1',0),Video) as server:
        threading.Thread(target=server.serve_forever,daemon=True).start()
        def launch(path):
            url = f'http://10.0.2.2:{server.server_port}'+path+'#fragment'
            shell('am','start','-W','-f','0x10008000','-a','android.intent.action.VIEW',
                  '-n',pkg+'/com.aboutmycode.openwith.app.VideoFileHandlerActivity','-d',shlex.quote(url))
            tap('Apps')
            tap('Stream to Huawei Preview')
            view = shown()
            assert '10.0.2.2' in view and 'signature=' not in view
        path = '/movie.mp4?x=%2F%3D&x=a+b&signature=fake%26'
        launch(path)
        tap('CANCEL')
        launch(path)
        assert not requests
        tap('STREAM')
        expect('Seekable stream verified')
        assert len(requests) >= 3 and set(requests)=={path}, requests
        def report():
            start()
            tap('HarmonyOS integration')
            tap('Stream diagnostics')
            view = shown()
            assert '10.0.2.2' not in view and 'signature' not in view
            assert 'Descriptor opened: yes' in view and 'Bytes returned: 0' not in view
        report()
        before = len(requests)
        tap('TEST SAMPLE')
        tap('OPEN')
        expect('Offline bridge sample verified')
        report()
        assert 'Offline sample' in shown() and before == len(requests)
        tap('CLOSE')
        launch('/normal.mp4')
        tap('STREAM')
        expect('Seekable stream verified')
        report()
        tap('CLOSE')
        for invalid in ['/redirect.mp4','/bad.mp4','/whole.mp4']:
            requests.clear()
            launch(invalid)
            tap('STREAM')
            expect('Cannot stream')
            assert requests == [invalid]
            tap('OK')
        launch('/slow.mp4')
        tap('STREAM')
        expect('Checking video')
        shell('input','keyevent','BACK')
        expect('Open with')
        server.shutdown()
    print('Consent, signed path, read-only grant, metadata, capped and full ranges, offline sample, diagnostics, random access, invalid ranges, redirects and cancellation passed')
