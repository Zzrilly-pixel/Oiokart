from PIL import Image
N = 12
class G:
    def __init__(s): s.c = [[0]*N for _ in range(N)]
    def p(s, x, y, v=1):
        if 0 <= x < N and 0 <= y < N: s.c[y][x] = v
    def line(s, x0, y0, x1, y1, v=1):
        dx, dy = abs(x1-x0), -abs(y1-y0); sx = 1 if x0<x1 else -1; sy = 1 if y0<y1 else -1
        e = dx+dy
        while True:
            s.p(x0, y0, v)
            if x0==x1 and y0==y1: break
            e2 = 2*e
            if e2 >= dy: e += dy; x0 += sx
            if e2 <= dx: e += dx; y0 += sy
    def thick(s, x0, y0, x1, y1, v=1):
        s.line(x0, y0, x1, y1, v); s.line(x0+1, y0, x1+1, y1, v); s.line(x0, y0+1, x1, y1+1, v)
    def rect(s, x, y, w, h, fill=True, v=1):
        for j in range(h):
            for i in range(w):
                if fill or i in (0, w-1) or j in (0, h-1): s.p(x+i, y+j, v)
    def rows(s): return [''.join('#' if v else '.' for v in r) for r in s.c]

def pen():
    g = G(); g.thick(7,1,2,6); g.rect(9,1,2,2); g.p(8,3,0)
    g.p(1,7); g.p(2,7); g.p(1,8); g.p(0,10); g.p(0,9); g.p(1,9); g.p(0,10); g.p(0,11); g.p(1,10)
    return g
def pen():
    g = G()
    g.rect(8,0,3,2)                 # eraser cap
    g.thick(7,2,3,6)                # body
    g.p(10,2,0); g.p(11,1)          # tidy cap
    for x,y in [(2,7),(1,8),(1,7),(0,9),(0,10),(1,9)]: g.p(x,y)
    g.p(0,11); g.p(1,10)
    return g
def marker():
    g = G()
    g.rect(7,0,4,3)
    g.thick(6,3,2,7); g.thick(7,3,3,7); g.thick(8,3,4,7)
    g.rect(0,9,5,2)
    return g
def eraser():
    g = G()
    for k in range(5): g.line(5+k, 1, 0+k, 6)   # slanted block body
    g.line(11,1,6,6); g.line(11,2,6,7); g.line(10,1,5,6)
    g.rect(0,10,12,2)
    return g
def line_():
    g = G(); g.rect(0,9,3,3); g.rect(9,0,3,3); g.thick(2,8,8,2)
    return g
def rect_():
    g = G(); g.rect(1,2,10,8,fill=False); g.rect(2,3,8,6,fill=False,v=0); g.rect(2,3,8,1); g.rect(2,3,1,6) if False else None
    g = G(); g.rect(1,2,10,8,fill=False); g.rect(2,3,8,6,fill=False)
    g = G(); g.rect(1,2,10,8,fill=False)
    for x in range(1,11): g.p(x,3)
    for y in range(2,10): g.p(2,y)
    g = G(); g.rect(1,2,10,8,fill=False)
    g.rect(2,3,8,6,fill=False)
    return g
def oval():
    g = G()
    for x,y in [(4,1),(5,1),(6,1),(7,1),(2,2),(3,2),(8,2),(9,2),(1,3),(10,3),(0,4),(11,4),(0,5),(11,5),(0,6),(11,6),(0,7),(11,7),(1,8),(10,8),(2,9),(3,9),(8,9),(9,9),(4,10),(5,10),(6,10),(7,10)]:
        g.p(x,y)
    return g
def undo():
    g = G()
    g.rect(2,1,1,6) if False else None
    g.line(1,4,4,1); g.line(1,4,4,7); g.rect(1,4,1,1)
    g.rect(2,3,6,2); 
    g.rect(8,3,2,1); g.rect(9,4,2,2); g.rect(10,6,1,2); g.rect(8,8,2,1); g.rect(2,8,6,1) if False else None
    g = G()
    g.p(3,0); g.p(2,1); g.p(3,1); g.p(1,2); g.p(2,2); g.p(3,2); g.p(0,3); g.p(1,3); g.p(2,3)
    g.p(1,4); g.p(2,4); g.p(3,4)   # arrow head
    g.rect(2,3,6,2)
    g.rect(8,3,2,2); g.rect(9,5,2,3); g.rect(8,8,2,2); g.rect(3,9,5,1) if False else None
    g.rect(4,9,5,2)
    return g
