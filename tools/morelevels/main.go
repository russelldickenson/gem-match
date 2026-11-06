// Writes levels 31-50 (genlevels covers 1-30) to app/src/main/assets/levels. Run from repo root: go run ./tools/genlevels
// Move counts were tuned with GEM_TUNE=1 GEM_TUNE_FROM=31 (see DifficultyReportTest).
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
}

var all = []string{"ruby", "emerald", "sapphire", "citrine", "amethyst", "opal"}

func g(gem string, n int) goal { return goal{"gem", gem, n} }
func r(n int) goal             { return goal{Type: "rock", Count: n} }

const open = "........"

func main() {
	empty := strings.Split(strings.Repeat(open+",", 8)[:71], ",")
	specs := []struct {
		moves int
		goals []goal
		lay   []string
	}{
		{24, []goal{g("citrine", 16), g("opal", 14), g("amethyst", 12)}, empty},
		{16, []goal{r(6), g("ruby", 14)}, []string{open, "..r..r..", open, ".r....r.", ".r....r.", open, "..r..r..", open}},
		{20, []goal{r(4), g("emerald", 14), g("sapphire", 12)}, []string{"#......#", open, "...RR...", open, open, "...RR...", open, "#......#"}},
		{40, []goal{r(8), g("opal", 16)}, []string{"##....##", ".S....S.", open, "...rr...", "...rr...", open, ".S....S.", "##....##"}},
		{28, []goal{g("ruby", 18), g("amethyst", 16), g("citrine", 12)}, empty},
		{46, []goal{r(8), g("citrine", 16)}, []string{"...RR...", "...RR...", "#......#", open, open, "#......#", "...RR...", "...RR..."}},
		{20, []goal{r(7), g("sapphire", 14), g("ruby", 12)}, []string{"r.......", ".r......", "..r.....", "...r....", "....r...", ".....r..", "......r.", "......r."}},
		{26, []goal{r(4), g("emerald", 16), g("opal", 14)}, []string{"S######S", open, open, "...SS...", "...SS...", open, open, "S######S"}},
		{22, []goal{r(10), g("amethyst", 16)}, []string{open, ".r.RR.r.", open, "R..SS..R", "R..SS..R", open, ".r.RR.r.", open}},
		{26, []goal{g("sapphire", 18), g("emerald", 16), g("opal", 14)}, empty},
		{30, []goal{r(12), g("ruby", 16)}, []string{"##....##", "#.RRRR.#", open, "..S..S..", "..S..S..", open, "#.RRRR.#", "##....##"}},
		{24, []goal{r(8), g("citrine", 16), g("emerald", 14)}, []string{open, "RRR..RRR", open, open, open, open, "RRR..RRR", open}},
		{38, []goal{r(10), g("sapphire", 16), g("amethyst", 14)}, []string{"S......S", ".r....r.", "..R..R..", open, open, "..R..R..", ".r....r.", "S......S"}},
		{44, []goal{r(12), g("opal", 18)}, []string{"#.S..S.#", open, "R..SS..R", open, open, "R..SS..R", open, "#.S..S.#"}},
		{26, []goal{g("ruby", 20), g("emerald", 18), g("sapphire", 16)}, empty},
		{24, []goal{r(12), g("ruby", 16), g("citrine", 14)}, []string{"S.S..S.S", open, ".RRRRRR.", open, open, ".RRRRRR.", open, "S.S..S.S"}},
		{28, []goal{r(10), g("emerald", 18), g("amethyst", 16)}, []string{"##SSSS##", "#......#", open, "R..RR..R", "R..RR..R", open, "#......#", "##SSSS##"}},
		{24, []goal{r(14), g("opal", 18), g("sapphire", 14)}, []string{"S..SS..S", ".R.rr.R.", open, "rR....Rr", "rR....Rr", open, ".R.rr.R.", "S..SS..S"}},
		{28, []goal{r(12), g("ruby", 18), g("citrine", 16), g("amethyst", 14)}, []string{"S#....#S", "#.RRRR.#", ".R.SS.R.", open, open, ".R.SS.R.", "#.RRRR.#", "S#....#S"}},
		{26, []goal{g("ruby", 22), g("emerald", 20), g("sapphire", 18), g("opal", 16)}, empty},
	}
	for i, s := range specs {
		id := 31 + i
		l := level{id, 8, 8, s.moves, all, s.goals, s.lay, 1000 + id}
		b, _ := json.MarshalIndent(l, "", "  ")
		path := fmt.Sprintf("app/src/main/assets/levels/level_%03d.json", id)
		if err := os.WriteFile(path, append(b, '\n'), 0o644); err != nil {
			panic(err)
		}
	}
}
