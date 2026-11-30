# Usage: python3 scripts/import_material_icons.py /path/to/material-design-icons-4.0.0.zip
from pathlib import Path
import zipfile,re,xml.etree.ElementTree as ET,json,sys
root=Path(__file__).resolve().parents[1]; ui=root/'app/src/main/java/br/com/frenchdiag/ui'
z=zipfile.ZipFile(sys.argv[1])
refs=set()
for p in (root/'app/src/main/java').rglob('*.kt'):
 refs.update(re.findall(r'AppMaterialIcons\.(\w+)',p.read_text()))
def snake(s): return re.sub(r'(?<!^)(?=[A-Z])','_',s).lower()
paths={p.split('/')[3]:p for p in z.namelist() if '/src/' in p and '/materialiconsround/24px.svg' in p}
alias={'Thermostat':'thermostat','Compress':'unfold_less','FilterAlt':'filter_list','DashboardCustomize':'dashboard','RestartAlt':'refresh','PlayCircle':'play_circle_filled','PauseCircle':'pause_circle_filled','MonitorHeart':'favorite','Sensors':'wifi_tethering','DeviceThermostat':'thermostat','DirectionsCarFilled':'directions_car','GridView':'view_module','AutoAwesome':'star','LightMode':'wb_sunny','DarkMode':'brightness_3','Tune':'tune','DragIndicator':'drag_indicator','WifiFind':'wifi','SignalCellularAlt':'signal_cellular_4_bar','FileDownload':'file_download','FileUpload':'file_upload','ArrowBack':'arrow_back','AddChart':'insert_chart','FileOpen':'folder_open','IosShare':'share','Route':'alt_route','SpaceDashboard':'dashboard','Terminal':'code','TireRepair':'build'}
lines=['package br.com.frenchdiag.ui','import androidx.compose.ui.graphics.*','import androidx.compose.ui.graphics.vector.*','import androidx.compose.ui.unit.dp','/** Vectors from the supplied material-design-icons-4.0.0.zip (Apache 2.0). */','internal object AppMaterialIcons {']
used={}
for name in sorted(refs):
 key=snake(name)
 if key not in paths:key=alias.get(name,key)
 if key not in paths:
  print('FALLBACK',name); key='settings' if 'Settings' in name else 'tune'
 e=ET.fromstring(z.read(paths[key])); nodes=[]
 def visit(el,fill="black",opacity=1.0,rule="nonzero"):
  fill=el.get('fill',fill); opacity*=float(el.get('opacity','1'))*float(el.get('fill-opacity','1')); rule=el.get('fill-rule',rule)
  tag=el.tag.split('}')[-1];data=None
  if tag=='path':data=el.get('d')
  elif tag=='circle':
   x,y,r=map(float,(el.get('cx','0'),el.get('cy','0'),el.get('r','0')))
   data=f'M{x-r},{y} A{r},{r} 0 1 0 {x+r},{y} A{r},{r} 0 1 0 {x-r},{y} Z'
  elif tag=='rect' and fill!='none':
   x,y,w,h=map(float,(el.get('x','0'),el.get('y','0'),el.get('width','0'),el.get('height','0')))
   data=f'M{x},{y} h{w} v{h} h{-w} Z'
  elif tag not in ('svg','g','rect'):raise ValueError((name,tag))
  if el.get('transform'):raise ValueError((name,'transform requires conversion'))
  if data and fill!='none' and opacity>0:
   d=json.dumps(data);ft='EvenOdd' if rule=='evenodd' else 'NonZero'
   nodes.append(f'.addPath(pathData=PathParser().parsePathString({d}).toNodes(), fill=SolidColor(Color.Black),fillAlpha={opacity}f,pathFillType=PathFillType.{ft})')
  for child in el:visit(child,fill,opacity,rule)
 visit(e)
 assert nodes, f"Empty icon: {name}"
 lines.append(f' val {name}: ImageVector by lazy {{ ImageVector.Builder("Material.{name}",24.dp,24.dp,24f,24f){"".join(nodes)}.build() }}')
 used[name]=paths[key]
lines.append('}')
(ui/'AppMaterialIcons.kt').write_text('\n'.join(lines))

(root/"docs/material-icons-4.0.0-mapping.json").write_text(json.dumps(used,indent=2))
