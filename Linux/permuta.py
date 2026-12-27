#!/usr/bin/env python3
"""Permuta Linux: localhost-only launcher, Python 3.9+, no third-party packages."""
import argparse
import hashlib
import json
import os
import re
from pathlib import Path
import shutil
import signal
import subprocess
import threading
import urllib.request
import webbrowser
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlsplit, unquote

CSP="default-src 'self'; img-src 'self' data: blob:; style-src 'self' 'unsafe-inline'; script-src 'self' 'wasm-unsafe-eval'; worker-src 'self' blob:; font-src 'self' data:; connect-src 'self' https://api.github.com; object-src 'none'; frame-ancestors 'none'; base-uri 'none'"
LIMIT=256*1024*1024

class Server(ThreadingHTTPServer):
    daemon_threads=True
    def __init__(self, root, data, port=0):
        self.root=Path(root).resolve();self.data=Path(data).resolve();self.data.mkdir(parents=True,exist_ok=True)
        self.identity=hashlib.sha256(str(self.root).encode()).hexdigest();self.lock=threading.Lock()
        super().__init__(('127.0.0.1',port),Handler)

class Handler(BaseHTTPRequestHandler):
    def log_message(self,*args): pass
    def setup(self):
        super().setup();self.connection.settimeout(20)
    def valid_origin(self):
        origin='http://127.0.0.1:'+str(self.server.server_port)
        return self.headers.get('Host')==origin[7:] and self.headers.get('Origin',origin)==origin and self.headers.get('Sec-Fetch-Site')!='cross-site'
    def reply(self,status,body,mime='text/plain; charset=utf-8'):
        if isinstance(body,str):body=body.encode()
        self.send_response(status);self.send_header('Content-Type',mime);self.send_header('Content-Length',str(len(body)))
        self.send_header('Cache-Control','no-store');self.send_header('Content-Security-Policy',CSP);self.send_header('X-Content-Type-Options','nosniff');self.end_headers();self.wfile.write(body)
    def do_GET(self):
        if not self.valid_origin():return self.reply(403,'Forbidden')
        name=unquote(urlsplit(self.path).path)
        if name.startswith('/api/pdf/'):
            key=name[9:]
            if not re.fullmatch(r'[a-zA-Z0-9_-]{1,80}',key):return self.reply(404,'Not found')
            p=self.server.data/'pdf'/(key+'.pdf')
            if not p.is_file():return self.reply(404,'Not found')
            size=p.stat().st_size;start=0;end=size-1;range_header=self.headers.get('Range','')
            if range_header:
                match=re.fullmatch(r'bytes=(\d+)-(\d*)',range_header)
                if not match:return self.reply(416,'Invalid range')
                start=int(match[1]);end=min(end,int(match[2])) if match[2] else end
            if not 0<=start<=end<size:return self.reply(416,'Invalid range')
            self.send_response(206 if range_header else 200);self.send_header('Content-Type','application/pdf');self.send_header('Content-Length',str(end-start+1));self.send_header('Accept-Ranges','bytes');self.send_header('Cache-Control','no-store')
            if range_header:self.send_header('Content-Range',f'bytes {start}-{end}/{size}')
            self.end_headers()
            with p.open('rb') as f:
                f.seek(start);left=end-start+1
                while left:
                    chunk=f.read(min(left,65536))
                    if not chunk:break
                    self.wfile.write(chunk);left-=len(chunk)
            return
        if name=='/api/health':return self.reply(200,self.server.identity)
        if name=='/api/state':
            with self.server.lock:
                p=self.server.data/'biblioteca.json';body=p.read_bytes() if p.exists() else b'{"version":1,"books":[]}'
            return self.reply(200,body,'application/json; charset=utf-8')
        name='index.html' if name=='/' else name.lstrip('/')
        allowed={'index.html':'text/html','style.css':'text/css','app.js':'text/javascript','library-save.js':'text/javascript','geometry.js':'text/javascript','update-check.js':'text/javascript','file-gallery.js':'text/javascript','pdf-study.js':'text/javascript','pdf-split.js':'text/javascript','pdf-pages.js':'text/javascript','pdf-sources.js':'text/javascript'}
        if name not in allowed and not (name.startswith('pdfjs/') and '..' not in name and '\\' not in name):return self.reply(404,'Not found')
        p=(self.server.root/name).resolve()
        if not p.is_relative_to(self.server.root) or not p.is_file():return self.reply(404,'Not found')
        mime=allowed.get(name,'text/javascript' if name.endswith('.mjs') else 'application/wasm' if name.endswith('.wasm') else 'application/octet-stream')
        return self.reply(200,p.read_bytes(),mime)
    def do_PUT(self):
        if not self.valid_origin():return self.reply(403,'Forbidden')
        route=urlsplit(self.path).path
        if route.startswith('/api/pdf/'):
            match=re.fullmatch(r'/api/pdf/([a-zA-Z0-9_-]{1,80})/(commit|\d+)',route)
            if not match:return self.reply(400,'Invalid source')
            try:
                size=int(self.headers.get('Content-Length','0'))
                if not 0<size<=2097152:raise ValueError()
                folder=self.server.data/'pdf';folder.mkdir(exist_ok=True);target=folder/(match[1]+'.pdf');tmp=folder/(match[1]+'.pdf.tmp')
                if match[2]=='commit':
                    if len(self.rfile.read(size))!=size:raise ValueError()
                    os.replace(tmp,target)
                else:
                    offset=int(match[2])
                    if offset+size>536870912:raise ValueError()
                    with tmp.open('wb' if offset==0 else 'r+b') as f:
                        if f.seek(0,2)!=offset:raise ValueError()
                        left=size
                        while left:
                            chunk=self.rfile.read(min(left,65536))
                            if not chunk:raise ValueError()
                            f.write(chunk);left-=len(chunk)
                        f.flush();os.fsync(f.fileno())
                return self.reply(200,'{"saved":true}','application/json')
            except (ValueError,OSError):return self.reply(400,'Source storage failed')
        if urlsplit(self.path).path!='/api/state':return self.reply(404,'Not found')
        try:
            size=int(self.headers.get('Content-Length','0'))
            if not 0<size<LIMIT:return self.reply(400,'Invalid size')
            body=self.rfile.read(size)
            if len(body)!=size:raise ValueError('Incomplete request')
            state=json.loads(body)
            if not isinstance(state,dict) or state.get('version')!=1 or not isinstance(state.get('books'),list):raise ValueError('Invalid library')
            with self.server.lock:
                p=self.server.data/'biblioteca.json';tmp=self.server.data/'biblioteca.json.tmp'
                with tmp.open('wb') as f:f.write(body);f.flush();os.fsync(f.fileno())
                if p.exists():
                    backup=self.server.data/'biblioteca.json.bak.tmp';shutil.copyfile(p,backup);os.replace(backup,self.server.data/'biblioteca.json.bak')
                os.replace(tmp,p)
            return self.reply(200,'{"saved":true}','application/json')
        except (ValueError,OSError):return self.reply(400,'Invalid request or storage error')

