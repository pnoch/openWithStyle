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
            if self.path.startswith('/download'):
                assert self.headers.get('Range') is None
                self.send_response(200)
                self.send_header('Content-Type','video/mp4')
                self.send_header('Content-Length',str(5 << 30 if self.path.startswith('/download-big') else len(body)))
                self.end_headers()
                if self.path.startswith('/download-big'):
                    return
                elif self.path.startswith('/download-cut'):
                    self.wfile.write(body[:500])
                elif self.path.startswith('/download-slow'):
                    self.wfile.write(body[:500])
                    time.sleep(8)
                else:
                    self.wfile.write(body)
                return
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
        def launch(path,download=False):
            url = f'http://10.0.2.2:{server.server_port}'+path+'#fragment'
            shell('am','start','-W','-f','0x10008000','-a','android.intent.action.VIEW',
                  '-n',pkg+'/com.aboutmycode.openwith.app.VideoFileHandlerActivity','-d',shlex.quote(url))
            tap('Apps')
            tap('Download for Preview' if download else 'Stream to Huawei Preview')
            view = shown()
            assert '10.0.2.2' in view and 'signature=' not in view
        path = '/movie.mp4?x=%2F%3D&x=a+b&signature=fake%26'
        download = path.replace('movie','download')
        launch(download,True)
        tap('CANCEL')
        launch(download,True)
        assert not requests
        tap('DOWNLOAD')
        expect('Regular file verified')
        assert requests == [download]
        start()
        tap('HarmonyOS integration')
        tap('Stream diagnostics')
        assert 'Temporary file' in shown() and 'Descriptor opened: yes' in shown()
        tap('DELETE FILE')
        tap('Stream diagnostics')
        assert 'File removed' in shown()
        tap('CLOSE')
        launch('/download-big.mp4',True)
        tap('DOWNLOAD')
        expect('Cannot download')
        assert '4 GiB' in shown()
        tap('OK')
        launch('/download-cut.mp4',True)
        tap('DOWNLOAD')
        expect('Cannot download')
        tap('OK')
        launch('/download-slow.mp4',True)
        tap('DOWNLOAD')
        expect('Downloading')
        tap('CANCEL')
        expect('Open with')
        requests.clear()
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
    print('Regular file download, deletion, oversize and truncated rejection, consent, signed path, read-only grant, metadata, capped and full ranges, offline sample, diagnostics, random access, invalid ranges, redirects and cancellation passed')
