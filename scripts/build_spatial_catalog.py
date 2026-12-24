"""Original ShopSense demo products. Run: blender -b -t 4 -P scripts/build_spatial_catalog.py.
The exact same meshes generate each GLB and its studio thumbnail. No third-party models/photos.
"""
import bpy, math, json
from pathlib import Path
from mathutils import Vector
from math import pi, sin, cos
ROOT = Path(__file__).resolve().parents[1]
rows = [
('headphones','electronics','Headphones','Studio Wireless Headphones','Graphite','2399','Padded over-ear headphones with an adjustable headband.'),
('speaker','electronics','Speakers','Sage Portable Speaker','Sage','1899','Compact cylindrical wireless speaker with a woven grille.'),
('mug','home-kitchen','Mugs','Terracotta Ceramic Mug','Terracotta','399','Rounded ceramic mug with a curved handle.'),
('kettle','home-kitchen','Kettles','Ivory Electric Kettle','Ivory','1599','Electric kettle with a dark handle, spout and base.'),
('coffee','groceries','Coffee','Roast Coffee Canister','Espresso','449','Sealed 250 g demo coffee canister with a cream label.'),
('jam','groceries','Jam','Berry Jam Jar','Berry','299','Demo 300 g berry jam jar with a red lid.'),
('sunglasses','fashion','Sunglasses','Amber Round Sunglasses','Amber','899','Round tinted lenses in an amber frame.'),
('watch','fashion','Watches','Classic Navy Wristwatch','Navy','1499','Round analog dial with a navy strap.'),
('perfume','beauty','Perfumes','Rose Eau de Parfum','Rose','999','Demo 50 ml rose fragrance in a square blush bottle.'),
('soap','beauty','Hand Wash','Citrus Hand Wash','Orange','249','Demo 250 ml citrus hand wash in a pump bottle.'),
('dumbbell','sports-fitness','Dumbbells','Graphite Hex Dumbbell','Graphite','799','Single hexagonal dumbbell with a textured grip.'),
('mat','sports-fitness','Yoga Mats','Teal Yoga Mat','Teal','699','Rolled teal exercise mat with a carrying strap.'),
('suitcase','travel','Suitcases','Sky Cabin Suitcase','Sky Blue','3499','Ribbed hard-shell cabin luggage with four wheels.'),
('backpack','travel','Backpacks','Olive Day Backpack','Olive','1299','Compact daypack with a front pocket and two straps.'),
('chair','furniture-decor','Chairs','Oak Accent Chair','Oak','4999','Wooden accent chair with a sage seat cushion.'),
('table','furniture-decor','Tables','Walnut Round Side Table','Walnut','2999','Round walnut side table with three angled legs.'),
('controller','gaming','Controllers','Coral Game Controller','Coral','1999','Dual-stick game controller with directional and action buttons.'),
('mouse','gaming','Gaming Mice','Midnight Gaming Mouse','Midnight','999','Contoured gaming mouse with teal side accents.'),
('notebook','books-stationery','Notebooks','Indigo Spiral Notebook','Indigo','249','Ruled notebook with a dark blue cover and spiral binding.'),
('pencils','books-stationery','Pencils','Studio Pencil Set','Multicolor','199','Six colored pencils with sharpened tips.'),
('tire','automotive','Tyres','RoadGrip Demo Tyre','Black','3999','Demo car tyre with tread and a silver wheel.'),
('charger','automotive','Car Chargers','Dual-Port Car Charger','Black','599','Compact 12 V accessory charger with two USB ports.'),
('bowl','pet-supplies','Pet Bowls','Mint Pet Feeding Bowl','Mint','499','Wide mint feeding bowl with a dark non-slip base.'),
('toy','pet-supplies','Pet Toys','Coral Bone Chew Toy','Coral','299','Rounded bone-shaped demo pet chew toy.'),
]
colors={'black':'#252d32','dark':'#343e44','gray':'#777f82','silver':'#bac5ca','white':'#f2ead8','sage':'#76978b','teal':'#22948d','mint':'#8cc9ae','coral':'#e76c5b','rose':'#eab0b5','berry':'#81384d','orange':'#e99a43','amber':'#b87636','brown':'#875737','walnut':'#65402c','navy':'#263d60','blue':'#73adc9','olive':'#788267','cream':'#e6cf9b','gold':'#c9a26b'}
mats={}
def mat(c):
    if c in mats:return mats[c]
    s=colors.get(c,c).lstrip('#')
    rgb=[int(s[i:i+2],16)/255 for i in (0,2,4)]
    rgb=tuple(v/12.92 if v<=.04045 else ((v+.055)/1.055)**2.4 for v in rgb)
    m=bpy.data.materials.new(c);m.diffuse_color=(*rgb,1);m.use_nodes=True
    p=m.node_tree.nodes.get('Principled BSDF');p.inputs['Base Color'].default_value=(*rgb,1)
    p.inputs['Roughness'].default_value=.34 if c in ('silver','gold') else .63
    p.inputs['Metallic'].default_value=.65 if c in ('silver','gold') else .03
    mats[c]=m;return m
