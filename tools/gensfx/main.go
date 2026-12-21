// Generates the synthesized sound effects in app/src/main/res/raw.
// Run from repo root: go run ./tools/gensfx
package main

import (
	"encoding/binary"
	"math"
	"math/rand"
	"os"
	"path/filepath"
)

const sr = 22050

type buf []float64

func newBuf(sec float64) buf { return make(buf, int(sec*sr)) }

func env(t, dur, attack float64) float64 {
	if t < attack {
		return t / attack
	}
	return math.Exp(-5 * (t - attack) / (dur - attack))
}

// tone adds a sine (with soft 2nd/3rd harmonic) sweeping f0->f1 starting at start.
func (b buf) tone(start, dur, f0, f1, amp, bright float64) {
	phase := 0.0
	n := int(dur * sr)
	s := int(start * sr)
	for i := 0; i < n && s+i < len(b); i++ {
		t := float64(i) / sr
		f := f0 + (f1-f0)*t/dur
		phase += 2 * math.Pi * f / sr
		v := math.Sin(phase) + bright*0.4*math.Sin(2*phase) + bright*0.2*math.Sin(3*phase)
		b[s+i] += v * amp * env(t, dur, 0.004)
	}
}

// partial adds an exponentially decaying partial with its own fast attack,
// used to synthesize struck objects (glass, bell, crystal) where every
// partial rings and dies at its own rate.
func (b buf) partial(start, dur, f, amp, decay float64) {
	n := int(dur * sr)
	s := int(start * sr)
	phase := 0.0
	for i := 0; i < n && s+i < len(b); i++ {
		t := float64(i) / sr
		phase += 2 * math.Pi * f / sr
		atk := 1.0
		if t < 0.003 {
			atk = t / 0.003
		}
		b[s+i] += math.Sin(phase) * atk * math.Exp(-decay*t) * amp
	}
}

// noise adds low-passed noise; cut in 0..1 (higher = brighter), optional sweep of cut.
func (b buf) noise(start, dur, amp, cut0, cut1 float64, r *rand.Rand) {
	n := int(dur * sr)
	s := int(start * sr)
	y := 0.0
	for i := 0; i < n && s+i < len(b); i++ {
		t := float64(i) / sr
		c := cut0 + (cut1-cut0)*t/dur
		y += c * ((r.Float64()*2 - 1) - y)
		b[s+i] += y * amp * env(t, dur, 0.002)
	}
}

func write(dir, name string, b buf) {
	peak := 0.0
	for _, v := range b {
		peak = math.Max(peak, math.Abs(v))
	}
	scale := 0.85 / math.Max(peak, 1e-9)
	out := make([]byte, 44, 44+len(b)*2)
	copy(out[0:], "RIFF")
	binary.LittleEndian.PutUint32(out[4:], uint32(36+len(b)*2))
	copy(out[8:], "WAVEfmt ")
	binary.LittleEndian.PutUint32(out[16:], 16)
	binary.LittleEndian.PutUint16(out[20:], 1)
	binary.LittleEndian.PutUint16(out[22:], 1)
	binary.LittleEndian.PutUint32(out[24:], sr)
	binary.LittleEndian.PutUint32(out[28:], sr*2)
	binary.LittleEndian.PutUint16(out[32:], 2)
	binary.LittleEndian.PutUint16(out[34:], 16)
	copy(out[36:], "data")
	binary.LittleEndian.PutUint32(out[40:], uint32(len(b)*2))
	for i, v := range b {
		fade := 1.0
		if rem := len(b) - i; rem < 200 {
			fade = float64(rem) / 200
		}
		s := int16(math.Max(-1, math.Min(1, v*scale*fade)) * 32767)
		out = binary.LittleEndian.AppendUint16(out, uint16(s))
	}
	if err := os.WriteFile(filepath.Join(dir, name+".wav"), out, 0o644); err != nil {
		panic(err)
	}
}

