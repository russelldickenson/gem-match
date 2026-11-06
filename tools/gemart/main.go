// gemart redraws gem_quartz.png (pentagon) and gem_turquoise.png in the style of the other gems:
// dark outline, two-tone glossy body, lighter inset panel, four-point sparkle, soft drop shadow.
// Run from repo root: go run ./tools/gemart [-sheet preview.png]
package main

import (
	"flag"
	"image"
	"image/color"
	"image/draw"
	"image/png"
	"math"
	"os"
	"path/filepath"
)

const (
	size = 256
	ss   = 4 // supersampling per axis
)

type v2 struct{ x, y float64 }

// poly is a convex polygon given counter-clockwise in screen space (y down => clockwise visually; handled by sign).
type poly []v2

// inset returns the polygon moved inward by t along every edge normal.
func (p poly) inset(t float64) poly {
	n := len(p)
	type line struct{ nx, ny, c float64 }
	ls := make([]line, n)
	for i := range p {
		a, b := p[i], p[(i+1)%n]
		dx, dy := b.x-a.x, b.y-a.y
		l := math.Hypot(dx, dy)
		nx, ny := dy/l, -dx/l // outward normal for clockwise-on-screen winding
		ls[i] = line{nx, ny, nx*a.x + ny*a.y - t}
	}
	out := make(poly, n)
	for i := range p {
		l1, l2 := ls[(i+n-1)%n], ls[i]
		det := l1.nx*l2.ny - l1.ny*l2.nx
		out[i] = v2{(l1.c*l2.ny - l2.c*l1.ny) / det, (l1.nx*l2.c - l2.nx*l1.c) / det}
	}
	return out
}

// sd is the signed distance to the polygon (negative inside).
func (p poly) sd(q v2) float64 {
	n := len(p)
	best := math.Inf(1)
	inside := true
	for i := range p {
		a, b := p[i], p[(i+1)%n]
		ex, ey := b.x-a.x, b.y-a.y
		wx, wy := q.x-a.x, q.y-a.y
		h := math.Max(0, math.Min(1, (wx*ex+wy*ey)/(ex*ex+ey*ey)))
		best = math.Min(best, math.Hypot(wx-ex*h, wy-ey*h))
		if ex*wy-ey*wx < 0 { // right of edge => outside for clockwise winding
			inside = false
		}
	}
	if inside {
		return -best
	}
	return best
}

// shape is a rounded polygon inset by t from the outer silhouette.
type shape struct {
	base   poly
	radius float64
}

func (s shape) sd(q v2, t float64) float64 {
	r := math.Max(s.radius-t, 3)
	return s.base.inset(t + r).sd(q) - r
}

type col struct{ r, g, b float64 }

func hex(c uint32) col { return col{float64(c >> 16 & 255), float64(c >> 8 & 255), float64(c & 255)} }
func mix(a, b col, t float64) col {
	t = math.Max(0, math.Min(1, t))
	return col{a.r + (b.r-a.r)*t, a.g + (b.g-a.g)*t, a.b + (b.b-a.b)*t}
}

type palette struct {
	outline, bodyTop, bodyBot, panelTop, panelBot col
}

type gem struct {
	name string
	sh   shape
	pal  palette
	star v2 // sparkle centre
}

type px struct{ r, g, b, a float64 }

// over composites c at alpha a onto d (non-premultiplied accumulation).
func (d *px) over(c col, a float64) {
	if a <= 0 {
		return
	}
	na := a + d.a*(1-a)
	d.r = (c.r*a + d.r*d.a*(1-a)) / na
	d.g = (c.g*a + d.g*d.a*(1-a)) / na
	d.b = (c.b*a + d.b*d.a*(1-a)) / na
	d.a = na
}

func cover(sd float64) float64 { return math.Max(0, math.Min(1, 0.5-sd*float64(ss)/2*1.0)) }

// star is a four-point sparkle with concave sides: |x|^p + |y|^p <= r^p with p<1.
func star(q, c v2, r float64) float64 {
	dx, dy := math.Abs(q.x-c.x)/r, math.Abs(q.y-c.y)/r
	return math.Pow(dx, 0.62) + math.Pow(dy, 0.62) // <1 inside
}

