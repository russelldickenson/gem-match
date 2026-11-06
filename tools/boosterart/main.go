// boosterart draws booster_hammer.png and booster_shuffle.png in the app's cartoon style:
// navy outline, glossy gradient fill, white sparkle, soft drop shadow.
// Run from repo root: go run ./tools/boosterart [-sheet preview.png]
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
	ss   = 4
)

type v2 struct{ x, y float64 }

type col struct{ r, g, b float64 }

func hex(c uint32) col { return col{float64(c >> 16 & 255), float64(c >> 8 & 255), float64(c & 255)} }
func mix(a, b col, t float64) col {
	t = math.Max(0, math.Min(1, t))
	return col{a.r + (b.r-a.r)*t, a.g + (b.g-a.g)*t, a.b + (b.b-a.b)*t}
}

type px struct{ r, g, b, a float64 }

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

func cover(sd float64) float64 { return math.Max(0, math.Min(1, 0.5-sd*float64(ss)/2)) }

type sdf func(p v2) float64

// box is a rounded rectangle centred on c, rotated by ang radians.
func box(c v2, half v2, r, ang float64) sdf {
	s, co := math.Sin(-ang), math.Cos(-ang)
	return func(p v2) float64 {
		dx, dy := p.x-c.x, p.y-c.y
		x, y := dx*co-dy*s, dx*s+dy*co
		qx, qy := math.Abs(x)-half.x+r, math.Abs(y)-half.y+r
		return math.Hypot(math.Max(qx, 0), math.Max(qy, 0)) + math.Min(math.Max(qx, qy), 0) - r
	}
}

// stroke is a thick polyline with round caps.
func stroke(pts []v2, w float64) sdf {
	return func(p v2) float64 {
		best := math.Inf(1)
		for i := 0; i+1 < len(pts); i++ {
			a, b := pts[i], pts[i+1]
			ex, ey := b.x-a.x, b.y-a.y
			wx, wy := p.x-a.x, p.y-a.y
			h := math.Max(0, math.Min(1, (wx*ex+wy*ey)/(ex*ex+ey*ey)))
			best = math.Min(best, math.Hypot(wx-ex*h, wy-ey*h))
		}
		return best - w/2
	}
}

// triangle with rounded corners (radius r), clockwise on screen.
func triangle(a, b, c v2, r float64) sdf {
	poly := []v2{a, b, c}
	// shrink by r via centroid-directed inset along edge normals, then inflate by r
	cx, cy := (a.x+b.x+c.x)/3, (a.y+b.y+c.y)/3
	return func(p v2) float64 {
		best := math.Inf(1)
		inside := true
		for i := range poly {
			s, e := poly[i], poly[(i+1)%3]
			ex, ey := e.x-s.x, e.y-s.y
			wx, wy := p.x-s.x, p.y-s.y
			h := math.Max(0, math.Min(1, (wx*ex+wy*ey)/(ex*ex+ey*ey)))
			best = math.Min(best, math.Hypot(wx-ex*h, wy-ey*h))
			cr := ex*wy - ey*wx
			ocr := ex*(cy-s.y) - ey*(cx-s.x)
			if cr*ocr < 0 {
				inside = false
			}
		}
		if inside {
			best = -best
		}
		return best - r
	}
}

func union(fs ...sdf) sdf {
	return func(p v2) float64 {
		m := math.Inf(1)
		for _, f := range fs {
			m = math.Min(m, f(p))
		}
		return m
	}
}

type layer struct {
	shape    sdf
	top, bot col
	y0, y1   float64 // gradient range
	outline  col
	band     bool // draw a darker band across the shape's axis (hammer head rings)
}

func star(q, c v2, r float64) float64 {
	return math.Pow(math.Abs(q.x-c.x)/r, 0.62) + math.Pow(math.Abs(q.y-c.y)/r, 0.62)
}

