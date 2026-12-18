// Rebuild the offline bundle after editing geometry-core.js. Node.js is only needed by developers.
const fs=require('node:fs'),path=require('node:path');
const root=__dirname;
const core=fs.readFileSync(path.join(root,'geometry-core.js'),'utf8'),vendor=fs.readFileSync(path.join(root,'vendor/mathjax-3.2.2/tex-svg.js'),'utf8');
fs.writeFileSync(path.join(root,'geometry.js'),core+'\n/* MathJax 3.2.2 · Apache-2.0 · see LICENSE-MathJax.txt */\nif(typeof window!=="undefined"){window.MathJax={startup:{typeset:false},options:{enableMenu:false},tex:{packages:["base","ams","newcommand","noundefined"],maxBuffer:10000},svg:{fontCache:"none"}};\n'+vendor+'\n}\n');
