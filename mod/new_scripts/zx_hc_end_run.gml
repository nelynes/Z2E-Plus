/// zx_hc_end_run()
// ZX: Hardcore mode. FORCE GAMEOVER, from update_QuitAppMenu(). It is a game
// over like any other: the run ends and the file is marked dead.

if(!g.zx_hc) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!

g.zx_hc_quitting = true; // zx_hc_update() has nothing left to keep track of

f.death_count += max(0,lives-1);
lives = 1;
zx_hc_death(); // saves, with this last life counted, and marks the file dead
f.death_count++;
lives = 0;