def finish(o,c,bevel=0):
    o.data.materials.append(mat(c))
    if bevel:
        m=o.modifiers.new('Rounded edges','BEVEL');m.width=bevel;m.segments=3
        m=o.modifiers.new('Weighted normals','WEIGHTED_NORMAL')
    else:
        for p in o.data.polygons:p.use_smooth=True
    return o
def box(pos,dim,c,b=.06,rot=None):
    bpy.ops.mesh.primitive_cube_add(size=1,location=pos);o=bpy.context.object;o.dimensions=dim
    bpy.ops.object.transform_apply(location=False,rotation=False,scale=True)
    if rot:o.rotation_euler=rot
    return finish(o,c,b)
def cyl(pos,r,depth,c,rot=None,verts=32,bevel=.025):
    bpy.ops.mesh.primitive_cylinder_add(vertices=verts,radius=r,depth=depth,location=pos);o=bpy.context.object
    if rot:o.rotation_euler=rot
    return finish(o,c,bevel)
def ball(pos,scale,c):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=24,ring_count=12,location=pos);o=bpy.context.object;o.scale=scale
    return finish(o,c)
def torus(pos,r,t,c,rot=None):
    bpy.ops.mesh.primitive_torus_add(major_segments=36,minor_segments=10,location=pos,major_radius=r,minor_radius=t);o=bpy.context.object
    if rot:o.rotation_euler=rot
    return finish(o,c)
def rod(a,b,r,c,verts=20):
    a,b=Vector(a),Vector(b);o=cyl((a+b)/2,r,(b-a).length,c,verts=verts);o.rotation_euler=(b-a).to_track_quat('Z','Y').to_euler();return o
def tube(points,r,c):
    curve=bpy.data.curves.new('Rounded tube','CURVE');curve.dimensions='3D';curve.resolution_u=2;curve.bevel_depth=r;curve.bevel_resolution=3
    sp=curve.splines.new('POLY');sp.points.add(len(points)-1)
    for p,v in zip(sp.points,points):p.co=(*v,1)
    o=bpy.data.objects.new('Tube',curve);bpy.context.collection.objects.link(o);o.data.materials.append(mat(c))
    bpy.context.view_layer.objects.active=o;o.select_set(True);bpy.ops.object.convert(target='MESH');o.select_set(False);return o
def ring_wall(r1,r2,h,c,z=0):
    n=48;v=[];f=[]
    for radius,zz in [(r1,z),(r1,z+h),(r2,z+h),(r2,z)]:
        v.extend([(radius*cos(t*2*pi/n),radius*sin(t*2*pi/n),zz) for t in range(n)])
    for j in range(4):
        for i in range(n):
            k=(i+1)%n; f.append((j*n+i,j*n+k,((j+1)%4)*n+k,((j+1)%4)*n+i))
    mesh=bpy.data.meshes.new('Vessel');mesh.from_pydata(v,[],f);mesh.update();o=bpy.data.objects.new('Vessel',mesh);bpy.context.collection.objects.link(o);finish(o,c,.018)