def undo():
    g = G()
    # arrowhead pointing left
    for y,(a,b) in enumerate([(2,3),(1,3),(0,3)]):
        pass
    g.p(3,1); g.p(2,2); g.p(3,2); g.p(1,3); g.p(2,3); g.p(3,3)
    g.p(0,4); g.p(1,4); g.p(2,4); g.p(3,4); g.p(1,5); g.p(2,5); g.p(3,5); g.p(2,6); g.p(3,6); g.p(3,7)
    g = G()
    g.p(3,1); g.p(2,2); g.p(3,2); g.p(1,3); g.p(2,3); g.p(3,3); g.p(0,4); g.p(1,4)
    g.p(1,5); g.p(2,5); g.p(3,5); g.p(2,6); g.p(3,6); g.p(3,7)
    g.rect(2,3,1,1,v=1)
    g = G()
    g.p(3,0); g.p(2,1); g.p(3,1); g.p(1,2); g.p(2,2); g.p(3,2); g.p(0,3); g.p(1,3); g.p(2,3); g.p(3,3)
    g.p(1,4); g.p(2,4); g.p(3,4); g.p(2,5); g.p(3,5); g.p(3,6)
    g.rect(4,3,5,2); g.rect(9,4,2,2); g.rect(10,6,2,3); g.rect(9,9,2,1); g.rect(5,10,5,1) if False else None
    g.rect(9,8,2,2); g.rect(4,10,6,1) if False else None
    return g
def mirror(g):
    h = G()
    for y in range(N):
        for x in range(N):
            h.c[y][N-1-x] = g.c[y][x]
    return h
def trash():
    g = G()
    g.rect(4,0,4,1); g.rect(1,1,10,1); g.rect(2,3,8,8,fill=False)
    g.rect(2,3,8,1)
    for y in range(4,11): g.p(4,y); g.p(7,y)
    g.rect(2,10,8,2)
    return g
def save():
    g = G()
    g.rect(1,0,10,2); g.rect(5,2,2,5); 
    g.p(3,5); g.p(4,6); g.p(8,5) if False else None
    g = G()
    g.rect(5,0,2,6)
    g.p(2,4); g.p(3,5); g.p(4,6); g.p(5,6) if False else None
    g.p(9,4); g.p(8,5); g.p(7,6)
    g.p(3,4) if False else None
    g.rect(0,8,2,3); g.rect(10,8,2,3); g.rect(0,10,12,2)
    g.p(2,3) if False else None
    g.p(3,4); g.p(8,4)
    return g
def user():
    g = G()
    g.rect(4,0,4,1); g.rect(3,1,6,4); g.rect(4,5,4,1)
    g.rect(1,7,10,1); g.rect(0,8,12,4)
    return g
def close():
    g = G()
    for i in range(10): g.p(1+i, 1+i); g.p(2+i, 1+i) if i < 9 else None; g.p(10-i, 1+i); g.p(9-i, 1+i) if i < 9 else None
    return g
def check():
    g = G()
    for i in range(4): g.p(0+i, 5+i); g.p(1+i, 5+i)
    for i in range(7): g.p(3+i, 8-i); g.p(4+i, 8-i)
    return g
def eye():
    g = G()
    g.rect(3,2,6,1); g.rect(1,3,2,1); g.rect(9,3,2,1); g.rect(0,4,1,4); g.rect(11,4,1,4)
    g.rect(1,8,2,1); g.rect(9,8,2,1); g.rect(3,9,6,1)
    g.rect(5,4,2,4)
    return g
def eyeoff():
    g = eye()
    for i in range(11): g.p(i, 11-i); g.p(i+1, 11-i) if i < 11 else None
    return g
def paper():
    g = G()
    g.rect(0,0,12,12,fill=False)
    g.rect(4,0,1,12); g.rect(8,0,1,12); g.rect(0,4,12,1); g.rect(0,8,12,1)
    return g
def lock():
    g = G()
    g.rect(3,0,6,1); g.rect(2,1,2,4); g.rect(8,1,2,4)
    g.rect(1,5,10,7); g.rect(5,7,2,3,v=0)
    return g
def palette():
    g = G()
    g.rect(0,0,5,5); g.rect(7,0,5,5); g.rect(0,7,5,5); g.rect(7,7,5,5)
    return g
def plus():
    g = G(); g.rect(5,1,2,10); g.rect(1,5,10,2); return g


def inside(poly, px, py):
    c = False; n = len(poly); j = n-1
    for i in range(n):
        xi, yi = poly[i]; xj, yj = poly[j]
        if ((yi > py) != (yj > py)) and (px < (xj-xi)*(py-yi)/(yj-yi) + xi): c = not c
        j = i
    return c
def poly_fill(g, poly, v=1):
    for y in range(N):
        for x in range(N):
            if inside(poly, x+0.5, y+0.5): g.p(x, y, v)
def band(A, B, w, tip=None, flat=False):
    # A -> B axis, half-width w along (1,1)/sqrt2
    k = w * 0.7071
    n = (k, k)
    pts = [(A[0]+n[0], A[1]+n[1]), (A[0]-n[0], A[1]-n[1]), (B[0]-n[0], B[1]-n[1])]
    if tip is not None: pts.append(tip)
    pts.append((B[0]+n[0], B[1]+n[1]))
    return pts