def open_browser(url):
    for browser in ['google-chrome','chromium','chromium-browser','microsoft-edge']:
        exe=shutil.which(browser)
        if exe:
            subprocess.Popen([exe,'--app='+url,'--start-maximized'],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,start_new_session=True);return
    webbrowser.open(url,new=1)

def main():
    parser=argparse.ArgumentParser();parser.add_argument('--root',type=Path,default=Path(__file__).resolve().parent);parser.add_argument('--data-dir',type=Path,default=Path(os.environ.get('XDG_DATA_HOME',str(Path.home()/'.local/share')))/'permuta-openboard');parser.add_argument('--port',type=int,default=0);parser.add_argument('--no-browser',action='store_true');args=parser.parse_args()
    args.data_dir.mkdir(parents=True,exist_ok=True);portfile=args.data_dir/'servidor.port';identity=hashlib.sha256(str(args.root.resolve()).encode()).hexdigest()
    if not args.no_browser:
        try:
            port=int(portfile.read_text());url='http://127.0.0.1:'+str(port)+'/'
            with urllib.request.urlopen(url+'api/health',timeout=1) as response:found=response.read().decode()
            if found==identity:open_browser(url);return
        except (OSError,ValueError):pass
    preferred=args.port
    if not preferred:
        try:preferred=int(portfile.read_text())
        except (OSError,ValueError):pass
    try:server=Server(args.root,args.data_dir,preferred)
    except OSError:
        if not preferred:raise
        server=Server(args.root,args.data_dir,0)
    portfile.write_text(str(server.server_port));url='http://127.0.0.1:'+str(server.server_port)+'/'
    print(url,flush=True)
    if not args.no_browser:open_browser(url)
    try:server.serve_forever()
    except KeyboardInterrupt:pass
    finally:server.server_close()

if __name__=='__main__':main()
