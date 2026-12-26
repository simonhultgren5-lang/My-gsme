#!/bin/bash
# pack.sh <folder with the built index.html and pics> <out folder>: the version for its own link (GitHub Pages)
set -e; H=$(cd "$(dirname "$0")" && pwd); mkdir -p "$2"; cp -r "$1/." "$2/"; cp $H/manifest.webmanifest $H/sw.js $H/icon-*.png "$2/"; touch "$2/.nojekyll"
python3 - "$H" "$2/index.html" <<'P'
import sys
h,f=sys.argv[1:];s=open(f).read();a='<meta name="viewport"'
assert s.count(a)==1 and s.count('</body>')==1
s=s.replace(a,'<link rel="manifest" href="manifest.webmanifest"><link rel="icon" href="icon-192.png"><link rel="apple-touch-icon" href="icon-192.png"><meta name="theme-color" content="#0b0705"><meta name="mobile-web-app-capable" content="yes">'+a)
s=s.replace('</body>','<script>'+open(h+'/launch.js').read()+'</script></body>');open(f,'w').write(s)
P
