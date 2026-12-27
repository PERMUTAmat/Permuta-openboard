// Copies only application source; never copies notebooks or browser profiles.
const fs=require('node:fs'),path=require('node:path');
const root=path.resolve(__dirname,'..'),web=path.join(__dirname,'web');
for(const file of ['library-save.js','app.js','geometry.js','style.css','update-check.js','file-gallery.js','pdf-study.js','pdf-split.js','pdf-pages.js','pdf-sources.js','LICENSE-PDFLib.txt'])fs.copyFileSync(path.join(root,file),path.join(web,file));
fs.cpSync(path.join(root,'vendor/pdfjs'),path.join(web,'pdfjs'),{recursive:true});
let html=fs.readFileSync(path.join(root,'index.html'),'utf8');
html=html.replace('<script src="app.js"></script>','<script src="android-storage.js"></script><script src="app.js"></script><script src="android-ui.js"></script><script src="android-navigation.js"></script>').replace('</head>','<link rel="stylesheet" href="android.css"></head>');
html=html.replace('</body>','<script src="android-ink.js"></script></body>');
fs.writeFileSync(path.join(web,'index.html'),html);
console.log('Fontes sincronizadas para Android/web. Nenhum dado pessoal copiado.');
