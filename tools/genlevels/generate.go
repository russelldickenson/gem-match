package main

import (
	"math/rand"
	"strings"
)

// Levels 21-100 are composed from three independent layers: hole shape, rock pattern and ice pattern.
// Ice arrives at level 21, the 7th gem (quartz) at 31 and the 8th (turquoise) at 51.

type cells = [][2]int

var holeShapes = []struct {
	name string
	at   cells
}{
	{"open", nil},
	{"corners", cells{{0, 0}, {0, 7}, {7, 0}, {7, 7}}},
	{"notches", cells{{0, 3}, {0, 4}, {7, 3}, {7, 4}}},
	{"sides", cells{{3, 0}, {4, 0}, {3, 7}, {4, 7}}},
	{"bigcorners", cells{{0, 0}, {0, 1}, {1, 0}, {0, 6}, {0, 7}, {1, 7}, {6, 0}, {7, 0}, {7, 1}, {6, 7}, {7, 6}, {7, 7}}},
}

var rockPatterns = []struct {
	sym byte
	at  cells
}{
	{'R', cells{{3, 3}, {3, 4}, {4, 3}, {4, 4}}},
	{'R', cells{{2, 2}, {2, 5}, {5, 2}, {5, 5}}},
	{'r', cells{{3, 2}, {3, 5}, {4, 3}, {4, 4}}},
	{'S', cells{{2, 3}, {2, 4}, {3, 2}, {3, 5}, {4, 2}, {4, 5}, {5, 3}, {5, 4}}},
	{'R', cells{{3, 0}, {4, 0}, {3, 7}, {4, 7}, {1, 3}, {1, 4}, {6, 3}, {6, 4}}},
	{'S', cells{{1, 2}, {1, 5}, {3, 0}, {3, 7}, {4, 0}, {4, 7}, {6, 2}, {6, 5}}},
	{'r', cells{{1, 1}, {2, 2}, {3, 3}, {4, 4}, {5, 5}, {6, 6}}},
	{'R', cells{{2, 1}, {2, 3}, {2, 4}, {2, 6}, {5, 1}, {5, 3}, {5, 4}, {5, 6}}},
}

func rect(r0, r1, c0, c1 int) cells {
	var out cells
	for r := r0; r <= r1; r++ {
		for c := c0; c <= c1; c++ {
			out = append(out, [2]int{r, c})
		}
	}
	return out
}

var icePatterns = func() []cells {
	var ring, cross, diamond cells
	for r := 0; r < 8; r++ {
		for c := 0; c < 8; c++ {
			if r == 0 || r == 7 || c == 0 || c == 7 {
				ring = append(ring, [2]int{r, c})
			}
			if r == 3 || r == 4 || c == 3 || c == 4 {
				cross = append(cross, [2]int{r, c})
			}
			d := abs(r*2-7) + abs(c*2-7) // 2*manhattan distance from the board centre
			if d <= 8 {
				diamond = append(diamond, [2]int{r, c})
			}
		}
	}
	return []cells{
		rect(2, 5, 2, 5), // centre block
		rect(6, 7, 0, 7), // bottom rows
		ring,
		cross,
		rect(0, 7, 0, 1), // left columns
		diamond,
		rect(0, 1, 0, 7), // top rows
	}
}()

func abs(x int) int {
	if x < 0 {
		return -x
	}
	return x
}

func gemCount(types []string, id int) int {
	switch {
	case id >= 51:
		return 8
	case id >= 31:
		return 7
	}
	return 6
}

// compose builds the layout and ice rows; hp is the ice strength. Ice and rocks never sit on holes or each other.
func compose(hole int, rock int, iceP int, hp byte) (layout, ice []string, rocks, iceCells int) {
	lay := make([][]byte, 8)
	ic := make([][]byte, 8)
	for r := range lay {
		lay[r] = []byte(strings.Repeat(".", 8))
		ic[r] = []byte(strings.Repeat(".", 8))
	}
	for _, p := range holeShapes[hole].at {
		lay[p[0]][p[1]] = '#'
	}
	if rock >= 0 {
		rp := rockPatterns[rock]
		for _, p := range rp.at {
			if lay[p[0]][p[1]] == '.' {
				lay[p[0]][p[1]] = rp.sym
				rocks++
			}
		}
	}
	if iceP >= 0 {
		for _, p := range icePatterns[iceP] {
			if lay[p[0]][p[1]] == '.' {
				ic[p[0]][p[1]] = hp
				iceCells++
			}
		}
	}
	// edge shapes (bottom, ring, sides, top) are slow to clear, so their goal asks for about half of the cells
	if iceP == 1 || iceP == 2 || iceP == 4 || iceP == 6 {
		iceCells = iceCells * 55 / 100
	}
	for r := range lay {
		layout = append(layout, string(lay[r]))
		ice = append(ice, string(ic[r]))
	}
	if iceCells == 0 {
		ice = nil
	}
	return
}

// newGem picks the level's showcase gem from the 7th/8th types.
func newGem(id int) string {
	switch {
	case id >= 51 && id%2 == 1:
		return "turquoise"
	case id >= 31:
		return "quartz"
	}
	return ""
}

