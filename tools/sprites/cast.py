"""The look of every figure: which CC0 model it is, how it is recoloured, and which moves are drawn."""
S = '/home/claude/models/'
METAL = dict(rough=.35, metal=.85)
HERO = dict(src='hooded_adventurer.glb', hide=['Sword'], zoom=2.0, dirs=16, height=1.875, colors={'Metal': ('d4deec', METAL), 'Metal_Dark': ('96a2b6', METAL), 'Brown2': ('5a3420', {}), 'Brown': ('5a3420', {}), 'DarkBrown': ('8a1a10', {}), 'LightBrown': ('4a2f1e', {}),
    'Black': ('2c2a30', {}), 'Skin': ('a07450', {}), 'Gold': ('d49a3a', METAL), 'White': ('d8cdb8', {})},
    acts={'idle': ('Idle_Sword', 6), 'run': ('Run', 24), 'attack': ('Sword_Slash', 12), 'roll': ('Roll', 7), 'hit': ('HitRecieve', 3), 'death': ('Death', 8)})
CAST = {
 # The hero comes in three armours and carries one of three weapons. Body and weapon are drawn apart, so any pair works.
 **{f'hero_{n}': dict(HERO, smith=n, acts={**HERO['acts'], 'legs': ('Run', 24), 'strike': ('Sword_Slash', 12)}) for n in (1, 2, 3)},
 **{f'weapon_{n}': dict(HERO, smith=1, gear=0, weapon=n, acts={**HERO['acts'], 'strike': ('Sword_Slash', 12)}) for n in (1, 2, 3)},
 # A cinder: burnt outside, embers in the cracks.
 'imp': dict(src='demon.glb', foe='imp', zoom=2.3, hide=['Trident'], halo=64, colors={'Demon_Main': ('6b2614', dict(rough=.75, cracks=('ff6a10', 2.6, 4.2, .05))), 'Black': ('14100f', dict(rough=.6)), 'Eye_White': ('1a0800', dict(glow=('ff5a08', 2.2))), 'Eye_Black': ('ffd070', dict(glow=('ffc040', 4)))},
    acts={'idle': ('Idle', 6), 'run': ('Run', 14), 'attack': ('Punch', 10), 'hit': ('HitReact', 3), 'death': ('Death', 8)}),
 # Cold slag: grey stone with hardly any fire left in it.
 'brute': dict(src='orc_brute.glb', foe='brute', hide=['Orc_Weapon'], zoom=2.0, colors={'Orc_Main': ('77736e', dict(rough=.85, cracks=('0a0b10', 0, 5, .045))), 'Orc_Secondary': ('5a5652', dict(rough=.9)), 'Orc_Mouth': ('100c0c', {}), 'Tongue': ('241414', {}), 'Belt': ('33231a', {}), 'Eye_White': ('8c8474', dict(rough=.5)),
    'Eye_Black': ('ffd21a', dict(glow=('ffd21a', 3))), 'Gold': ('5a4a30', METAL), 'Orc_Hair': ('101012', {}), 'Wood': ('2b1d16', {})},
    acts={'idle': ('Idle', 6), 'run': ('Walk', 14), 'attack': ('Weapon', 10), 'hit': ('HitReact', 3), 'death': ('Death', 8)}),
 'warlock': dict(src='ghost_skull.glb', foe='warlock', zoom=2.3, colors={'Ghost_Main': ('4a2a8c', dict(rough=.9)), 'Ghost_Secondary': ('e2d4b4', dict(rough=.8, cracks=('1a1210', 0, 5, .03)))},
    acts={'idle': ('Flying_Idle', 6), 'run': ('Fast_Flying', 6), 'attack': ('Punch', 10), 'hit': ('HitReact', 3), 'death': ('Death', 8)}),
 # The Forge Warden: black plate over a body of molten iron.
 'warden': dict(src='monarch.glb', foe='warden', zoom=2.5, height=1.875, big={'UpperArm.L': 1.18, 'UpperArm.R': 1.18}, colors={'Metal': ('5d5450', METAL), 'Metal_Dark': ('3a3230', METAL), 'DarkBrown': ('4a3226', {}), 'Blue': ('4a3a34', {}), 'Beige': ('6a4a30', {}),
    'Skin': ('5a3a2c', {}), 'Hair_White': ('ff7a10', {}), 'Eye': ('ffd070', {}), 'Gold': ('c4742c', METAL)},
    acts={'idle': ('Idle_Sword', 6), 'run': ('Walk', 8), 'attack': ('Idle_Sword', 10), 'slam': ('Idle_Sword', 10), 'hit': ('HitRecieve', 3), 'death': ('Death', 8)}),
 # Burnt bones in iron: guards the others.
 'shield': dict(src='Skeleton_Warrior.glb', zoom=2.9, foe='shield', tint=('d8c8a8', .62), big={'head': .62, 'spine': 1.12}, hold=[('handslot.r', 'Skeleton_Blade.gltf', None)], colors={},
    acts={'idle': ('Idle_Combat', 6), 'run': ('Walking_D_Skeletons', 8), 'attack': ('Block_Attack', 10), 'hit': ('Block_Hit', 3), 'death': ('Death_A', 8)}),
 'mender': dict(src='Skeleton_Mage.glb', zoom=2.9, foe='mender', height=1.88, tint=('c0b898', .5), eyes='5affb0', hide=['Hat'], big={'head': .62, 'spine': 1.12}, colors={},
    acts={'idle': ('Idle_Combat', 6), 'run': ('Walking_D_Skeletons', 8), 'attack': ('Spellcast_Raise', 10), 'hit': ('Hit_A', 3), 'death': ('Death_A', 8)}),
 # The people of Ashford (folk.py). They stand and breathe; three of them walk.
 **{n: dict(src='adventurer.glb', foe='folk', folk=n, zoom=2.0, height=1.875, big=big, colors={'Skin': (skin, {}), 'Hair': (hair, {}), 'Green': (shirt, {}), 'LightGreen': (shirt, {}), 'Brown': (legs, {}), 'Brown2': (legs, {}), 'Black': ('1e1814', {}), 'Grey': ('5a5650', {}), 'Gold': ('b08038', METAL), 'Eye': ('1a120c', {}), 'Eyebrows': (hair, {})},
    acts={'idle': ('Idle_Neutral', 8), **({'run': ('Walk', 12)} if n in ('toby', 'knut') else {})})
    for n, skin, hair, shirt, legs, big in (
     ('hilda', 'b07a58', '8d8a86', '4a4038', '3a2c22', {'UpperArm.L': 1.18, 'UpperArm.R': 1.18}), ('bram', 'a8764e', '2a1c14', '6a5236', '3c3024', {}), ('edric', 'b98a68', 'c9c4ba', '6d6a66', '4a4640', {}),
     ('maren', 'b88a6a', 'c9c4ba', '7a4028', '4a3024', {}), ('signe', 'b5835f', '8d8a86', '5f7350', '3c4434', {}), ('orvar', 'a06e4a', '3a2a1c', '8a7c64', '33281f', {'UpperArm.L': 1.15, 'UpperArm.R': 1.15}),
     ('knut', 'c09070', '6a4a28', 'a09684', '5a4a38', {}), ('toby', 'c79874', '7a5228', 'b98a2e', '4a3a2a', {'Head': 1.32}))},
 'britta': dict(src='wolf.glb', zoom=3.0, colors={'Main': ('6e6c6a', {}), 'Main_Light': ('9a948c', {}), 'Nose': ('14100e', {}), 'Eyes_Black': ('0c0a08', {})}, acts={'idle': ('Idle', 8), 'run': ('Walk', 12)}),
}

