#!/usr/bin/env python3
"""Rebuilds the ORIGINAL (1.21) Replication machine screens from the upstream textures and the upstream draw coordinates
(ReplicationAddonProvider + each tile's component positions), empty state. Used as the left half of the side-by-side pictures."""
import sys
from PIL import Image
U = '/home/user/mc-mods/_reference/replication-upstream/src/main/resources/assets/replication/textures/gui/'
bg = Image.open(U + 'background.png').convert('RGBA')
ex = Image.open(U + 'replication_terminal_extras.png').convert('RGBA')

def blit(dst, src, x, y, u, v, w, h):
    dst.alpha_composite(src.crop((u, v, u + w, v + h)), (x, y))

def machine(kind):
    im = Image.new('RGBA', (176, 230), (0, 0, 0, 0))
    blit(im, bg, 0, 0, 0, 0, 176, 184)
    slot = lambda x, y: blit(im, bg, x - 1, y - 1, 1, 185, 18, 18)
    energy = lambda x, y: blit(im, bg, x, y, 177, 94, 18, 56)
    tank = lambda x, y: blit(im, bg, x, y, 177, 1, 18, 56)
    def vbar(x, y):
        blit(im, bg, x, y, 211, 1, 11, 56); blit(im, bg, x + 3, y + 3, 229, 1, 5, 50)
    if kind == 'disintegrator':
        energy(9, 28); vbar(48, 28)
        for i in range(3): slot(29, 30 + 18 * i)
        for i in range(1, 7): tank(42 + i * 18, 28)
        blit(im, ex, 34, 25, 244, 161, 6, 3)
    if kind == 'identification_chamber':
        energy(9, 28); slot(44, 48)
        for i in range(3): slot(106, 30 + 18 * i); slot(142, 30 + 18 * i)
        blit(im, bg, 72, 48, 177, 61, 22, 15)
        for (x, y, u, v, w, h) in [(49, 43, 244, 161, 6, 3), (111, 18, 250, 178, 6, 6), (111, 25, 244, 161, 6, 3), (147, 18, 250, 178, 6, 6), (147, 25, 250, 161, 6, 3)]:
            blit(im, ex, x, y, u, v, w, h)
        for i in range(3):
            blit(im, ex, 108, 31 + 18 * i, 244, 164, 12, 14); blit(im, ex, 144, 31 + 18 * i, 244, 164, 12, 14)
    if kind == 'chip_storage':
        off = {0: (0, 0), 1: (21, 0), 2: (42, 21), 3: (42, 42), 4: (21, 63), 5: (0, 63), 6: (-21, 42), 7: (-21, 21)}
        for i in range(8): slot(68 + off[i][0], 18 + off[i][1])
        for (x, y) in [(70, 19), (91, 19), (49, 40), (112, 40), (49, 61), (112, 61), (70, 82), (91, 82)]: blit(im, ex, x, y, 244, 164, 12, 14)
    if kind == 'replicator':
        energy(7, 25); vbar(26, 25)
        for i in range(7): slot(42 + 18 * i, 63)
        blit(im, bg, 43, 28, 1, 185, 18, 18)
        blit(im, ex, 41, 26, 211, 125, 45, 36); blit(im, ex, 100, 58, 250, 161, 6, 3); blit(im, ex, 46, 32, 232, 164, 12, 9)
        blit(im, bg, 154, 84, 196, 166, 14, 14)
    if kind == 'matter_tank':
        tank(32, 28); blit(im, bg, 16, 30, 241, 181, 14, 14); blit(im, bg, 52, 30, 196, 1, 14, 14)
    return im

if __name__ == '__main__':
    out = sys.argv[1]
    for k in ['disintegrator', 'identification_chamber', 'chip_storage', 'replicator', 'matter_tank']:
        machine(k).resize((176 * 3, 230 * 3), Image.NEAREST).save(f'{out}/ref_{k}.png')
    t = Image.open(U + 'replication_terminal.png').convert('RGBA').crop((0, 0, 195, 256))
    canvas = Image.new('RGBA', (230, 256)); canvas.alpha_composite(t)
    blit(canvas, ex, 195, 19, 0, 0, 27, 174)
    canvas.resize((230 * 3, 256 * 3), Image.NEAREST).save(f'{out}/ref_terminal.png')
