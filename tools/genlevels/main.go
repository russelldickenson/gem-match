// genlevels writes app/src/main/assets/levels/level_NNN.json.
// Run from the repo root: go run ./tools/genlevels
package main

import (
	"encoding/json"
	"fmt"
	"os"
	"strings"
)

type goal struct {
	Type  string `json:"type"`
	Gem   string `json:"gem,omitempty"`
	Count int    `json:"count"`
}

type level struct {
	ID       int      `json:"id"`
	Rows     int      `json:"rows"`
	Cols     int      `json:"cols"`
	Moves    int      `json:"moves"`
	GemTypes []string `json:"gemTypes"`
	Goals    []goal   `json:"goals"`
	Layout   []string `json:"layout"`
	Seed     int      `json:"seed"`
	Ice      []string `json:"ice,omitempty"`
}

var all = []string{"ruby", "emerald", "sapphire", "citrine", "amethyst", "opal", "quartz", "turquoise"}

func g(gem string, n int) goal { return goal{Type: "gem", Gem: gem, Count: n} }
func rocks(n int) goal         { return goal{Type: "rock", Count: n} }

func grid(rows, cols int, marks map[[2]int]byte) []string {
	out := make([]string, rows)
	for r := 0; r < rows; r++ {
		b := []byte(strings.Repeat(".", cols))
		for c := 0; c < cols; c++ {
			if m, ok := marks[[2]int{r, c}]; ok {
				b[c] = m
			}
		}
		out[r] = string(b)
	}
	return out
}

func mk(rows, cols int, pts string, ch byte, into map[[2]int]byte) {
	// pts like "3,3 3,4"
	for _, p := range strings.Fields(pts) {
		var r, c int
		fmt.Sscanf(p, "%d,%d", &r, &c)
		into[[2]int{r, c}] = ch
	}
}

