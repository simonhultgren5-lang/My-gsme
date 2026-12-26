import re,base64,io
from PIL import Image
st=re.search(r'<script id="storms">(.*?)</script>',open('/home/claude/my-gsme/docs/from_gemini/storms_demo_2.html').read(),re.S)[1]
def e(f):
    o=io.BytesIO();Image.open(f).save(o,'WEBP',quality=88);return 'data:image/webp;base64,'+base64.b64encode(o.getvalue()).decode()
h=open('wings_src.html').read().replace('/*STORMS*/',st).replace('/*DIRS*/',e('dirs.png')).replace('/*ATK*/',e('atk.png'))
open('wings.html','w').write(h);print(len(h))