def label(z,wide,depth,height,c):box((0,-depth,z),(wide,.025,height),c,.012)
def build(k):
    if k=='headphones':
        tube([(1.03*cos(t*pi/40),0,1.15+1.15*sin(t*pi/40)) for t in range(41)],.105,'black')
        tube([(.94*cos(t*pi/28),.02,1.15+1.02*sin(t*pi/28)) for t in range(3,26)],.09,'dark')
        for sign in (-1,1):
            x=sign*1.03;rod((x,0,1.25),(x,0,.72),.1,'silver')
            ball((x,0,.65),(.25,.48,.48),'dark');ball((x-sign*.14,0,.65),(.18,.43,.43),'black')
            ball((x+sign*.15,0,.65),(.025,.29,.32),'gray')
    elif k=='speaker':
        cyl((0,0,1),.72,1.9,'sage');cyl((0,0,.18),.73,.25,'dark');cyl((0,0,1.9),.73,.20,'sage')
        for i in range(24):
            t=i*2*pi/24;rod((.725*cos(t),.725*sin(t),.34),(.725*cos(t),.725*sin(t),1.75),.012,'gray',8)
        for x in [-.3,0,.3]:cyl((x,0,2.015),.085,.03,'black',verts=16)
    elif k=='mug':
        ring_wall(.70,.59,1.25,'coral',.08);cyl((0,0,.12),.69,.18,'coral')
        torus((.77,0,.73),.42,.095,'coral',(pi/2,0,0));cyl((0,0,.07),.55,.12,'brown')
    elif k=='kettle':
        cyl((0,0,.10),.79,.16,'dark');ball((0,0,.88),(.74,.69,.76),'white')
        cyl((0,0,1.49),.40,.12,'silver');cyl((0,0,1.58),.15,.09,'black')
        rod((-.48,0,1.04),(-1.05,0,1.53),.16,'white')
        tube([(.52+.57*cos(t*2*pi/45),0,1.02+.61*sin(t*2*pi/45)) for t in range(46)],.105,'black')
    elif k in ('coffee','jam'):
        if k=='coffee':
            cyl((0,0,1),.68,1.9,'brown');cyl((0,0,1.92),.71,.16,'gold')
            cyl((0,0,.95),.686,.92,'cream');label(1.03,.62,.69,.30,'brown');label(.75,.50,.69,.09,'gold')
        else:
            cyl((0,0,.67),.67,1.22,'berry');cyl((0,0,1.29),.51,.18,'berry');cyl((0,0,1.42),.68,.20,'coral')
            cyl((0,0,.70),.677,.59,'white');label(.74,.6,.68,.26,'berry')
            for x in (-.15,0,.15):ball((x,-.70,.72),(.075,.025,.075),'coral')
    elif k=='sunglasses':
        for x in [-.64,.64]:
            cyl((x,0,.58),.51,.10,'brown',(pi/2,0,0));torus((x,-.06,.58),.52,.065,'amber',(pi/2,0,0))
            rod((x*1.77,0,.76),(x*1.77,.96,.64),.055,'amber')
        tube([(-.15+.3*t/20,-.02,.66+.12*sin(pi*t/20)) for t in range(21)],.05,'amber')
    elif k=='watch':
        box((0,0,.15),(.62,2.5,.21),'navy',.11);cyl((0,0,.29),.68,.26,'silver');cyl((0,0,.45),.60,.08,'white')
        for t in range(12):
            a=t*pi/6;box((.49*sin(a),.49*cos(a),.50),(.035,.10,.02),'navy',.005,(0,0,-a))
        rod((0,0,.53),(.26,.28,.53),.022,'navy');rod((0,0,.55),(-.17,.36,.55),.014,'coral')
        cyl((.73,0,.34),.10,.15,'silver',(0,pi/2,0))
    elif k=='perfume':
        box((0,0,.72),(1.32,.70,1.3),'rose',.13);box((0,0,1.42),(.45,.45,.20),'gold')
        box((0,0,1.66),(.58,.52,.37),'gold');label(.74,.83,.36,.45,'white');label(.74,.49,.38,.08,'rose')
    elif k=='soap':
        box((0,0,.78),(1.0,.69,1.45),'orange',.19);cyl((0,0,1.55),.23,.18,'white')
        cyl((0,0,1.75),.115,.27,'white');box((.18,0,1.88),(.58,.22,.13),'white');label(.75,.68,.35,.50,'cream')
    elif k=='dumbbell':
        rod((-1.18,0,.53),(1.18,0,.53),.17,'silver')
        for x in [-.93,.93]:cyl((x,0,.53),.53,.64,'black',(0,pi/2,0),verts=6,bevel=.045)
        for x in [i*.065 for i in range(-6,7)]:cyl((x,0,.53),.183,.025,'gray',(0,pi/2,0),verts=16)
    elif k=='mat':
        cyl((0,0,.46),.45,2.35,'teal',(0,pi/2,0));torus((1.178,0,.46),.32,.035,'sage',(0,pi/2,0));torus((1.18,0,.46),.18,.028,'sage',(0,pi/2,0))
        for x in [-.68,.68]:cyl((x,0,.46),.46,.11,'black',(0,pi/2,0))
        tube([(-.68,0,.86),(-.55,0,1.16),(.55,0,1.16),(.68,0,.86)],.04,'black')
    elif k=='suitcase':
        box((0,0,1.18),(1.42,.73,1.95),'blue',.18);box((0,0,1.18),(1.45,.15,1.97),'dark',.1)
        for x in [-.47,-.24,0,.24,.47]:box((x,-.38,1.19),(.095,.08,1.55),'blue',.035)
        for x in (-.48,.48):
            for y in (-.22,.22):cyl((x,y,.15),.15,.17,'black',(pi/2,0,0))
            rod((x*.65,.15,2.10),(x*.65,.15,2.67),.045,'silver')
        box((0,.15,2.67),(.78,.15,.13),'dark')
    elif k=='backpack':
        box((0,0,.98),(1.34,.75,1.8),'olive',.25);box((0,-.41,.62),(1.05,.26,.78),'sage',.15)
        box((0,-.55,.85),(.83,.026,.04),'dark',.012)
        for x in [-.46,.46]:tube([(x,.26,1.72),(x,.68,1.54),(x,.77,.76),(x,.32,.24)],.11,'dark')
        tube([(-.26,0,1.82),(-.24,0,2.01),(.24,0,2.01),(.26,0,1.82)],.06,'dark')
    elif k=='chair':
        box((0,0,.94),(1.35,1.25,.16),'brown');box((0,0,1.08),(1.24,1.13,.19),'sage',.10)
        for x in [-.51,.51]:
            for y in [-.47,.47]:rod((x*1.15,y*1.15,.06),(x,y,.9),.075,'brown')
            rod((x,.49,.95),(x,.55,2.0),.075,'brown')
        box((0,.54,1.78),(1.25,.19,.43),'brown',.10)
    elif k=='table':
        cyl((0,0,1.45),1.0,.18,'walnut')
        for i in range(3):
            a=i*pi*2/3;rod((.78*cos(a),.78*sin(a),.05),(.48*cos(a),.48*sin(a),1.38),.09,'brown')
    elif k=='controller':
        box((0,0,.31),(1.75,.90,.45),'coral',.18)
        for x in [-.68,.68]:ball((x,-.42,.30),(.43,.62,.29),'coral')
        for x in [-.35,.34]:
            cyl((x,-.18,.59),.15,.15,'black');cyl((x,-.18,.69),.20,.07,'dark')
        box((-.62,.20,.60),(.38,.12,.09),'black',.025);box((-.62,.20,.61),(.12,.38,.09),'black',.025)
        for x,y in [( .61,.32),(.80,.13),(.61,-.06),(.42,.13)]:cyl((x,y,.59),.078,.065,'white',verts=20)
    elif k=='mouse':
        ball((0,0,.34),(.67,1.02,.34),'dark');box((0,0,.10),(1.08,1.67,.11),'black',.12)
        box((0,.38,.60),(.05,.62,.035),'black',.01);cyl((0,.40,.67),.14,.13,'gray',(0,pi/2,0))
        for x in [-.51,.51]:box((x,-.23,.27),(.10,.83,.08),'teal',.025)
    elif k=='notebook':
        box((0,0,.16),(1.55,2.10,.23),'white',.04)
        for z in [.035,.29]:box((0,0,z),(1.63,2.18,.07),'navy',.025)
        box((.12,.18,.34),(1.05,.53,.02),'cream',.016)
        for i in range(10):torus((-.78,-.89+i*.19,.16),.17,.025,'silver',(pi/2,0,0))
    elif k=='pencils':
        for i,c in enumerate(['coral','orange','gold','sage','teal','navy']):
            x=(i-2.5)*.26;z=.14
            cyl((x,0,z),.12,1.88,c,(pi/2,0,0),verts=6,bevel=.007)
            bpy.ops.mesh.primitive_cone_add(vertices=6,radius1=.12,radius2=.015,depth=.35,location=(x,-1.11,z),rotation=(pi/2,0,0));finish(bpy.context.object,'cream')
            bpy.ops.mesh.primitive_cone_add(vertices=6,radius1=.045,radius2=0,depth=.13,location=(x,-1.30,z),rotation=(pi/2,0,0));finish(bpy.context.object,c)
    elif k=='tire':
        torus((0,0,1.0),.73,.29,'black',(pi/2,0,0));cyl((0,0,1),.59,.37,'silver',(pi/2,0,0));cyl((0,-.20,1),.28,.05,'dark',(pi/2,0,0))
        for i in range(12):
            a=i*2*pi/12;box((.95*sin(a),0,1+.95*cos(a)),(.16,.36,.072),'dark',.02,(0,a,0))
        for i in range(5):
            a=i*2*pi/5;rod((0,-.25,1),(.49*cos(a),-.25,1+.49*sin(a)),.065,'gray')
    elif k=='charger':
        cyl((0,0,.75),.48,1.3,'black');cyl((0,0,1.42),.58,.28,'dark');cyl((0,0,.06),.16,.13,'silver')
        for x in [-.49,.49]:box((x,0,.65),(.08,.22,.42),'silver',.035)
        for y in [-.17,.17]:box((0,y,1.58),(.52,.15,.035),'silver',.02);box((0,y,1.60),(.42,.095,.025),'teal',.008)
    elif k=='bowl':
        cyl((0,0,.09),.82,.16,'dark');ring_wall(.93,.81,.50,'mint',.13);cyl((0,0,.17),.90,.13,'mint');torus((0,0,.63),.87,.07,'mint')
    elif k=='toy':
        rod((-.75,0,.36),(.75,0,.36),.28,'coral')
        for x in [-.78,.78]:
            for y in [-.25,.25]:ball((x,y,.36),(.38,.36,.34),'coral')
        for x in [-.31,0,.31]:torus((x,0,.36),.275,.025,'rose',(0,pi/2,0))
