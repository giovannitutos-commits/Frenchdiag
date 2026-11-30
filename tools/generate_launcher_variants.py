"""Approved FD ribbon + discreet OBD2, theme-linked black / gray backgrounds."""
from pathlib import Path
import re
r=Path(__file__).resolve().parents[1]/'app/src/main/res'
f='M12,70 Q6,70 8,64 L19,25 C23,12 31,8 44,8 H76 C74,18 70,23 59,23 H39 C33,23 30,27 28,34 L25,44 C29,39 33,37 42,37 H58 C67,37 71,32 75,26 C73,37 70,45 61,48 C57,50 52,50 43,50 H33 C27,50 23,53 21,59 L18,68 Q17,70 12,70 Z'
fold='M19,25 C23,12 31,8 44,8 H76 C74,18 70,23 59,23 H39 C33,23 25,25 19,32 Z'
d='M76,25 C95,25 104,38 103,53 C102,69 91,79 75,79 H40 L44,65 Q45,62 50,62 H75 C83,62 87,58 87,52 C88,45 83,42 76,42 H70 Z'
# Small 16-pin diagnostic socket, with an open center and two rows of eight pins.
text='M44,75 H64 Q67,75 66,78 L64,83 Q63.5,84 62,84 H46 Q44.5,84 44,83 L42,78 Q41,75 44,75 Z M44,76.5 Q43,76.5 43.5,78 L45.5,82.5 H62.5 L64.5,78 Q65,76.5 64,76.5 Z'
pins=[]
for y in (78.5,81):
 for i in range(8):
  x=46.3+i*2.2
  pins.append(f'M{x-.6:.1f},{y} a.6,.6 0 1,0 1.2,0 a.6,.6 0 1,0 -1.2,0 Z')

palette_source=(r.parent/'java/br/com/frenchdiag/data/LauncherPalette.kt').read_text()
seeds=[int(x,16) for x in re.findall(r'0x([0-9A-Fa-f]{6})',palette_source)]
def variant_rgb(name):
 index=int(re.search(r'launcher_(\d+)_',name)[1])
 return None if index==0 else seeds[index]
def vector(dark=False,mono=False,bg=False,gradient=True,rgb=None):
 background='#000000' if dark else '#606267';ink='#FFFFFF';parts=[]
 start='#D8FA00' if rgb is None else f'#{rgb:06X}'
 end='#99C600' if rgb is None else '#'+''.join(f'{int(((rgb>>shift)&255)*.72):02X}' for shift in (16,8,0))
 if bg:parts.append(f'<path android:fillColor="{background}" android:pathData="M0,0 H108 V108 H0 Z"/>')
 def path(data,start,end=None):
  if end and gradient and not mono:
   return f'<path android:pathData="{data}"><aapt:attr name="android:fillColor"><gradient android:type="linear" android:startX="25" android:startY="8" android:endX="60" android:endY="75" android:startColor="{start}" android:endColor="{end}"/></aapt:attr></path>'
  return f'<path android:fillColor="{ink if mono else start}" android:pathData="{data}"/>'
 parts.append('<group android:translateX="22" android:translateY="24" android:scaleX="0.57" android:scaleY="0.57">'+path(f,'#FFFFFF','#A8ADB6')+path(fold,'#FFFFFF','#D4D7DC')+path(d,start,end)+'</group>')
 parts.append(path(text,'#FFFFFF'))
 parts.extend(path(pin,'#FFFFFF') for pin in pins)
 return '<vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">'+''.join(parts)+'</vector>'
for p in (r/'drawable').glob('launcher_*_fg.xml'):p.write_text(vector('_d_' in p.name,gradient=False,rgb=variant_rgb(p.name)))
for p in (r/'drawable-v24').glob('launcher_*_fg.xml'):p.write_text(vector('_d_' in p.name,rgb=variant_rgb(p.name)))
for p in (r/'mipmap-anydpi').glob('launcher_*.xml'):p.write_text(vector('_d.' in p.name,bg=True,gradient=False,rgb=variant_rgb(p.name)))
(r/'drawable/frenchdiag_launcher_monochrome.xml').write_text(vector(mono=True,gradient=False))
(r/'drawable/frenchdiag_launcher_foreground.xml').write_text(vector(True,gradient=False))
(r/'drawable-v24/frenchdiag_launcher_foreground.xml').write_text(vector(True))
(r/'drawable/frenchdiag_launcher.xml').write_text(vector(True,bg=True,gradient=False))
(r/'mipmap-anydpi/ic_launcher.xml').write_text(vector(True,bg=True,gradient=False))
p=r/'values/launcher_variants.xml';p.write_text(re.sub(r'(<color name="launcher_\d+_([ld])_bg">)[^<]+',lambda m:m[1]+('#000000' if m[2]=='d' else '#606267'),p.read_text()))
# Color-selected aliases intentionally omit the generic system-tinted monochrome mask.
for p in (r/'mipmap-anydpi-v33').glob('launcher_*.xml'):
 p.write_text(re.sub(r'<monochrome[^>]*/>','',p.read_text()))
# Preview uses exactly the native vector geometry packaged above.
root=r.parents[3];out=root/'branding';out.mkdir(exist_ok=True)
svg=f'''<svg xmlns="http://www.w3.org/2000/svg" width="960" height="560" viewBox="0 0 216 126"><defs><linearGradient id="f" x1="0" y1="0" x2="0.6" y2="1"><stop stop-color="white"/><stop offset="1" stop-color="#A8ADB6"/></linearGradient><linearGradient id="fold" x1="0" y1="0" x2="0.6" y2="1"><stop stop-color="white"/><stop offset="1" stop-color="#D4D7DC"/></linearGradient><linearGradient id="d" x1="0" y1="0" x2="0.6" y2="1"><stop stop-color="#D8FA00"/><stop offset="1" stop-color="#99C600"/></linearGradient></defs><rect width="216" height="126" fill="#DADCE0"/>'''
for x,bg in [(0,'#000000'),(108,'#606267')]:
 svg+=f'<g transform="translate({x},0)"><circle cx="54" cy="54" r="36" fill="{bg}"/><g transform="translate(22,24) scale(.57)"><path d="{f}" fill="url(#f)"/><path d="{fold}" fill="url(#fold)"/><path d="{d}" fill="url(#d)"/></g><path d="{text}" fill="white" fill-rule="evenodd"/>{''.join(f'<path d="{pin}" fill="white"/>' for pin in pins)}</g>'
svg+='<text x="54" y="112" text-anchor="middle" font-family="sans-serif" font-size="5">Modo escuro</text><text x="162" y="112" text-anchor="middle" font-family="sans-serif" font-size="5">Modo claro</text></svg>'
(out/'icone-temas.svg').write_text(svg)
try:
 import cairosvg
except ImportError:
 print("Native icon resources generated; cairosvg is only needed for the optional PNG preview.")
else:
 cairosvg.svg2png(bytestring=svg.encode(),write_to=str(out/'icone-temas.png'))
