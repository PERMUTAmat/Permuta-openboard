import importlib.util,json,tempfile,threading,unittest,urllib.request,urllib.error,zipfile,subprocess,sys
from pathlib import Path
ROOT=Path(__file__).resolve().parent.parent
spec=importlib.util.spec_from_file_location('permuta_linux',ROOT/'Linux/permuta.py');app=importlib.util.module_from_spec(spec);spec.loader.exec_module(app)
class LinuxServerTests(unittest.TestCase):
 def setUp(self):
  self.temp=tempfile.TemporaryDirectory();self.server=app.Server(ROOT,Path(self.temp.name));self.thread=threading.Thread(target=self.server.serve_forever,daemon=True);self.thread.start();self.url='http://127.0.0.1:'+str(self.server.server_port)
 def tearDown(self):self.server.shutdown();self.server.server_close();self.temp.cleanup()
 def request(self,path,body=None,headers=None):
  request=urllib.request.Request(self.url+path,data=body,method='PUT' if body is not None else 'GET',headers=headers or {})
  try:
   with urllib.request.urlopen(request,timeout=3) as r:return r.status,r.read(),r.headers
  except urllib.error.HTTPError as e:return e.code,e.read(),e.headers
 def test_assets_and_isolation(self):
  for name in ['index.html','library-save.js','app.js','geometry.js','style.css','update-check.js','file-gallery.js','pdf-pages.js','pdf-sources.js','pdf-study.js','pdf-split.js']:
   status,body,headers=self.request('/'+name);self.assertEqual(status,200);self.assertEqual(body,(ROOT/name).read_bytes());self.assertEqual(headers['Cache-Control'],'no-store')
  for name in ['/dados/biblioteca.json','/Linux/permuta.py','/../LICENSE','/pdfjs/../../Linux/permuta.py','/api/unknown']:
   self.assertIn(self.request(name)[0],[403,404])
  self.assertEqual(self.request('/api/state',headers={'Origin':'https://example.com'})[0],403)
 def test_pdf_binary_chunks_ranges_and_isolation(self):
  self.assertEqual(self.request('/api/pdf/test-source/0',b'%PDF-test')[0],200)
  self.assertEqual(self.request('/api/pdf/test-source/8',b'bad')[0],400)
  self.assertEqual(self.request('/api/pdf/test-source/commit',b'1')[0],200)
  status,body,headers=self.request('/api/pdf/test-source',headers={'Range':'bytes=0-3'})
  self.assertEqual((status,body),(206,b'%PDF'));self.assertEqual(headers['Content-Range'],'bytes 0-3/9')
  self.assertEqual(self.request('/api/pdf/../biblioteca.json')[0],404)
 def test_atomic_unicode_backup_and_bad_input(self):
  original={'version':1,'books':[{'id':'teste','name':'Anotação α','layers':[]}]};body=json.dumps(original,ensure_ascii=False).encode()
  self.assertEqual(self.request('/api/state',body)[0],200);self.assertEqual(json.loads(self.request('/api/state')[1]),original)
  self.assertEqual(self.request('/api/state',b'not-json')[0],400);self.assertEqual(json.loads(self.request('/api/state')[1]),original)
  self.assertEqual(self.request('/api/state',b'{"version":1,"books":[]}')[0],200)
  self.assertEqual(json.loads((Path(self.temp.name)/'biblioteca.json.bak').read_text(encoding='utf-8')),original)
  self.assertEqual(self.request('/api/state',b'{}',{'Origin':'https://example.com'})[0],403)
class LinuxPackagingTests(unittest.TestCase):
 def test_shell_line_endings_from_windows_checkout(self):
  with tempfile.TemporaryDirectory() as tmp:
   root=Path(tmp);(root/'Linux').mkdir();(root/'Android').mkdir()
   (root/'Android/AndroidManifest.xml').write_text('<manifest android:versionName="0.0.1"/>')
   for name in ['index.html','library-save.js','LICENSE-PDFLib.txt','app.js','geometry.js','style.css','update-check.js','file-gallery.js','pdf-pages.js','pdf-sources.js','pdf-study.js','pdf-split.js','icone-permuta.png','LICENSE','LICENSE-MathJax.txt']:(root/name).write_bytes(b'test\r\n')
   for name in ['permuta.py','LEIA-ME.txt']:(root/'Linux'/name).write_bytes(b'test\r\n')
   (root/'Linux/Abrir Permuta.sh').write_bytes(b'#!/bin/sh\r\nexit 0\r\n')
   (root/'Linux/Empacotar.py').write_bytes((ROOT/'Linux/Empacotar.py').read_bytes())
   result=subprocess.run([sys.executable,str(root/'Linux/Empacotar.py')],capture_output=True)
   self.assertEqual(result.returncode,0,result.stderr)
   with zipfile.ZipFile(root/'Compartilhar/Permuta-Openboard-Linux-0.0.1.zip') as archive:
    self.assertEqual(archive.read('Permuta Openboard/Abrir Permuta.sh'),b'#!/bin/sh\nexit 0\n')
    self.assertEqual(archive.getinfo('Permuta Openboard/Abrir Permuta.sh').external_attr>>16,0o100755)
    self.assertEqual(archive.getinfo('Permuta Openboard/Abrir Permuta.sh').create_system,3)
if __name__=='__main__':unittest.main()