def pen():
    g = G()
    poly_fill(g, band((11.0,1.0),(3.6,8.4),1.9,tip=(0.2,11.8)))
    # cap separation
    for (x,y) in [(9,3),(8,2),(10,4),(9,2),(10,3),(8,4)]:
        pass
    g.p(10,2,0); g.p(9,3,0); g.p(8,4,0); g.p(11,2,0); g.p(10,3,0); g.p(9,4,0)
    # nib separation
    g.p(3,7,0); g.p(4,6,0); g.p(2,8,0)
    return g
def marker():
    g = G()
    poly_fill(g, band((10.6,0.6),(4.4,6.8),2.7))
    g.p(9,2,0); g.p(8,3,0); g.p(10,3,0); g.p(9,4,0); g.p(8,2,0); g.p(10,2,0); g.p(9,3,0)
    g.rect(0,9,5,3)
    g.p(5,8,0)
    return g
def eraser():
    g = G()
    g.rect(1,3,10,6,fill=False)
    g.rect(1,3,4,6)
    g.rect(0,10,12,2) if False else None
    for x in range(0,12): g.p(x,11)
    return g
def line_():
    g = G()
    g.rect(0,9,3,3); g.rect(9,0,3,3)
    g.line(2,8,8,2); g.line(3,8,9,2) if False else None
    g.line(3,9,9,3) if False else None
    g.line(2,9,9,2)
    return g
def rect_():
    g = G()
    g.rect(1,2,10,8,fill=False)
    g.rect(0,1,3,3); g.rect(9,1,3,3); g.rect(0,8,3,3); g.rect(9,8,3,3)
    return g

def eyeoff():
    g = G()
    g.rect(3,2,6,1); g.rect(1,3,2,1); g.rect(9,3,2,1); g.rect(0,4,1,4); g.rect(11,4,1,4)
    g.rect(1,8,2,1); g.rect(9,8,2,1); g.rect(3,9,6,1)
    for i in range(12):
        for dx,dy in [(0,0),(1,0),(-1,0),(0,1),(0,-1)]:
            g.p(i+dx, 11-i+dy, 0)
    for i in range(12): g.p(i, 11-i)
    return g

def carve(g, c):
    for y in range(N):
        for x in range(N):
            if x - y == c: g.p(x, y, 0)
def pen():
    g = G()
    poly_fill(g, band((11.2,0.8),(3.4,8.6),1.9,tip=(0.2,11.8)))
    carve(g, 7); carve(g, -3)
    return g
def marker():
    g = G()
    poly_fill(g, band((11.6,0.4),(4.0,8.0),2.4))
    carve(g, 8)
    poly_fill(g, band((3.4,8.6),(0.9,11.1),1.0))
    carve(g, -5)
    return g

def image_():
    g = G()
    g.rect(0,1,12,10,fill=False)
    g.rect(8,3,2,2)
    g.line(1,9,4,6); g.line(4,6,7,9); g.line(6,8,8,6); g.line(8,6,10,8)
    return g
def share():
    g = G()
    g.rect(0,4,3,4); g.rect(9,0,3,3); g.rect(9,9,3,3)
    g.line(3,5,9,2); g.line(3,6,9,9); g.line(3,6,9,10)
    return g
def folder():
    g = G()
    g.rect(0,1,5,2); g.rect(0,3,12,8,fill=False)
    g.rect(0,3,12,2)
    return g

ICONS = {
 'Pen': pen(), 'Marker': marker(), 'Eraser': eraser(), 'Line': line_(), 'Rect': rect_(), 'Oval': oval(),
 'Undo': undo(), 'Redo': mirror(undo()), 'Trash': trash(), 'Save': save(), 'User': user(),
 'Close': close(), 'Check': check(), 'Eye': eye(), 'EyeOff': eyeoff(), 'Paper': paper(),
 'Lock': lock(), 'Palette': palette(), 'Plus': plus(), 'Image': image_(), 'Share': share(), 'Folder': folder(),
}

if __name__ == '__main__':
    cell = 14; pad = 10; per = 7
    names = list(ICONS)
    rowsn = (len(names)+per-1)//per
    W = per*(N*cell+pad)+pad; H = rowsn*(N*cell+pad)+pad
    im = Image.new('RGB', (W,H), 'white')
    for i,n in enumerate(names):
        ox = pad + (i%per)*(N*cell+pad); oy = pad + (i//per)*(N*cell+pad)
        for y,r in enumerate(ICONS[n].rows()):
            for x,ch in enumerate(r):
                if ch=='#':
                    for yy in range(cell):
                        for xx in range(cell):
                            im.putpixel((ox+x*cell+xx, oy+y*cell+yy), (0,0,0))
    im.save('/home/claude/work/frames/icons.png')
    print(names)