func render(layers []layer, sparkle v2, sparkR float64) *image.NRGBA {
	all := make([]sdf, len(layers))
	for i, l := range layers {
		all[i] = l.shape
	}
	whole := union(all...)
	const ow = 9.0
	navy := hex(0x0d1b3e)
	img := image.NewNRGBA(image.Rect(0, 0, size, size))
	for y := 0; y < size; y++ {
		for x := 0; x < size; x++ {
			var acc [4]float64
			for sy := 0; sy < ss; sy++ {
				for sx := 0; sx < ss; sx++ {
					q := v2{float64(x) + (float64(sx)+0.5)/ss, float64(y) + (float64(sy)+0.5)/ss}
					var d px
					sh := whole(v2{q.x, q.y - 9}) - ow
					d.over(hex(0x0a1030), 0.38*math.Max(0, math.Min(1, 1-sh/14)))
					for _, l := range layers {
						sd := l.shape(q)
						d.over(l.outline, cover(sd-ow))
						t := (q.y - l.y0) / (l.y1 - l.y0)
						fill := mix(l.top, l.bot, math.Pow(math.Max(0, math.Min(1, t)), 1.2))
						d.over(fill, cover(sd))
						// glossy rim: a lighter line just inside the top-left edge
						rim := cover(math.Abs(sd+7) - 2.2)
						lit := math.Max(0, math.Min(1, 1-t*1.6))
						d.over(hex(0xffffff), 0.45*rim*lit*cover(sd))
					}
					st := star(q, sparkle, sparkR)
					d.over(hex(0xffffff), math.Max(0, math.Min(1, (1-st)*6)))
					_ = navy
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

func bezier(a, c1, c2, b v2) []v2 {
	out := make([]v2, 0, 41)
	for i := 0; i <= 40; i++ {
		t := float64(i) / 40
		u := 1 - t
		out = append(out, v2{
			u*u*u*a.x + 3*u*u*t*c1.x + 3*u*t*t*c2.x + t*t*t*b.x,
			u*u*u*a.y + 3*u*u*t*c1.y + 3*u*t*t*c2.y + t*t*t*b.y,
		})
	}
	return out
}

func hammer() *image.NRGBA {
	ang := -40 * math.Pi / 180 // head up-left, handle down-right
	c := v2{128, 132}
	// local frame: handle along +y from the head. rotate the box centres into place.
	rot := func(x, y float64) v2 {
		s, co := math.Sin(ang), math.Cos(ang)
		return v2{c.x + x*co - y*s, c.y + x*s + y*co}
	}
	handle := layer{
		shape: box(rot(0, 42), v2{16, 78}, 10, ang),
		top:   hex(0xffca4a), bot: hex(0xff8a1f), y0: 90, y1: 232, outline: hex(0x0d1b3e),
	}
	head := layer{
		shape: box(rot(0, -52), v2{74, 40}, 16, ang),
		top:   hex(0xd9e6fb), bot: hex(0x6f8bc0), y0: 20, y1: 130, outline: hex(0x0d1b3e),
	}
	return render([]layer{handle, head}, v2{84, 62}, 17)
}

func shuffle() *image.NRGBA {
	gold := func(s sdf) layer {
		return layer{shape: s, top: hex(0xffca4a), bot: hex(0xff8a1f), y0: 60, y1: 200, outline: hex(0x0d1b3e)}
	}
	teal := func(s sdf) layer {
		return layer{shape: s, top: hex(0x5be6c8), bot: hex(0x2db596), y0: 60, y1: 200, outline: hex(0x0d1b3e)}
	}
	// gold arrow: bottom-left to top-right; teal arrow: top-left to bottom-right (drawn on top)
	pA := bezier(v2{36, 184}, v2{110, 184}, v2{140, 74}, v2{184, 74})
	pB := bezier(v2{36, 72}, v2{110, 72}, v2{140, 182}, v2{184, 182})
	a := union(stroke(pA, 28), triangle(v2{178, 40}, v2{232, 74}, v2{178, 108}, 6))
	b := union(stroke(pB, 28), triangle(v2{178, 148}, v2{232, 182}, v2{178, 216}, 6))
	return render([]layer{gold(a), teal(b)}, v2{66, 58}, 16)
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
	sheet := flag.String("sheet", "", "write a preview next to a few existing gems")
	out := flag.String("out", "app/src/main/res/drawable-nodpi", "output directory")
	flag.Parse()
	save(filepath.Join(*out, "booster_hammer.png"), hammer())
	save(filepath.Join(*out, "booster_shuffle.png"), shuffle())
	if *sheet != "" {
		names := []string{"gem_ruby", "gem_emerald", "booster_hammer", "booster_shuffle"}
		sh := image.NewNRGBA(image.Rect(0, 0, 4*size, size))
		draw.Draw(sh, sh.Bounds(), &image.Uniform{color.NRGBA{0x2a, 0x2f, 0x55, 255}}, image.Point{}, draw.Src)
		for i, n := range names {
			f, err := os.Open(filepath.Join(*out, n+".png"))
			if err != nil {
				panic(err)
			}
			im, _ := png.Decode(f)
			f.Close()
			draw.Draw(sh, image.Rect(i*size, 0, i*size+size, size), im, im.Bounds().Min, draw.Over)
		}
		save(*sheet, sh)
	}
}
