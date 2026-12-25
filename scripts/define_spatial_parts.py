"""Define coherent, illustrative assembly subgroups of all original GLB scenes.
Offsets are in normalized Three.js coordinates (assembled maximum extent = 3).
Each mesh is assigned exactly once so details travel with their parent component.
"""
import json, struct
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
def part(label, indices, offset): return (label, list(indices), offset)
def p(label, offset, *indices): return part(label, indices, offset)
groups = {
 'headphones': ('black', [
   p('Headband and padding', [0,.85,0],0,1),p('Left earcup',[-.95,-.16,0],2,3,5),p('Left cushion',[.45,-.55,.55],4),
   p('Right earcup',[.95,-.16,0],6,7,9),p('Right cushion',[-.45,-.55,.55],8)]),
 'speaker': ('sage', [
   part('Speaker body and grille',[0,*range(3,27)],[0,0,0]),p('Base',[0,-.8,0],1),p('Top controls',[0,.88,0],2,27,28,29)]),
 'mug': ('coral',[p('Ceramic body',[0,0,0],0,1),p('Handle',[.85,.05,0],2),p('Base ring',[0,-.7,0],3)]),
 'kettle': ('white',[p('Kettle body',[0,0,0],1),p('Heating base',[0,-.7,0],0),p('Lid and knob',[0,.9,0],2,3),p('Spout',[-.85,.25,0],4),p('Handle',[.95,.15,0],5)]),
 'coffee': ('brown',[p('Canister',[0,0,0],0),p('Lid',[0,.85,0],1),p('Label sleeve',[0,0,.85],2,3,4)]),
 'jam': ('berry',[p('Jar',[0,0,0],0,1),p('Lid',[0,.85,0],2),p('Label sleeve',[0,0,.95],3,4,5,6,7)]),
 'sunglasses': ('amber',[p('Front frame',[0,0,0],1,4,6),p('Left lens',[-.47,.12,.75],0),p('Right lens',[.47,.12,.75],3),p('Left temple',[-.85,.15,-.36],2),p('Right temple',[.85,.15,-.36],5)]),
 'watch': ('navy',[p('Strap',[0,-.85,0],0),p('Case',[0,-.12,0],1),part('Dial and markers',range(2,15),[0,.48,0]),p('Hands',[0,1.1,0],15,16),p('Crown',[.8,.15,0],17)]),
 'perfume': ('rose',[p('Bottle and label',[0,0,0],0,3,4),p('Neck fitting',[0,.43,0],1),p('Cap',[0,1.0,0],2)]),
 'soap': ('orange',[p('Bottle and label',[0,0,0],0,4),p('Collar',[0,.48,0],1),p('Pump',[0,.95,.15],2,3)]),
 'dumbbell': ('black',[part('Handle and grip',[0,*range(3,16)],[0,0,0]),p('Left weight',[-.95,0,0],1),p('Right weight',[.95,0,0],2)]),
 'mat': ('teal',[p('Rolled mat',[0,0,0],0,1,2),p('Left strap',[-.74,.28,0],3),p('Right strap',[.74,.28,0],4),p('Carry handle',[0,.85,0],5)]),
 'suitcase': ('blue',[p('Shell and ribs',[0,0,0],0,2,3,4,5,6),p('Center seam',[0,0,-.82],1),p('Left wheels',[-.42,-.72,0],7,8),p('Right wheels',[.42,-.72,0],10,11),p('Telescopic handle',[0,.85,0],9,12,13)]),
 'backpack': ('olive',[p('Main shell',[0,0,0],0),p('Front pocket and zip',[0,0,.86],1,2),p('Shoulder straps',[0,0,-.85],3,4),p('Carry loop',[0,.84,0],5)]),
 'chair': ('sage',[p('Seat frame',[0,0,0],0),p('Seat cushion',[0,.72,0],1),p('Left legs',[-.48,-.63,0],2,3),p('Right legs',[.48,-.63,0],5,6),p('Backrest posts and rail',[0,.28,-.8],4,7,8)]),
 'table': ('walnut',[p('Tabletop',[0,.75,0],0),p('Leg 1',[.77,-.44,0],1),p('Leg 2',[-.42,-.44,-.7],2),p('Leg 3',[-.42,-.44,.7],3)]),
 'controller': ('coral',[p('Shell and grips',[0,0,0],0,1,2),p('Left stick',[-.46,.85,.15],3,4),p('Right stick',[.46,.85,.15],5,6),p('D-pad',[-.54,.78,-.24],7,8),p('Action buttons',[.55,.8,-.28],9,10,11,12)]),
 'mouse': ('dark',[p('Upper shell',[0,.56,0],0),p('Base',[0,-.72,0],1),p('Scroll wheel and insert',[0,.95,-.12],2,3),p('Left trim',[-.7,.1,0],4),p('Right trim',[.7,.1,0],5)]),
 'notebook': ('navy',[p('Page block',[0,0,0],0),p('Back cover',[0,-.7,0],1),p('Front cover and label',[0,.75,0],2,3),part('Spiral binding',range(4,14),[-.85,0,0])]),
 'pencils': ('coral',[part(name,range(i*3,i*3+3),[(i-2.5)*.27, .06+(i%2)*.22, (i-2.5)*.08]) for i,name in enumerate(['Coral pencil','Orange pencil','Gold pencil','Sage pencil','Teal pencil','Navy pencil'])]),
 'tire': ('black',[part('Tyre and tread',[0,*range(3,15)],[0,0,-.7]),p('Wheel rim',[0,0,.3],1),part('Hub and spokes',[2,*range(15,20)],[0,0,1.0])]),
 'charger': ('black',[p('Charger body',[0,0,0],0),p('Top and USB ports',[0,.8,0],1,5,6,7,8),p('Tip contact',[0,-.68,0],2),p('Side contact L',[-.72,0,0],3),p('Side contact R',[.72,0,0],4)]),
 'bowl': ('mint',[p('Bowl shell',[0,0,0],1,2),p('Non-slip base',[0,-.7,0],0),p('Rim',[0,.85,0],3)]),
 'toy': ('coral',[p('Center shaft and bands',[0,0,0],0,5,6,7),p('Left rounded end',[-.85,0,0],1,2),p('Right rounded end',[.85,0,0],3,4)])
}
result = {}
catalog = json.loads((ROOT / 'src/components/spatialCatalog.json').read_text())
for row in catalog:
    b = (ROOT / 'public' / row['model'].lstrip('/')).read_bytes()
    header = json.loads(b[20:20 + struct.unpack_from('<I', b, 12)[0]])
    roots = header['scenes'][header.get('scene',0)]['nodes']
    material, parts = groups[row['key']]
    assigned = [idx for _, indices, _ in parts for idx in indices]
    assert sorted(assigned) == sorted(roots), (row['key'], assigned, roots)
    assert all('mesh' in header['nodes'][n] for n in roots)
    assert material in [m['name'] for m in header['materials']]
    result[row['model']] = {'finishMaterial':material,'parts':[
        {'label':label,'nodes':[header['nodes'][idx]['name'] for idx in indices],'offset':offset}
        for label,indices,offset in parts]}
(ROOT / 'src/components/spatialParts.json').write_text(json.dumps(result, indent=2) + '\n')
print(f'Validated {len(result)} products / {sum(len(x["parts"]) for x in result.values())} groups')