func main() {
	dir := "app/src/main/res/raw"
	os.MkdirAll(dir, 0o755)
	r := rand.New(rand.NewSource(7))

	b := newBuf(0.09)
	b.tone(0, 0.09, 420, 600, 1, 0.3)
	write(dir, "sfx_swap", b)

	b = newBuf(0.18)
	b.tone(0, 0.09, 200, 170, 1, 1.5)
	b.tone(0.08, 0.1, 170, 140, 1, 1.5)
	write(dir, "sfx_invalid", b)

	// gem match: jewel-like tinkle — a struck crystal. Inharmonic partials
	// (glass, not organ), each decaying at its own rate, a detuned twin for
	// shimmer, a tiny impact click, and a softer second strike for "tink".
	b = newBuf(0.4)
	f := 1175.0                                 // D6 — brighter, more jewel-like
	b.noise(0, 0.015, 0.5, 0.9, 0.7, r)         // gem-on-gem impact click
	b.partial(0, 0.34, f, 0.9, 9)               // fundamental, ~0.11s ring
	b.partial(0, 0.30, f*1.004, 0.5, 11)        // detuned twin -> slow beating
	b.partial(0, 0.22, f*2.756, 0.30, 16)       // inharmonic bell partial
	b.partial(0, 0.14, f*5.404, 0.12, 24)       // bright glassy edge
	st := 0.09                                  // second strike after the first decays
	b.noise(st, 0.012, 0.25, 0.9, 0.8, r)
	b.partial(st, 0.16, f*1.5, 0.55, 16)        // upbeat "plink" a fifth above
	b.partial(st, 0.10, f*2.756, 0.18, 24)      // matching glassy edge
	write(dir, "sfx_clear", b)

	// special gem created: rising sparkle arpeggio
	b = newBuf(0.55)
	for i, f := range []float64{784, 988, 1175, 1568, 1976} {
		b.tone(float64(i)*0.07, 0.3, f, f, 0.7, 0.4)
		b.tone(float64(i)*0.07, 0.15, f*2, f*2, 0.25, 0)
	}
	write(dir, "sfx_special", b)

	// line remover: laser swoosh
	b = newBuf(0.45)
	b.tone(0, 0.4, 300, 2200, 0.8, 1)
	b.noise(0, 0.4, 1.4, 0.05, 0.6, r)
	b.tone(0.05, 0.35, 600, 4000, 0.2, 0)
	write(dir, "sfx_line", b)

	// TNT: boom
	b = newBuf(0.7)
	b.tone(0, 0.6, 140, 38, 1.4, 1)
	b.noise(0, 0.5, 2.0, 0.5, 0.03, r)
	write(dir, "sfx_tnt", b)

	// colour bomb: shimmering whoosh up then chime
	b = newBuf(0.7)
	b.tone(0, 0.35, 200, 1500, 0.6, 1)
	b.noise(0, 0.35, 0.8, 0.1, 0.5, r)
	for i, f := range []float64{1047, 1319, 1568, 2093} {
		b.tone(0.3+float64(i)*0.04, 0.35, f, f, 0.6, 0.3)
	}
	write(dir, "sfx_bomb", b)

	// rock hit: stony tick — instant contact click over a dry low-mid body,
	// with a short damped "tok" and a fleck of chipped dust. Dry and quick,
	// since it fires on every partial hit.
	b = newBuf(0.15)
	b.noise(0, 0.008, 0.8, 0.9, 0.6, r)       // contact click at the surface
	b.tone(0, 0.09, 230, 110, 1.0, 1)         // dry low-mid body, fast drop
	b.partial(0, 0.07, 620, 0.35, 30)         // damped stone "tok"
	b.noise(0.012, 0.04, 0.7, 0.4, 0.15, r)  // tiny chip of dust
	write(dir, "sfx_rock_hit", b)

	// rock break: ONE impact event — no scheduled sub-bursts, so nothing can
	// read as a separate tick. Deep thump + sub for weight, a bright crack
	// transient, then a single dense crunch body built from a few SIMULTANEOUS
	// noise layers at slightly different brightness (they beat against each
	// other for internal grit), plus a brief debris tail overlapping the fade.
	b = newBuf(0.36)
	b.tone(0, 0.13, 100, 40, 1.2, 1)           // deep collapse thump — the weight
	b.tone(0, 0.17, 52, 33, 0.7, 0)            // sub body for felt low end
	b.noise(0, 0.012, 1.7, 0.95, 0.6, r)       // bright crack transient (the snap)
	// crunch body: simultaneous layers -> one rough, gritty event
	b.noise(0, 0.12, 1.1, 0.72, 0.40, r)
	b.noise(0, 0.14, 0.8, 0.58, 0.32, r)
	b.noise(0, 0.10, 0.6, 0.85, 0.55, r)
	// brief debris tail, overlapping the body fade so it doesn't "switch"
	b.noise(0.08, 0.12, 0.4, 0.5, 0.2, r)
	write(dir, "sfx_rock_break", b)

	// level complete: fanfare
	b = newBuf(1.5)
	for i, f := range []float64{523, 659, 784, 1047} {
		b.tone(float64(i)*0.13, 0.5, f, f, 0.7, 0.6)
	}
	for _, f := range []float64{523, 659, 784, 1047, 1319} {
		b.tone(0.55, 0.9, f, f, 0.45, 0.5)
	}
	write(dir, "sfx_win", b)

	// out of moves: sad descent
	b = newBuf(0.9)
	for i, f := range []float64{392, 349, 311, 262} {
		b.tone(float64(i)*0.17, 0.35, f, f*0.97, 0.8, 0.7)
	}
	write(dir, "sfx_lose", b)

	b = newBuf(0.05)
	b.tone(0, 0.05, 900, 700, 1, 0)
	write(dir, "sfx_tap", b)

	// hammer: heavy thud with a bright clack
	b = newBuf(0.3)
	b.tone(0, 0.22, 170, 55, 1.3, 1)
	b.noise(0, 0.05, 1.8, 0.5, 0.2, r)
	b.tone(0.01, 0.08, 1500, 900, 0.3, 0)
	write(dir, "sfx_hammer", b)

	// ice: glassy crack and tinkle
	b = newBuf(0.4)
	b.noise(0, 0.06, 1.6, 0.7, 0.4, r)
	for i, f := range []float64{2349, 3136, 2794, 3951} {
		b.tone(0.02+float64(i)*0.05, 0.22, f, f*0.98, 0.35, 0)
	}
	write(dir, "sfx_ice", b)

	// ice chip: bright glassy tick — high inharmonic partials with fast
	// decays, short enough to fire on every chipped ice layer.
	b = newBuf(0.12)
	chip := 2100.0
	b.noise(0, 0.006, 0.6, 0.95, 0.7, r)        // strike tick
	b.partial(0, 0.08, chip, 0.7, 28)           // bright fundamental
	b.partial(0, 0.05, chip*2.71, 0.35, 38)     // inharmonic glass partial
	b.partial(0, 0.035, chip*5.13, 0.18, 46)    // glassy edge
	b.noise(0.008, 0.03, 0.35, 0.55, 0.35, r)  // fine glass dust
	write(dir, "sfx_ice_chip", b)

	// shuffle: airy swish up then down
	b = newBuf(0.55)
	b.noise(0, 0.5, 1.2, 0.05, 0.5, r)
	b.tone(0, 0.25, 300, 900, 0.4, 0.5)
	b.tone(0.25, 0.25, 900, 350, 0.4, 0.5)
	write(dir, "sfx_shuffle", b)
}
