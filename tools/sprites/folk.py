"""The people of Ashford, dressed over the same free models as the hero (CC0). Muted wool, linen and leather; one own colour each."""
import math
from mathutils import Matrix, Vector
LEATHER, DARKL, WOOL, LINEN, IRON, BRASS = ('6b4226', 0, .7), ('2e2018', 0, .7), ('6d6a66', 0, .95), ('b7a98c', 0, .95), ('5b5a60', .7, .45), ('c08a3c', .8, .4)
GREY, WHITE, OCHRE, SAGE, RUST, BLUE = ('8d8a86', 0, .9), ('c9c4ba', 0, .9), ('b98a2e', 0, .95), ('5f7350', 0, .95), ('8a4328', 0, .95), ('3f5a78', 0, .95)
WARM = ('ffb45a', 0, .5)

def hide(K, *names):
    for o in K.sc.objects:
        if o.type == 'MESH' and any(n in o.name for n in names): o.hide_render = True
def apron(K, c, low=.62, wide=.34):
    K.on('Hips', 'box', (wide, .03, low), (0, -.128, -low / 2 + .06), c, (2, 0, 0)); K.on('Chest', 'box', (wide * .72, .03, .36), (0, -.118, .0), c, (-4, 0, 0)); K.on('Hips', 'tube', (.37, .30, .05), (0, 0, .06), DARKL)
def skirt(K, c, l=.86, w=.62):
    K.on('Hips', 'cup', (w, w * .86, l), (0, .01, -l / 2 + .08), c, top=.52); K.on('Hips', 'tube', (.36, .29, .06), (0, 0, .08), DARKL)
def shawl(K, c):
    K.on('Chest', 'ball', (.52, .40, .34), (0, .01, .12), c, cut=-.05); K.on('Chest', 'spike', (.34, .10, .36), (0, -.15, -.10), c, (176, 0, 0))
def bun(K, c, big=1.):
    K.on('Head', 'ball', (.27, .29, .26), (0, .035, .13), c, cut=-.02); K.on('Head', 'ball', (.13 * big, .13 * big, .13 * big), (0, .16, .24), c)
def beard(K, c, l=.22, w=.17):
    K.on('Head', 'ball', (w, .10, l), (0, -.10, .02 - l * .25), c)
def lantern(K, bone, at):
    K.on(bone, 'tube', (.10, .10, .13), at, WARM, posed=True, glow=5); K.on(bone, 'tube', (.13, .13, .02), (at[0], at[1], at[2] - .075), IRON, posed=True); K.on(bone, 'spike', (.14, .14, .08), (at[0], at[1], at[2] + .10), IRON, posed=True)
done = lambda K: (lambda act, t: K.place())

def hilda(K, C):
    hide(K, 'Backpack'); bun(K, GREY, 1.25); apron(K, LEATHER, .70, .38); K.both('UpperArm', 'ball', (.21, .20, .20), (.03, 0, .01), ('4a4038', 0, .9)); K.both('LowerArm', 'tube', (.115, .115, .12), (.17, 0, 0), LEATHER, (0, 90, 0))
    K.on('Middle1.R', 'tube', (.045, .045, .52), (0, -.13, .02), DARKL, (90, 0, 0), posed=True); K.on('Middle1.R', 'box', (.12, .12, .22), (0, -.40, .02), IRON, posed=True)
    return done(K)
def bram(K, C):
    K.on('Chest', 'box', (.46, .30, .56), (0, .27, .06), LEATHER, bevel=.05); K.on('Chest', 'tube', (.17, .17, .58), (0, .27, .42), OCHRE, (0, 90, 0)); K.on('Chest', 'tube', (.15, .15, .50), (0, .30, -.24), RUST, (0, 90, 0)); K.on('Chest', 'ball', (.13, .13, .15), (.27, .27, -.02), BRASS)
    K.on('Chest', 'ball', (.34, .30, .15), (0, -.02, .20), OCHRE); K.on('Chest', 'box', (.08, .03, .30), (.06, -.155, .04), OCHRE, (0, 6, 0)); beard(K, ('2a1c14', 0, .9), .10, .13); K.on('Hips', 'tube', (.37, .29, .06), (0, 0, .06), DARKL); K.on('Hips', 'ball', (.11, .09, .13), (.17, -.08, -.04), LEATHER)
    return done(K)
def edric(K, C):
    hide(K, 'Backpack'); skirt(K, WOOL, .92, .66); K.on('Chest', 'ball', (.56, .44, .56), (0, .02, .02), WOOL, cut=-.2); K.on('Head', 'ball', (.30, .30, .22), (0, .07, .02), WOOL, cut=-.02); beard(K, WHITE, .42, .19); K.on('Head', 'box', (.16, .03, .03), (0, -.125, .12), WHITE)
    K.on('Middle1.R', 'tube', (.035, .035, 1.5), (0, -.02, .02), DARKL, posed=True); lantern(K, 'Middle1.L', (0, -.03, -.16)); return done(K)
def maren(K, C):
    hide(K, 'Backpack'); skirt(K, RUST); shawl(K, GREY); bun(K, WHITE); K.on('Hips', 'box', (.26, .03, .5), (0, -.185, -.2), LINEN, (-14, 0, 0))
    for x in (-.05, .05): K.on('Head', 'tube', (.062, .062, .012), (x, -.142, .115), BRASS, (90, 0, 0))
    return done(K)
def signe(K, C):
    hide(K, 'Backpack'); skirt(K, SAGE); bun(K, GREY); K.on('Chest', 'ball', (.40, .30, .40), (0, 0, .02), SAGE, cut=-.2); K.on('Hips', 'box', (.28, .03, .56), (0, -.195, -.24), LINEN, (-14, 0, 0)); K.on('Chest', 'box', (.22, .03, .28), (0, -.128, .0), LINEN, (-4, 0, 0))
    K.on('Middle1.L', 'cup', (.24, .24, .14), (0, -.05, -.10), ('8a6a3a', 0, .9), posed=True, top=1.3); [K.on('Middle1.L', 'spike', (.05, .05, .16), (x, -.05, 0), SAGE, posed=True) for x in (-.06, 0, .06)]; return done(K)
def orvar(K, C):
    hide(K, 'Backpack'); apron(K, DARKL, .5, .36); beard(K, ('3a2a1c', 0, .9), .16, .16); K.both('LowerArm', 'tube', (.12, .12, .26), (.13, 0, 0), ('14100e', 0, .8), (0, 90, 0)); K.both('UpperArm', 'ball', (.24, .22, .22), (.03, 0, .01), LINEN); return done(K)
def knut(K, C):
    hide(K, 'Backpack'); K.on('Head', 'ball', (.29, .33, .14), (0, -.01, .235), BLUE, (-6, 8, 0)); K.on('Head', 'box', (.20, .14, .02), (0, -.17, .205), BLUE, (-10, 8, 0)); K.on('Hips', 'tube', (.36, .28, .05), (0, 0, .06), LEATHER); K.on('Chest', 'box', (.07, .03, .42), (0, -.13, .0), LEATHER, (0, 36, 0)); return done(K)
def toby(K, C):
    hide(K, 'Backpack'); K.on('Hips', 'tube', (.40, .33, .30), (0, 0, .0), OCHRE); K.on('Chest', 'ball', (.38, .30, .40), (0, 0, .0), OCHRE, cut=-.2); K.on('Foot.R', 'ball', (.22, .42, .24), (0, -.08, .02), DARKL); K.on('LowerLeg.R', 'tube', (.21, .21, .28), (0, 0, -.22), DARKL); return done(K)
def build(K, name, C): return globals()[name](K, C)