func generate(add func(moves, n int, goals []goal, layout []string, ice []string)) {
	for id := 21; id <= 100; id++ {
		n := gemCount(all, id)
		types := all[:n]
		// two plain gem goals, rotated so every type shows up; levels from 31 always feature a new gem
		count := 10 + (id-20)/10
		if n == 8 {
			count -= 2
		}
		a := types[(id*3)%6]
		b := types[(id*5+2)%6]
		if a == b {
			b = types[(id*5+3)%6]
		}
		if ng := newGem(id); ng != "" {
			b = ng
		}
		gemGoals := []goal{g(a, count+2), g(b, count)}
		hp := byte('1')
		if id >= 40 && id%2 == 0 {
			hp = '2'
		}
		rn := rand.New(rand.NewSource(int64(id) * 7919))
		hole := rn.Intn(len(holeShapes))
		rock := rn.Intn(len(rockPatterns))
		iceP := rn.Intn(len(icePatterns))
		// two-hit ice only on centre-weighted shapes (block, cross, diamond); edge rows are too slow to clear twice
		central := []int{0, 3, 5}
		if hp == '2' {
			iceP = central[rn.Intn(len(central))]
		}

		var layout, ice []string
		var goals []goal
		iceGoal := func(cellsN int) goal {
			if hp == '2' {
				return goal{Type: "ice", Count: min(cellsN, 8+(id-20)/8)}
			}
			return goal{Type: "ice", Count: min(cellsN, 12+(id-20)/6)}
		}
		switch id % 10 {
		case 1: // ice goal alone
			var ic int
			layout, ice, _, ic = compose(0, -1, iceP, hp)
			goals = []goal{iceGoal(ic)}
			if id >= 31 {
				goals = append(goals, g(b, count-2))
			}
		case 2: // rocks and gems
			var rk int
			layout, ice, rk, _ = compose(hole, rock, -1, hp)
			goals = append([]goal{rocks(rk)}, gemGoals...)
		case 3: // ice over rocks' neighbours
			var rk, ic int
			layout, ice, rk, ic = compose(hole, rock, iceP, hp)
			goals = []goal{iceGoal(ic), rocks(min(rk, 6)), g(b, count)}
		case 4: // ice and gems
			var ic int
			layout, ice, _, ic = compose(hole, -1, iceP, hp)
			goals = []goal{iceGoal(ic), g(a, count)}
		case 5: // easier: gems only
			layout, ice, _, _ = compose(0, -1, -1, hp)
			goals = append(gemGoals, g(types[(id*7+1)%6], count-2))
		case 6: // rocks and ice together
			var rk, ic int
			layout, ice, rk, ic = compose(hole, rock, iceP, hp)
			goals = []goal{iceGoal(ic), rocks(rk)}
		case 7: // holes, ice, gems
			var ic int
			layout, ice, _, ic = compose(1+hole%4, -1, iceP, hp)
			goals = []goal{iceGoal(ic), g(a, count), g(b, count-2)}
		case 8: // tough rocks, gems
			var rk int
			layout, ice, rk, _ = compose(hole, (rock+3)%len(rockPatterns), -1, hp)
			goals = append([]goal{rocks(rk)}, gemGoals...)
		case 9: // ice and rocks
			var rk, ic int
			layout, ice, rk, ic = compose(hole, rock, pickIce(hp, (iceP+2)%len(icePatterns)), hp)
			goals = []goal{iceGoal(ic), rocks(min(rk, 8)), g(a, count)}
		default: // 0: zone finale, everything at once
			var rk, ic int
			layout, ice, rk, ic = compose(1+hole%4, (rock+1)%len(rockPatterns), pickIce(hp, (iceP+1)%len(icePatterns)), hp)
			goals = []goal{iceGoal(ic), rocks(min(rk, 8)), g(a, count), g(b, count)}
		}
		add(30, n, goals, layout, ice)
	}
}

// tunedGenerated: greedy-bot tuned move counts (GEM_TUNE=1 GEM_TUNE_FROM=21) plus 2 for human play, minimum 14.
var tunedGenerated = map[int]int{
	21:  14,
	22:  20,
	23:  20,
	24:  14,
	25:  20,
	26:  20,
	27:  14,
	28:  44,
	29:  14,
	30:  20,
	31:  18,
	32:  30,
	33:  28,
	34:  26,
	35:  30,
	36:  24,
	37:  26,
	38:  34,
	39:  24,
	40:  26,
	41:  22,
	42:  36,
	43:  30,
	44:  22,
	45:  30,
	46:  26,
	47:  26,
	48:  30,
	49:  24,
	50:  30,
	51:  20,
	52:  40,
	53:  38,
	54:  24,
	55:  34,
	56:  36,
	57:  28,
	58:  44,
	59:  32,
	60:  52,
	61:  24,
	62:  34,
	63:  32,
	64:  26,
	65:  38,
	66:  32,
	67:  28,
	68:  42,
	69:  30,
	70:  42,
	71:  24,
	72:  36,
	73:  34,
	74:  28,
	75:  38,
	76:  48,
	77:  30,
	78:  38,
	79:  36,
	80:  34,
	81:  24,
	82:  38,
	83:  32,
	84:  30,
	85:  42,
	86:  24,
	87:  36,
	88:  48,
	89:  44,
	90:  36,
	91:  24,
	92:  38,
	93:  34,
	94:  30,
	95:  40,
	96:  28,
	97:  34,
	98:  42,
	99:  32,
	100: 46,
}

// pickIce keeps two-hit ice on centre-weighted shapes (indices 0 block, 3 cross, 5 diamond).
func pickIce(hp byte, p int) int {
	if hp != '2' || p == 0 || p == 3 || p == 5 {
		return p
	}
	return []int{0, 3, 5}[p%3]
}
