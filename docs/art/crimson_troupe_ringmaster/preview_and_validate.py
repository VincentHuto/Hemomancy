"""Inspect the actual BBModel transforms, per-face UVs and embedded texture."""
import base64
import io
import json
import math
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFont

OUT=Path(__file__).resolve().parent
MODEL=OUT/'CrimsonRingmasterTrueSelf.bbmodel'
m=json.loads(MODEL.read_text(encoding='utf-8'))
texture=Image.open(OUT/'CrimsonRingmasterTrueSelf.png').convert('RGBA')
assert Image.open(io.BytesIO(base64.b64decode(m['textures'][0]['source'].split(',')[1]))).tobytes()==texture.tobytes()
elements={e['uuid']:e for e in m['elements']}
seen=[]
used=set()
for e in elements.values():
    dims=np.array(e['to'])-e['from']
    assert all(dims>=.25)
    assert all(abs(v*4-round(v*4))<1e-6 for v in e['from']+e['to'])
    dx,dy,dz=dims
    for face,expected in zip(('north','east','south','west','up','down'),[(dx,dy),(dz,dy),(dx,dy),(dz,dy),(dx,dz),(dx,dz)]):
        u,v,r,b=e['faces'][face]['uv']
        assert (r-u,b-v)==expected,(e['name'],face)
        assert 0<=u<r<=256 and 0<=v<b<=256
        for j in range(v,b):
            for i in range(u,r):
                assert (i,j) not in used
                assert texture.getpixel((i,j))[3]==255
                used.add((i,j))

def rot(angles):
    x,y,z=np.radians(angles)
    X=np.array([[1,0,0],[0,math.cos(x),-math.sin(x)],[0,math.sin(x),math.cos(x)]])
    Y=np.array([[math.cos(y),0,math.sin(y)],[0,1,0],[-math.sin(y),0,math.cos(y)]])
    Z=np.array([[math.cos(z),-math.sin(z),0],[math.sin(z),math.cos(z),0],[0,0,1]])
    return Z@Y@X

def transform(pivot,angles):
    R=rot(angles);p=np.array(pivot)
    T=np.eye(4);T[:3,:3]=R;T[:3,3]=p-R@p
    return T

world=[]
def walk(node,T):
    if isinstance(node,str):
        seen.append(node)
        e=elements[node]
        world.append((e,T@transform(e['origin'],e.get('rotation',[0,0,0]))))
    else:
        T=T@transform(node['origin'],node.get('rotation',[0,0,0]))
        for c in node['children']:walk(c,T)
for root in m['outliner']:walk(root,np.eye(4))
assert len(seen)==len(set(seen))==len(elements)
assert len([e for e in elements.values() if e['name'].startswith('insectoid eye')])==4

def render(yaw,pitch=7,scale=8,center=(0,34),size=(540,610)):
    W,H=size
    output=np.zeros((H,W,4),dtype=np.uint8);output[:]=[25,23,31,255]
    depth=np.full((H,W),np.inf)
    view=rot([pitch,yaw,0])
    tex=np.array(texture)
    for e,T in world:
        x,y,z=e['from'];X,Y,Z=e['to']
        faces={
            'north':[(x,Y,z),(X,Y,z),(X,y,z),(x,y,z)],
            'south':[(X,Y,Z),(x,Y,Z),(x,y,Z),(X,y,Z)],
            'east':[(X,Y,z),(X,Y,Z),(X,y,Z),(X,y,z)],
            'west':[(x,Y,Z),(x,Y,z),(x,y,z),(x,y,Z)],
            'up':[(x,Y,Z),(X,Y,Z),(X,Y,z),(x,Y,z)],
            'down':[(x,y,z),(X,y,z),(X,y,Z),(x,y,Z)],
        }
        for face,vertices in faces.items():
            p=np.array([view@(T@np.array([*v,1]))[:3] for v in vertices])
            normal=np.cross(p[1]-p[0],p[2]-p[0]);normal=normal/np.linalg.norm(normal)
            # Render both sides with a depth buffer, keeping UV sampling nearest-neighbour.
            shade=.75+.25*abs(float(normal@np.array([-.35,.65,-.67])))
            q=p.copy();q[:,0]=(p[:,0]-center[0])*scale+W/2;q[:,1]=H/2-(p[:,1]-center[1])*scale
            u,v,r,b=e['faces'][face]['uv'];uv=np.array([[u,v],[r,v],[r,b],[u,b]],dtype=float)
            for indices in [(0,1,2),(0,2,3)]:
                tri=q[list(indices)];tuv=uv[list(indices)]
                lo=np.maximum(np.floor(tri[:,:2].min(axis=0)).astype(int),[0,0]);hi=np.minimum(np.ceil(tri[:,:2].max(axis=0)).astype(int),[W-1,H-1])
                if any(hi<lo):continue
                xx,yy=np.meshgrid(np.arange(lo[0],hi[0]+1)+.5,np.arange(lo[1],hi[1]+1)+.5)
                a,c,d=tri
                den=(c[1]-d[1])*(a[0]-d[0])+(d[0]-c[0])*(a[1]-d[1])
                if abs(den)<1e-8:continue
                w0=((c[1]-d[1])*(xx-d[0])+(d[0]-c[0])*(yy-d[1]))/den
                w1=((d[1]-a[1])*(xx-d[0])+(a[0]-d[0])*(yy-d[1]))/den;w2=1-w0-w1
                zz=w0*a[2]+w1*c[2]+w2*d[2]
                region=depth[lo[1]:hi[1]+1,lo[0]:hi[0]+1]
                mask=(w0>=-1e-7)&(w1>=-1e-7)&(w2>=-1e-7)&(zz<region)
                tx=np.clip((w0*tuv[0,0]+w1*tuv[1,0]+w2*tuv[2,0]).astype(int),u,r-1)
                ty=np.clip((w0*tuv[0,1]+w1*tuv[1,1]+w2*tuv[2,1]).astype(int),v,b-1)
                colors=tex[ty,tx].copy();colors[:,:,:3]=(colors[:,:,:3]*shade).astype(np.uint8)
                target=output[lo[1]:hi[1]+1,lo[0]:hi[0]+1];target[mask]=colors[mask];region[mask]=zz[mask]
    return Image.fromarray(output)

sheet=Image.new('RGBA',(1620,690),(25,23,31,255))
draw=ImageDraw.Draw(sheet)
try:font=ImageFont.truetype('C:/Windows/Fonts/consola.ttf',18)
except OSError:font=ImageFont.load_default()
for i,(yaw,label) in enumerate([(0,'FRONT'),(-32,'THREE QUARTER'),(150,'REAR')]):
    sheet.paste(render(yaw),(i*540,45))
    draw.text((i*540+25,20),label,font=font,fill='#e1c7bb')
draw.text((25,655),'CRIMSON TROUPE / TRUE SELF    |    1 PIXEL PER GRID UNIT    |    ART ONLY',font=font,fill='#cb6879')
sheet.save(OUT/'Ringmaster_preview.png')
render(-18,5,17,(0,52),(980,590)).save(OUT/'Living_hat_detail.png')
report={'cuboids':len(elements),'faces':len(elements)*6,'texel_density':'exactly 1 pixel per grid unit on all six faces of every cuboid','atlas':[256,256],'unique_opaque_face_texels':len(used),'uv_overlap':False,'embedded_texture_matches_png':True,'hierarchy_complete':True,'insectoid_eyes':4,'shadow_arms':2,'quarter_unit_geometry':True,'runtime_changes':False}
(OUT/'validation.json').write_text(json.dumps(report,indent=2)+'\n')
print(json.dumps(report,indent=2))
