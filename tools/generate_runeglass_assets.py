"""Native 16px clear/dyed lens material with restrained recessed gold corner runes."""
from pathlib import Path
from PIL import Image, ImageDraw
import json,sys,io
ROOT=Path(__file__).resolve().parents[1];R=ROOT/'src/main/resources';A=R/'assets/examplemod';D=R/'data/examplemod'
CHECK='--check' in sys.argv
def emit(path,data):
 if CHECK:
  assert path.exists() and path.read_bytes()==data,f'Regenerate Runeglass: {path.relative_to(ROOT)}'
 else:path.parent.mkdir(parents=True,exist_ok=True);path.write_bytes(data)
def write(path,value):emit(path,(json.dumps(value,indent=2)+'\n').encode())
def save(path,image):
 data=io.BytesIO();image.save(data,format='PNG');emit(path,data.getvalue())
colors={'clear':(163,204,211),'tinted':(89,73,108),'white':(249,255,254),'orange':(249,128,29),'magenta':(199,78,189),'light_blue':(58,179,218),'yellow':(254,216,61),'lime':(128,199,31),'pink':(243,139,170),'gray':(71,79,82),'light_gray':(157,157,151),'cyan':(22,156,156),'purple':(137,50,184),'blue':(60,68,170),'brown':(131,84,50),'green':(94,124,22),'red':(176,46,38),'black':(29,29,33)}
ids=[];lang=json.loads((A/'lang/en_us.json').read_text())
for key,color in colors.items():
 id='runeglass' if key=='clear' else key+'_runeglass';ids.append('examplemod:'+id)
 im=Image.new('RGBA',(16,16));draw=ImageDraw.Draw(im)
 # Glass remains transparent through the center; opaque native-pixel edges avoid noisy dithering.
 border=tuple(int(c*.75) for c in color)+(255,);light=tuple(min(255,int(c*.65+85)) for c in color)+(255,)
 draw.rectangle((0,0,15,15),outline=border)
 for pts in [[(3,2),(2,2),(2,4)],[(12,2),(13,2),(13,4)],[(2,11),(2,13),(4,13)],[(11,13),(13,13),(13,11)]]:
  draw.line(pts,fill=(222,139,39,255),width=1);draw.point(pts[0],fill=(255,207,99,255))
 for x,y in [(5,3),(6,4),(10,10),(11,11)]:draw.point((x,y),fill=light)
 # Tinted glass deliberately blocks light, like its vanilla counterpart.
 if key=='tinted':
  base=Image.new('RGBA',(16,16),color+(220,));base.alpha_composite(im);im=base
 source=ROOT/f'tools/asset_sources/runeglass/{id}_16.png';source.parent.mkdir(parents=True,exist_ok=True);save(source,im)
 target=A/f'textures/block/{id}.png';save(target,im)
 write(A/f'models/block/{id}.json',{'parent':'minecraft:block/cube_all','render_type':'minecraft:translucent','textures':{'all':'examplemod:block/'+id}})
 write(A/f'blockstates/{id}.json',{'variants':{'':{'model':'examplemod:block/'+id}}})
 write(A/f'models/item/{id}.json',{'parent':'examplemod:block/'+id});write(A/f'items/{id}.json',{'model':{'type':'minecraft:model','model':'examplemod:item/'+id}})
 write(D/f'loot_table/blocks/{id}.json',{'type':'minecraft:block','pools':[{'rolls':1,'entries':[{'type':'minecraft:item','name':'examplemod:'+id}],'conditions':[{'condition':'minecraft:survives_explosion'}]}]})
 lang['block.examplemod.'+id]='Runeglass' if key=='clear' else key.replace('_',' ').title()+' Runeglass'
 if key=='clear':pattern=['GGG','GRG','GGG'];ingredients={'G':'minecraft:glass','R':'examplemod:runestone'}
 elif key=='tinted':pattern=[' A ','AGA',' A '];ingredients={'A':'minecraft:amethyst_shard','G':'examplemod:runeglass'}
 else:pattern=['GGG','GDG','GGG'];ingredients={'G':'#examplemod:runeglass','D':'minecraft:'+key+'_dye'}
 write(D/f'recipe/{id}.json',{'type':'minecraft:crafting_shaped','category':'building','pattern':pattern,'key':ingredients,'result':{'id':'examplemod:'+id,'count':2 if key=='tinted' else 8}})
write(D/'tags/block/anvil_lens_glass.json',{'replace':False,'values':ids});write(D/'tags/block/runeglass.json',{'values':ids});write(D/'tags/item/runeglass.json',{'values':ids});write(A/'lang/en_us.json',lang)
print('Generated 18 Runeglass blocks, native textures, lens tags, recipes and reusable dye tag')
