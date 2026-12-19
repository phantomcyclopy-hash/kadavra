"""1.5.7: the Google Play icon (512 × 512) and feature graphic (1024 × 500), drawn from the launcher icon's dots and the
app's font. Run from anywhere: python3 tools/store/make_art.py (Pillow). Writes into fastlane/metadata/android/en-US/images."""
import os, re
from PIL import Image, ImageDraw, ImageFont, ImageFilter
ROOT=os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)),'..','..'))
OUT=os.path.join(ROOT,'fastlane/metadata/android/en-US/images')
FONT=os.path.join(ROOT,'app/src/main/res/font')
SRC=os.path.join(ROOT,'app/src/main/res/drawable/ic_launcher_foreground.xml')
dots=[]
for col,x,y in re.findall(r'fillColor="#FF([0-9A-F]{6})" android:pathData="M([\d.]+),([\d.]+)a5', open(SRC).read()):
    dots.append(((int(col[0:2],16),int(col[2:4],16),int(col[4:6],16)), float(x)+5, float(y)))
assert len(dots)==12
SS=4
def draw_dots(d, cx, cy, scale):
    # the launcher's dots: centre (54,54) of a 108 canvas, radius 5
    for c,x,y in dots:
        X=cx+(x-54)*scale; Y=cy+(y-54)*scale; r=5*scale
        d.ellipse([X-r,Y-r,X+r,Y+r], fill=c)
# 1. the store icon: 512 × 512, the adaptive icon as Android draws it (108 canvas on the whole square)
S=512*SS
im=Image.new('RGB',(S,S),(0,0,0)); d=ImageDraw.Draw(im)
draw_dots(d,S/2,S/2,S/108)
im.resize((512,512),Image.LANCZOS).save(os.path.join(OUT,'icon.png'))
# 2. the feature graphic: 1024 × 500
W,H=1024*SS,500*SS
fg=Image.new('RGB',(W,H),(0,0,0))
# a faint glow behind the ring
glow=Image.new('RGB',(W,H),(0,0,0)); gd=ImageDraw.Draw(glow)
cx,cy=250*SS,250*SS
draw_dots(gd,cx,cy,3.6*SS)
glow=glow.resize((W//8,H//8),Image.BILINEAR).filter(ImageFilter.GaussianBlur(10)).resize((W,H),Image.BILINEAR)
fg=Image.blend(fg,glow,0.55)
d=ImageDraw.Draw(fg)
draw_dots(d,cx,cy,3.6*SS)
# the title, its letters in the app's rainbow, spaced as the app spaces them
font=ImageFont.truetype(os.path.join(FONT,'inter_regular.ttf'),88*SS)
rain=[(0xFF,0,0),(0xFB,0x76,0),(0xFA,0xE3,0),(0x47,0xCC,0),(0,0x80,0xFF),(0x50,0,0xFF),(0x80,0,0xEE)]
x=468*SS; base=228*SS
for ch,c in zip('Kadavra',rain):
    d.text((x,base),ch,font=font,fill=c,anchor='ls')
    x+=d.textlength(ch,font=font)+20*SS
sub=ImageFont.truetype(os.path.join(FONT,'inter_medium.ttf'),34*SS)
d.text((474*SS,300*SS),'Free audio workstation',font=sub,fill=(232,232,236),anchor='ls')
small=ImageFont.truetype(os.path.join(FONT,'inter_regular.ttf'),26*SS)
d.text((474*SS,348*SS),'Stretch · Granulate · Compose · Master',font=small,fill=(142,142,147),anchor='ls')
d.text((474*SS,392*SS),'No ads · Nothing collected',font=small,fill=(142,142,147),anchor='ls')
fg.resize((1024,500),Image.LANCZOS).save(os.path.join(OUT,'featureGraphic.png'))