func render(g gem) *image.NRGBA {
	// vertical extent of the silhouette for gradients
	minY, maxY := math.Inf(1), math.Inf(-1)
	for _, p := range g.sh.base {
		minY, maxY = math.Min(minY, p.y), math.Max(maxY, p.y)
	}
	grad := func(y float64) float64 { return (y - minY) / (maxY - minY) }

	img := image.NewNRGBA(image.Rect(0, 0, size, size))
	for y := 0; y < size; y++ {
		for x := 0; x < size; x++ {
			var acc [4]float64
			for sy := 0; sy < ss; sy++ {
				for sx := 0; sx < ss; sx++ {
					q := v2{float64(x) + (float64(sx)+0.5)/ss, float64(y) + (float64(sy)+0.5)/ss}
					var d px
					// drop shadow
					sh := g.sh.sd(v2{q.x, q.y - 9}, 0)
					d.over(hex(0x0a1030), 0.38*math.Max(0, math.Min(1, 1-sh/16)))
					// outline
					d.over(g.pal.outline, cover(g.sh.sd(q, 0)))
					// body: glossy vertical gradient with a darker bottom bevel
					t := grad(q.y)
					body := mix(g.pal.bodyTop, g.pal.bodyBot, math.Pow(t, 1.3))
					d.over(body, cover(g.sh.sd(q, 13)))
					// inset panel
					pt := grad(q.y)
					panel := mix(g.pal.panelTop, g.pal.panelBot, math.Pow(pt, 1.1))
					d.over(panel, cover(g.sh.sd(q, 34)))
					// soft top-left sheen on the panel
					sheen := math.Max(0, 1-math.Hypot(q.x-g.star.x*1.1, q.y-g.star.y*1.1)/70)
					d.over(hex(0xffffff), 0.16*sheen*cover(g.sh.sd(q, 34)))
					// sparkle
					s := star(q, g.star, 19)
					d.over(hex(0xffffff), math.Max(0, math.Min(1, (1-s)*6)))
					acc[0] += d.r * d.a
					acc[1] += d.g * d.a
					acc[2] += d.b * d.a
					acc[3] += d.a
				}
			}
			n := float64(ss * ss)
			if acc[3] > 0 {
				img.SetNRGBA(x, y, color.NRGBA{
					uint8(math.Round(acc[0] / acc[3])), uint8(math.Round(acc[1] / acc[3])),
					uint8(math.Round(acc[2] / acc[3])), uint8(math.Round(acc[3] / n * 255)),
				})
			}
		}
	}
	return img
}

func save(path string, img image.Image) {
	f, err := os.Create(path)
	if err != nil {
		panic(err)
	}
	defer f.Close()
	if err := png.Encode(f, img); err != nil {
		panic(err)
	}
}

func main() {
	sheet := flag.String("sheet", "", "write a side-by-side preview with the other gems to this path")
	out := flag.String("out", "app/src/main/res/drawable-nodpi", "output directory")
	flag.Parse()

	cx, cy := 128.0, 122.0
	const R, pcy = 124.0, 110.0 // regular pentagon pointing down, bbox centred vertically
	pentagon := make(poly, 5)
	for k := range pentagon {
		a := (90 + 72*float64(k)) * math.Pi / 180
		pentagon[k] = v2{cx + R*math.Cos(a), pcy + R*math.Sin(a)}
	}
	diamond := poly{{cx, cy - 116}, {cx + 114, cy}, {cx, cy + 116}, {cx - 114, cy}}

	gems := []gem{
		{"quartz", shape{pentagon, 24}, palette{
			outline: hex(0x5c1744), bodyTop: hex(0xf27ac0), bodyBot: hex(0xb8337f),
			panelTop: hex(0xfb9dd3), panelBot: hex(0xe85fae)}, v2{100, 78}},
		{"turquoise", shape{diamond, 20}, palette{
			outline: hex(0x0b4650), bodyTop: hex(0x46e3d3), bodyBot: hex(0x0e9a9e),
			panelTop: hex(0x7bf2e4), panelBot: hex(0x26c6c2)}, v2{104, 92}},
	}
	for _, g := range gems {
		save(filepath.Join(*out, "gem_"+g.name+".png"), render(g))
	}

	if *sheet != "" {
		names := []string{"ruby", "emerald", "sapphire", "citrine", "amethyst", "opal", "quartz", "turquoise"}
		sh := image.NewNRGBA(image.Rect(0, 0, 4*size, 2*size))
		draw.Draw(sh, sh.Bounds(), &image.Uniform{color.NRGBA{0x2a, 0x2f, 0x55, 255}}, image.Point{}, draw.Src)
		for i, n := range names {
			f, err := os.Open(filepath.Join(*out, "gem_"+n+".png"))
			if err != nil {
				panic(err)
			}
			im, _ := png.Decode(f)
			f.Close()
			draw.Draw(sh, image.Rect(i%4*size, i/4*size, i%4*size+size, i/4*size+size), im, im.Bounds().Min, draw.Over)
		}
		save(*sheet, sh)
	}
}