func main() {
	var levels []level
	addI := func(moves, n int, goals []goal, layout, ice []string) {
		id := len(levels) + 1
		rows, cols := len(layout), len(layout[0])
		levels = append(levels, level{ID: id, Rows: rows, Cols: cols, Moves: moves, GemTypes: all[:n], Goals: goals, Layout: layout, Seed: 1000 + id, Ice: ice})
	}
	add := func(moves, n int, goals []goal, layout []string) { addI(moves, n, goals, layout, nil) }
	plain := grid(8, 8, nil)

	// 1-5: teaching, no rocks, 4 gems
	add(20, 4, []goal{g("ruby", 10)}, plain)
	add(20, 4, []goal{g("ruby", 10), g("sapphire", 8)}, plain)
	add(22, 4, []goal{g("emerald", 12), g("citrine", 10)}, plain)
	add(22, 4, []goal{g("ruby", 14), g("emerald", 12)}, plain)
	add(26, 4, []goal{g("ruby", 10), g("sapphire", 8)}, plain) // easier

	// 6-10: rocks introduced
	m := map[[2]int]byte{}
	mk(8, 8, "3,3 3,4", 'R', m)
	add(22, 4, []goal{rocks(2), g("ruby", 10)}, grid(8, 8, m))
	m = map[[2]int]byte{}
	mk(8, 8, "3,2 3,5 4,3 4,4", 'r', m)
	add(22, 4, []goal{rocks(4), g("sapphire", 10)}, grid(8, 8, m))
	m = map[[2]int]byte{}
	mk(8, 8, "2,2 2,5 5,2 5,5", 'R', m)
	add(24, 4, []goal{rocks(4), g("emerald", 10)}, grid(8, 8, m))
	m = map[[2]int]byte{}
	mk(8, 8, "3,1 3,3 3,4 3,6", 'R', m)
	add(24, 5, []goal{rocks(4), g("ruby", 10), g("citrine", 8)}, grid(8, 8, m))
	m = map[[2]int]byte{}
	mk(8, 8, "3,3 4,4", 'R', m)
	add(28, 5, []goal{rocks(2), g("amethyst", 10)}, grid(8, 8, m)) // easier

	// 11-15: 5 gems, holes
	m = map[[2]int]byte{}
	mk(8, 8, "0,0 0,7 7,0 7,7", '#', m)
	add(24, 5, []goal{g("ruby", 12), g("emerald", 10), g("amethyst", 8)}, grid(8, 8, m))
	m = map[[2]int]byte{}
	mk(8, 8, "0,0 0,1 0,6 0,7 7,0 7,1 7,6 7,7", '#', m)
	mk(8, 8, "3,3 3,4 4,3 4,4", 'R', m)
	add(26, 5, []goal{rocks(4), g("sapphire", 12)}, grid(8, 8, m))
	m = map[[2]int]byte{}
	mk(7, 7, "0,0 0,6 6,0 6,6", '#', m)
	mk(7, 7, "3,3", 'S', m)
	add(26, 6, []goal{rocks(1), g("citrine", 14), g("opal", 10)}, grid(7, 7, m))
	m = map[[2]int]byte{}
	mk(8, 8, "2,1 2,3 2,4 2,6 5,1 5,3 5,4 5,6", 'R', m)
	add(28, 5, []goal{rocks(6), g("ruby", 12)}, grid(8, 8, m))
	add(32, 5, []goal{g("emerald", 12), g("amethyst", 10)}, plain) // easier

	// 16-20: 6 gems
	m = map[[2]int]byte{}
	mk(8, 8, "3,0 3,1 3,6 3,7", 'R', m)
	add(28, 6, []goal{rocks(4), g("ruby", 10), g("opal", 8)}, grid(8, 8, m))
	m = map[[2]int]byte{}
	mk(8, 8, "1,3 1,4 6,3 6,4", 'S', m)
	add(30, 6, []goal{rocks(4), g("sapphire", 10), g("citrine", 10)}, grid(8, 8, m))
	m = map[[2]int]byte{}
	mk(8, 8, "0,3 0,4 7,3 7,4", '#', m)
	mk(8, 8, "3,2 3,5 4,2 4,5", 'R', m)
	add(30, 6, []goal{rocks(4), g("emerald", 12), g("amethyst", 10)}, grid(8, 8, m))
	m = map[[2]int]byte{}
	mk(8, 8, "2,2 2,3 2,4 2,5 5,2 5,3 5,4 5,5", 'R', m)
	add(32, 6, []goal{rocks(6), g("ruby", 12), g("opal", 12)}, grid(8, 8, m))
	add(36, 6, []goal{g("ruby", 12), g("emerald", 10), g("sapphire", 10)}, plain) // easier

	generate(addI)

	// Moves tuned with the greedy bot (DifficultyReportTest, GEM_TUNE=1) so win rates fall steadily from level 6,
	// with an easier level every 5th and a hard finale. Levels 1-5 keep generous moves; 6-20 get a +2 learning buffer.
	tuned := map[int]int{
		6: 14, 7: 12, 8: 20, 9: 22, 10: 24, 11: 16, 12: 20, 13: 28, 14: 16, 15: 16,
		16: 34, 17: 38, 18: 22, 19: 24, 20: 22,
	}
	for id, m := range tunedGenerated {
		tuned[id] = m
	}
	for i := range levels {
		if m, ok := tuned[levels[i].ID]; ok {
			levels[i].Moves = m
		}
	}

	if err := os.MkdirAll("app/src/main/assets/levels", 0o755); err != nil {
		panic(err)
	}
	for _, l := range levels {
		b, _ := json.MarshalIndent(l, "", "  ")
		name := fmt.Sprintf("app/src/main/assets/levels/level_%03d.json", l.ID)
		if err := os.WriteFile(name, append(b, '\n'), 0o644); err != nil {
			panic(err)
		}
	}
	fmt.Println("wrote", len(levels), "levels")
}
