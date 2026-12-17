"""Standalone Ringmaster art; never writes runtime resources or Java."""
import base64
import copy
import io
import json
import math
import uuid
from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parent
ROOT = OUT.parents[2]
SOURCE = ROOT / 'src/main/resources/assets/hemomancy/models/entity/bbmodel/npc/harbinger/circus'
PALETTE = {
    'silk': ['#15131c', '#211c2a', '#302839', '#413649'],
    'shadow': ['#0c0b12', '#15121e', '#231b30', '#37263e'],
    'blood': ['#370f23', '#64172f', '#93243d', '#bb3c4d'],
    'tooth': ['#70606a', '#ae9a95', '#d5c5ad', '#eee1c4'],
    'eye': ['#63172f', '#be2f47', '#f55b62', '#ffd1ab'],
    'mouth': ['#08070d', '#120b17', '#251023', '#42182d'],
}


def ident():
    return str(uuid.uuid4())


def group(name, pivot, parent):
    g = dict(name=name, origin=pivot, uuid=ident(), export=True, isOpen=False, children=[])
    parent['children'].append(g)
    return g


def find(node, name):
    if isinstance(node, dict):
        if node['name'] == name:
            return node
        for child in node['children']:
            result = find(child, name)
            if result:
                return result


def make():
    m = json.loads((SOURCE / 'CircusTrueRingmasterModel.bbmodel').read_text(encoding='utf-8'))
    old = Image.open(io.BytesIO(base64.b64decode(m['textures'][0]['source'].split(',')[1]))).convert('RGBA')
    hat = find(m['outliner'][0], 'Top hat')
    removed = set(hat['children'])
    m['elements'] = [e for e in m['elements'] if e['uuid'] not in removed]
    hat['children'] = []
    hat['name'] = 'Living top hat'
    materials = {}

    def cube(name, low, size, material, parent=hat, rotation=None, pivot=None):
        e = dict(name=name, type='cube', uuid=ident(), **{'from':low, 'to':[a+b for a,b in zip(low,size)]},
                 origin=pivot or [a+b/2 for a,b in zip(low,size)], box_uv=False, autouv=0, color=0, faces={})
        if rotation:
            e['rotation'] = rotation
        m['elements'].append(e)
        parent['children'].append(e['uuid'])
        materials[e['uuid']] = material
        return e

    cube('swept living brim', [-8,46,-7], [16,1,14], 'silk')
    cube('stepped brim', [-7,47,-6], [14,1,12], 'silk')
    cube('lower jaw', [-6,48,-5], [12,2,10], 'silk')
    cube('crimson jaw band', [-6,48,-5.25], [12,1,1], 'blood')
    cube('crown back', [-6,50,3], [12,12,2], 'silk')
    cube('left crown wall', [-6,50,-5], [2,12,8], 'silk')
    cube('right crown wall', [4,50,-5], [2,12,8], 'silk')
    cube('upper crown face', [-4,56,-5], [8,6,8], 'silk')
    cube('flared top rim', [-7,62,-6], [14,2,12], 'silk')
    cube('crown lid', [-6,64,-5], [12,1,10], 'silk')
    cube('deep mouth cavity', [-4,50,1.75], [8,6,1], 'mouth')
    cube('upper gum', [-4,55,-5.25], [8,1,1], 'blood')
    cube('lower gum', [-4,50,-5.25], [8,1,1], 'blood')
    jaw = group('Hat teeth', [0,53,-5], hat)
    for i,x in enumerate(range(-4,4)):
        length = 2 + (i in (0,3,4,7))
        cube('upper fang %d' % (i+1), [x,56-length,-5.5], [1,length,1], 'tooth',jaw)
        cube('lower fang %d' % (i+1), [x,50,-5.75], [1,1+(i%3==1),1], 'tooth',jaw)
    eyes = group('Four insectoid eyes', [0,59,-5],hat)
    for i,(x,y) in enumerate([(-4,59),(-2,61),(0,61),(2,59)]):
        # Four separate small compound lenses, with dark facet pixels in the atlas.
        cube('insectoid eye %d' % (i+1), [x,y,-6], [2,2,1], 'eye', eyes)

    def beam(name, a, b, width, depth, material, parent):
        length = round(math.dist(a,b))
        angle = -math.degrees(math.atan2(b[0]-a[0], b[1]-a[1]))
        return cube(name,[a[0]-width/2,a[1],a[2]-depth/2],[width,length,depth],material,parent,[0,0,angle],a)

    for side,sign in [('Left',-1),('Right',1)]:
        a=[sign*5,57,2]; b=[sign*17,54,2]; c=[sign*22,45,-1]
        arm=group(side+' shadow shoulder',a,hat)
        beam(side+' emerging shadow',a,b,3,3,'shadow',arm)
        elbow=group(side+' shadow elbow',b,arm)
        beam(side+' hooked forearm',b,c,2,3,'shadow',elbow)
        wrist=group(side+' shadow wrist',c,elbow)
        cube(side+' shadow palm',[c[0]-2,41,-3],[4,5,3],'shadow',wrist)
        for finger in range(3):
            x=c[0]+(finger-1)*1.5
            start=[x,42,-2]
            end=[x+sign*(finger-1),37+(finger==0),-2]
            claw=group(side+' claw digit '+str(finger+1),start,wrist)
            beam(side+' long talon '+str(finger+1),end,start,1,1,'shadow',claw)
            cube(side+' inward claw hook '+str(finger+1),[end[0]-0.5,end[1],-4],[1,1,3],'shadow',claw)
        thumb=group(side+' opposing thumb',[c[0]-sign*2,44,-2],wrist)
        beam(side+' thumb talon',[c[0]-sign*4,40,-2],[c[0]-sign*2,44,-2],1,2,'shadow',thumb)

    # Repack every face independently, preserving existing authored pixels exactly.
    atlas=Image.new('RGBA',(256,256))
    x=y=1
    row=0
    for index,e in enumerate(m['elements']):
        dx,dy,dz=[b-a for a,b in zip(e['from'],e['to'])]
        for face,(w,h) in zip(('north','east','south','west','up','down'),[(dx,dy),(dz,dy),(dx,dy),(dz,dy),(dx,dz),(dx,dz)]):
            assert w==int(w) and h==int(h)
            w,h=int(w),int(h)
            if x+w+1>256:
                x=1;y+=row+1;row=0
            assert y+h+1<=256
            if e['uuid'] not in materials:
                patch=old.crop(tuple(e['faces'][face]['uv']))
            else:
                mat=materials[e['uuid']]
                colors=[tuple(bytes.fromhex(c[1:]))+(255,) for c in PALETTE[mat]]
                patch=Image.new('RGBA',(w,h))
                for py in range(h):
                    for px in range(w):
                        tone=1
                        if py==0 or face=='up':tone=2
                        if face in ('south','down'):tone=0
                        if mat in ('silk','shadow') and px==0:tone=2
                        if mat=='blood' and (px+py*2)%7==0:tone=2
                        if mat=='tooth':tone=2 if px==0 else 1
                        if mat=='eye':tone=[[2,0],[1,3]][py%2][px%2]
                        patch.putpixel((px,py),colors[tone])
            atlas.paste(patch,(x,y))
            e['faces'][face]={'uv':[x,y,x+w,y+h],'texture':0}
            x+=w+1;row=max(row,h)
    name='CrimsonRingmasterTrueSelf'
    atlas.save(OUT/(name+'.png'))
    data=io.BytesIO();atlas.save(data,format='PNG')
    t=m['textures'][0]
    t.update(name=name+'.png',relative_path=name+'.png',source='data:image/png;base64,'+base64.b64encode(data.getvalue()).decode())
    t.pop('path',None)
    m['name']=name
    m['meta'].update(model_format='modded_entity',box_uv=False)
    m['outliner'][0]['name']='Crimson Ringmaster - True Self'
    m['animations']=[]
    (OUT/(name+'.bbmodel')).write_text(json.dumps(m,indent=2),encoding='utf-8')
    print('Created',len(m['elements']),'cuboids;',atlas.size,'atlas')


if __name__=='__main__':
    make()