def clear():
    bpy.ops.object.select_all(action='SELECT');bpy.ops.object.delete(use_global=False)
def render(k):
    clear();build(k)
    items=list(bpy.context.scene.objects)
    # Export only product geometry, no stage or camera. Match the catalog image exactly.
    bpy.ops.object.select_all(action='SELECT')
    bpy.ops.export_scene.gltf(filepath=str(ROOT/'public/models'/f'{k}.glb'),export_format='GLB',use_selection=True,export_apply=True)
    bounds=[o.matrix_world @ Vector(v) for o in items for v in o.bound_box]
    lo=Vector(tuple(min(v[i] for v in bounds) for i in range(3)));hi=Vector(tuple(max(v[i] for v in bounds) for i in range(3)))
    center=(lo+hi)/2;extent=max(hi-lo)
    bpy.ops.object.camera_add(location=center+Vector((4,-6,3.6))*extent/3)
    cam=bpy.context.object;cam.rotation_euler=(center-cam.location).to_track_quat('-Z','Y').to_euler();cam.data.type='ORTHO';cam.data.ortho_scale=extent*1.52
    scene=bpy.context.scene;scene.camera=cam;scene.render.engine='BLENDER_WORKBENCH'
    sh=scene.display.shading;sh.light='STUDIO';sh.studiolight_rotate_z=.35;sh.color_type='MATERIAL';sh.show_shadows=True;sh.show_cavity=True;sh.cavity_type='BOTH';sh.show_specular_highlight=True
    sh.background_type='WORLD';scene.world.color=(.88,.85,.80)
    scene.render.resolution_x=420;scene.render.resolution_y=420;scene.render.resolution_percentage=100
    scene.render.image_settings.file_format='JPEG';scene.render.image_settings.quality=88
    scene.render.filepath=str(ROOT/'public/catalog'/f'{k}.jpg');bpy.ops.render.render(write_still=True)
    print('CATALOG COMPLETE',k,flush=True)
if __name__=='__main__':
    import sys
    subset=sys.argv[sys.argv.index('--')+1:] if '--' in sys.argv else []
    for row in rows:
        if not subset or row[0] in subset:render(row[0])
    manifest=[dict(key=k,category=cat,productType=t,name=n,color=c,price=int(p),description=d,sku='SS3D-'+k.upper(),image='/catalog/'+k+'.jpg',model='/models/'+k+'.glb') for k,cat,t,n,c,p,d in rows]
    (ROOT/'backend/src/main/resources/spatial-catalog.json').write_text(json.dumps(manifest,indent=2)+'\n')
    (ROOT/'src/components/spatialCatalog.json').write_text(json.dumps(manifest,indent=2)+'\n')
