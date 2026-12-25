from pathlib import Path
import hashlib,json,re,zipfile
root=Path(__file__).resolve().parent.parent
version=re.search(r'versionName="([^"]+)"',(root/'Android/AndroidManifest.xml').read_text(encoding='utf-8')).group(1)
out=root/'Compartilhar';out.mkdir(exist_ok=True)
target=out/f'Permuta-Openboard-Linux-{version}.zip'
files={n:root/n for n in ['index.html','app.js','geometry.js','style.css','update-check.js','icone-permuta.png','LICENSE','LICENSE-MathJax.txt']}
files.update({n:root/'Linux'/n for n in ['permuta.py','Abrir Permuta.sh','LEIA-ME.txt']})
files.update({'pdfjs/'+p.relative_to(root/'vendor/pdfjs').as_posix():p for p in (root/'vendor/pdfjs').rglob('*') if p.is_file()})
with zipfile.ZipFile(target,'w',zipfile.ZIP_DEFLATED) as archive:
    for name,p in sorted(files.items()):
        info=zipfile.ZipInfo('Permuta Openboard/'+name);info.compress_type=zipfile.ZIP_DEFLATED;info.create_system=3
        info.external_attr=(0o100755 if name.endswith(('.sh','.py')) else 0o100644)<<16
        data=p.read_bytes()
        if name.endswith('.sh'):data=data.replace(b'\r\n',b'\n')
        archive.writestr(info,data)
assert target.stat().st_size<500*1024*1024
with zipfile.ZipFile(target) as archive:
    assert archive.testzip() is None
    assert b'\r' not in archive.read('Permuta Openboard/Abrir Permuta.sh')
digest=hashlib.sha256(target.read_bytes()).hexdigest()
hashfile=out/'SHA256SUMS.txt';lines=hashfile.read_text(encoding='ascii').splitlines() if hashfile.exists() else []
hashfile.write_text('\n'.join([line for line in lines if '-Linux-' not in line]+[digest+'  '+target.name])+'\n',encoding='ascii')
print(json.dumps({'name':target.name,'bytes':target.stat().st_size,'sha256':digest}))
