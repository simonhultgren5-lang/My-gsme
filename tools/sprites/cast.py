"""The look of every figure: which CC0 model it is, how it is recoloured, and which moves are drawn."""
S = '/home/claude/models/'
METAL = dict(rough=.35, metal=.85)
HERO = dict(src='hooded_adventurer.glb', hide=['Sword'], zoom=2.0, dirs=16, height=1.875, colors={'Metal': ('d4deec', METAL), 'Metal_Dark': ('96a2b6', METAL), 'Brown2': ('5a3420', {}), 'Brown': ('5a3420', {}), 'DarkBrown': ('8a1a10', {}), 'LightBrown': ('4a2f1e', {}),
    'Black': ('2c2a30', {}), 'Skin': ('a07450', {}), 'Gold': ('d49a3a', METAL), 'White': ('d8cdb8', {})},
    acts={'idle': ('Idle_Sword', 6), 'run': ('Run', 14), 'attack': ('Sword_Slash', 12), 'roll': ('Roll', 7), 'hit': ('HitRecieve', 3), 'death': ('Death', 8)})
CAST = {
 # The hero comes in three armours and carries one of three weapons. Body and weapon are drawn apart, so any pair works.
 **{f'hero_{n}': dict(HERO, gear=n) for n in (1, 2, 3)},
 **{f'weapon_{n}': dict(HERO, gear=0, weapon=n) for n in (1, 2, 3)},
 # A cinder: burnt outside, embers in the cracks.
 'imp': dict(src='demon.glb', zoom=2.0, hide=['Trident'], halo=True, colors={'Demon_Main': ('2a1512', dict(rough=.8, cracks=('ff4a08', 1.6, 4.5, .028))), 'Black': ('14100f', dict(rough=.6)), 'Eye_White': ('1a0800', dict(glow=('ff5a08', 2.2))), 'Eye_Black': ('ffd070', dict(glow=('ffc040', 4)))},
    acts={'idle': ('Idle', 6), 'run': ('Run', 14), 'attack': ('Punch', 10), 'hit': ('HitReact', 3), 'death': ('Death', 8)}),
 # Cold slag: grey stone with hardly any fire left in it.
 'brute': dict(src='orc_brute.glb', zoom=2.0, colors={'Orc_Main': ('4b4c50', dict(rough=.85, cracks=('0a0b10', 0, 5, .045))), 'Orc_Secondary': ('2c2c30', dict(rough=.9)), 'Orc_Mouth': ('100c0c', {}), 'Tongue': ('241414', {}), 'Belt': ('33231a', {}), 'Eye_White': ('8c8474', dict(rough=.5)),
    'Eye_Black': ('ff7a20', dict(glow=('ff6a10', 5))), 'Gold': ('5a4a30', METAL), 'Orc_Hair': ('101012', {}), 'Wood': ('2b1d16', {})},
    acts={'idle': ('Idle', 6), 'run': ('Walk', 14), 'attack': ('Weapon', 10), 'hit': ('HitReact', 3), 'death': ('Death', 8)}),
 'warlock': dict(src='ghost_skull.glb', colors={'Ghost_Main': ('17111f', dict(rough=.9, cracks=('7a2aee', 1.1, 3.2, .022))), 'Ghost_Secondary': ('a3937a', dict(rough=.8, cracks=('1a1210', 0, 5, .03)))},
    acts={'idle': ('Flying_Idle', 6), 'run': ('Fast_Flying', 6), 'attack': ('Punch', 10), 'hit': ('HitReact', 3), 'death': ('Death', 8)}),
 # The Forge Warden: black plate over a body of molten iron.
 'warden': dict(src='monarch.glb', hammer=True, zoom=2.5, big={'Shoulder.L': 1.5, 'Shoulder.R': 1.5, 'Torso': 1.25, 'Head': .85}, colors={'Metal': ('302a28', METAL), 'Metal_Dark': ('1a1615', METAL), 'DarkBrown': ('1c1412', dict(cracks=('ff4a08', 5, 5, .04))), 'Blue': ('2a1512', dict(cracks=('ff4a08', 7, 4, .06))), 'Beige': ('1f1714', dict(cracks=('ff4a08', 5, 5, .04))),
    'Skin': ('2b1b17', dict(cracks=('ff6a10', 8, 5, .06))), 'Hair_White': ('ff7a10', dict(glow=('ff5a08', 2.5))), 'Eye': ('ffd070', dict(glow=('ffc040', 8))), 'Gold': ('c07a2c', METAL)},
    acts={'idle': ('Idle_Sword', 6), 'run': ('Walk', 8), 'attack': ('Sword_Slash', 10), 'hit': ('HitRecieve', 3), 'death': ('Death', 8)}),
 # Burnt bones in iron: guards the others.
 'shield': dict(src='Skeleton_Warrior.glb', zoom=2.6, tint=('6e6a6a', .5), big={'head': .54, 'spine': 1.12}, hold=[('handslot.l', 'Skeleton_Shield_Large_A.gltf', None), ('handslot.r', 'Skeleton_Blade.gltf', None)], colors={},
    acts={'idle': ('Idle_Combat', 6), 'run': ('Walking_D_Skeletons', 8), 'attack': ('Block_Attack', 10), 'hit': ('Block_Hit', 3), 'death': ('Death_A', 8)}),
 'mender': dict(src='Skeleton_Mage.glb', zoom=2.6, tint=('5f7468', .45), eyes='5affb0', big={'head': .54, 'spine': 1.12}, hold=[('handslot.r', 'Skeleton_Staff.gltf', None)], colors={},
    acts={'idle': ('Idle_Combat', 6), 'run': ('Walking_D_Skeletons', 8), 'attack': ('Spellcast_Raise', 10), 'hit': ('Hit_A', 3), 'death': ('Death_A', 8)}),
}
