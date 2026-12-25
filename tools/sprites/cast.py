"""The look of every figure: which CC0 model it is, how it is recoloured, and which moves are drawn."""
S = '/home/claude/models/'
METAL = dict(rough=.35, metal=.85)
HERO = dict(src='hooded_adventurer.glb', hide=['Sword'], zoom=2.0, dirs=16, height=1.875, colors={'Metal': ('d4deec', METAL), 'Metal_Dark': ('96a2b6', METAL), 'Brown2': ('5a3420', {}), 'Brown': ('5a3420', {}), 'DarkBrown': ('8a1a10', {}), 'LightBrown': ('4a2f1e', {}),
    'Black': ('2c2a30', {}), 'Skin': ('a07450', {}), 'Gold': ('d49a3a', METAL), 'White': ('d8cdb8', {})},
    acts={'idle': ('Idle_Sword', 6), 'run': ('Run', 24), 'attack': ('Sword_Slash', 12), 'roll': ('Roll', 7), 'hit': ('HitRecieve', 3), 'death': ('Death', 8)})
BODY = dict(src='hooded_adventurer.glb', hide=['Sword'], colors={})
CAST = {
 # The hero comes in three armours and carries one of three weapons. Body and weapon are drawn apart, so any pair works.
 **{f'hero_{n}': dict(HERO, smith=n, acts={**HERO['acts'], 'legs': ('Run', 24), 'strike': ('Sword_Slash', 12)}) for n in (1, 2, 3)},
 **{f'weapon_{n}': dict(HERO, smith=1, gear=0, weapon=n, acts={**HERO['acts'], 'strike': ('Sword_Slash', 12)}) for n in (1, 2, 3, 4, 5)},
 # Built after their own pictures (beasts.py), moved by the same bones as the hero.
 'imp': dict(BODY, beast='cinder_imp', zoom=2.3, height=1.45, acts={'idle': ('Idle', 6), 'run': ('Run', 14), 'attack': ('Punch_Right', 10), 'hit': ('HitRecieve', 3), 'death': ('Death', 8)}),
 'brute': dict(BODY, beast='obsidian_brute', zoom=2.0, height=1.6, acts={'idle': ('Idle', 6), 'run': ('Walk', 14), 'attack': ('Sword_Slash', 10), 'hit': ('HitRecieve', 3), 'death': ('Death', 8)}),
 'warlock': dict(BODY, beast='rift_warlock', zoom=2.3, height=1.7, acts={'idle': ('Idle', 6), 'run': ('Idle', 6), 'attack': ('Idle', 10), 'hit': ('HitRecieve', 3), 'death': ('Death', 8)}),
 'warden': dict(BODY, beast='forge_warden', zoom=2.5, height=1.875, acts={'idle': ('Idle_Sword', 6), 'run': ('Walk', 12), 'attack': ('Sword_Slash', 10), 'slam': ('Idle_Sword', 10), 'hit': ('HitRecieve', 3), 'death': ('Death', 8)}),
 'shield': dict(BODY, beast='shieldbearer', zoom=2.9, height=1.6, acts={'idle': ('Idle_Sword', 6), 'run': ('Walk', 10), 'attack': ('Sword_Slash', 10), 'hit': ('HitRecieve', 3), 'death': ('Death', 8)}),
 'mender': dict(BODY, beast='mender', zoom=2.9, height=1.6, acts={'idle': ('Idle_Sword', 6), 'run': ('Walk', 10), 'attack': ('Idle_Sword', 10), 'hit': ('HitRecieve', 3), 'death': ('Death', 8)}),
 # The people of Ashford (folk.py). They stand and breathe; three of them walk.
 **{n: dict(src='adventurer.glb', foe='folk', folk=n, zoom=2.0, height=1.875, big=big, colors={'Skin': (skin, {}), 'Hair': (hair, {}), 'Green': (shirt, {}), 'LightGreen': (shirt, {}), 'Brown': (legs, {}), 'Brown2': (legs, {}), 'Black': ('1e1814', {}), 'Grey': ('5a5650', {}), 'Gold': ('b08038', METAL), 'Eye': ('1a120c', {}), 'Eyebrows': (hair, {})},
    acts={'idle': ('Idle_Neutral', 8), **({'run': ('Walk', 12)} if n in ('toby', 'knut') else {})})
    for n, skin, hair, shirt, legs, big in (
     ('hilda', 'b07a58', '8d8a86', '4a4038', '3a2c22', {'UpperArm.L': 1.18, 'UpperArm.R': 1.18}), ('bram', 'a8764e', '2a1c14', '6a5236', '3c3024', {}), ('edric', 'b98a68', 'c9c4ba', '6d6a66', '4a4640', {}),
     ('maren', 'b88a6a', 'c9c4ba', '7a4028', '4a3024', {}), ('signe', 'b5835f', '8d8a86', '5f7350', '3c4434', {}), ('orvar', 'a06e4a', '3a2a1c', '8a7c64', '33281f', {'UpperArm.L': 1.15, 'UpperArm.R': 1.15}),
     ('knut', 'c09070', '6a4a28', 'a09684', '5a4a38', {}), ('toby', 'c79874', '7a5228', 'b98a2e', '4a3a2a', {'Head': 1.32}))},
 # The people after their own pictures (people.py). Heights are in people.py; all share one frame, so they stand in the right size to each other.
 **{n: dict(BODY, beast=n, zoom=2.0, height=1.875, acts={'idle': ('Idle_Neutral', 8), **({'run': ('Walk', 12)} if n in ('toby', 'knut') else {})}) for n in ('hilda', 'bram', 'edric', 'maren', 'signe', 'orvar', 'knut', 'toby', 'nell')},
 'britta': dict(src='wolf.glb', zoom=3.0, colors={'Main': ('6e6c6a', {}), 'Main_Light': ('9a948c', {}), 'Nose': ('14100e', {}), 'Eyes_Black': ('0c0a08', {})}, acts={'idle': ('Idle', 8), 'run': ('Walk', 12)}),
}

