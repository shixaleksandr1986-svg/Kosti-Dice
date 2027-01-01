#!/usr/bin/env python3
"""Composite a supplied portrait into a warm retro restaurant scene."""
from pathlib import Path
import sys
import numpy as np
import cv2
from PIL import Image, ImageDraw, ImageFilter, ImageEnhance

W, H = 1100, 1400

def make_background():
    y, x = np.mgrid[0:H, 0:W]
    t = (y / H)[:, :, None]
    top = np.array([35, 22, 17.])[None, None, :]
    bottom = np.array([12, 10, 9.])[None, None, :]
    base = top * (1-t) + bottom * t
    for cx, cy, radius, color in [(130,260,420,(105,57,25)), (950,230,430,(118,65,28)), (560,80,500,(80,43,22))]:
        dist = np.sqrt((x-cx)**2 + (y-cy)**2)
        glow = np.clip(1-dist/radius, 0, 1)**2 * .42
        base += glow[:, :, None] * np.array(color)[None, None, :]
    im = Image.fromarray(np.uint8(np.clip(base,0,255)), "RGB").convert("RGBA")
    d = ImageDraw.Draw(im, "RGBA")
    for xx in range(-30, W+100, 180):
        d.rounded_rectangle((xx,90,xx+145,930), radius=8, fill=(48,27,19,150), outline=(170,112,54,105), width=4)
        d.line((xx+12,110,xx+12,910), fill=(205,151,82,35), width=3)
    d.rectangle((0,80,W,100), fill=(190,139,73,170))
    for cx in (135,965):
        d.ellipse((cx-58,180,cx+58,430), fill=(255,190,103,30))
        d.rounded_rectangle((cx-25,235,cx+25,370), radius=20, fill=(206,151,81,210), outline=(245,207,139,230), width=4)
        d.ellipse((cx-17,250,cx+17,350), fill=(255,222,157,220))
    for cx,cy,r in [(450,90,16),(500,115,10),(550,82,13),(600,120,9),(650,90,15)]:
        d.ellipse((cx-r,cy-r,cx+r,cy+r), fill=(255,197,111,125))
    return im.filter(ImageFilter.GaussianBlur(8))

def cutout(src):
    rgb = np.array(src.convert("RGB"))
    h,w = rgb.shape[:2]
    mask = np.zeros((h,w), np.uint8)
    poly = np.array([(448,62),(490,39),(555,35),(635,48),(715,70),(785,105),(840,165),(878,245),(900,330),(895,420),(870,490),(842,548),(860,585),(930,610),(1025,655),(1099,710),(1099,1399),(0,1399),(0,690),(80,660),(180,635),(285,615),(365,590),(405,545),(390,475),(385,360),(395,255),(410,160)], np.int32)
    cv2.fillPoly(mask, [poly], cv2.GC_PR_FGD)
    cv2.ellipse(mask, (650,380), (255,320), -8, 0, 360, cv2.GC_FGD, -1)
    cv2.rectangle(mask, (0,900), (w-1,h-1), cv2.GC_FGD, -1)
    bgd = np.zeros((1,65),np.float64); fgd = np.zeros((1,65),np.float64)
    cv2.grabCut(rgb, mask, None, bgd, fgd, 5, cv2.GC_INIT_WITH_MASK)
    alpha = np.where((mask==cv2.GC_FGD)|(mask==cv2.GC_PR_FGD),255,0).astype(np.uint8)
    silhouette = np.zeros((h,w),np.uint8)
    outline = np.array([(448,62),(490,39),(555,35),(635,48),(715,70),(785,105),(840,165),(878,245),(900,330),(895,420),(870,490),(842,548),(860,585),(930,610),(1025,655),(1099,710),(1099,1399),(0,1399),(0,690),(80,660),(180,635),(285,615),(365,590),(405,545),(390,475),(385,360),(395,255),(410,160)],np.int32)
    cv2.fillPoly(silhouette,[outline],255)
    alpha = cv2.GaussianBlur(cv2.bitwise_and(alpha,silhouette),(0,0),1.4)
    return Image.fromarray(np.dstack([rgb,alpha]), "RGBA")

def add_drink(scene):
    layer = Image.new("RGBA",(W,H),(0,0,0,0)); d = ImageDraw.Draw(layer,"RGBA")
    d.ellipse((790,1290,1070,1350), fill=(0,0,0,115))
    d.rounded_rectangle((900,1040,1040,1330), radius=27, fill=(105,70,24,225), outline=(224,184,105,235), width=7)
    d.rectangle((930,975,1010,1070), fill=(133,91,35,245), outline=(227,185,108,235), width=6)
    d.rounded_rectangle((927,935,1013,985), radius=8, fill=(36,25,17,255), outline=(205,163,91,255), width=5)
    d.rectangle((915,1110,1025,1235), fill=(228,207,161,235), outline=(75,47,24,230), width=5)
    d.text((970,1140),"AGED",anchor="mm",fill=(49,31,18,255))
    d.text((970,1175),"WHISKY",anchor="mm",fill=(49,31,18,255))
    d.text((970,1210),"RESERVE",anchor="mm",fill=(49,31,18,255))
    d.ellipse((660,1290,855,1350), fill=(0,0,0,120))
    d.polygon([(675,1120),(850,1120),(830,1320),(695,1320)], fill=(190,215,220,45), outline=(231,239,235,235))
    d.line((679,1123,846,1123), fill=(246,248,240,240), width=8)
    d.polygon([(688,1220),(838,1220),(826,1308),(704,1308)], fill=(172,91,19,220))
    d.polygon([(706,1170),(748,1148),(790,1180),(773,1222),(720,1210)], fill=(225,241,239,190), outline=(255,255,255,235))
    d.polygon([(785,1160),(823,1175),(833,1215),(800,1227),(775,1194)], fill=(210,231,233,185), outline=(255,255,255,230))
    d.line((695,1140,704,1290), fill=(255,255,255,145), width=6)
    d.line((840,1140,824,1290), fill=(255,255,255,105), width=4)
    return Image.alpha_composite(scene, layer)

def main():
    src = Image.open(sys.argv[1]).convert("RGB").resize((W,H),Image.Resampling.LANCZOS)
    fg = cutout(src)
    rgb = ImageEnhance.Brightness(ImageEnhance.Color(fg.convert("RGB")).enhance(1.05)).enhance(.97)
    fg = Image.merge("RGBA", (*rgb.split(), fg.getchannel("A")))
    result = Image.alpha_composite(make_background(), fg)
    result = add_drink(result).convert("RGB")
    ImageEnhance.Contrast(result).enhance(1.08).save(sys.argv[2], quality=95)

if __name__ == "__main__":
    if len(sys.argv) != 3: raise SystemExit("usage: retro_restaurant.py input.png output.jpg")
    main()
