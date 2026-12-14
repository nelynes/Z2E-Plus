/// zx_hc_save(fast)
// ZX: Hardcore mode. Saves the file the way a town's save point does, and
// where to come back. fast: leave the randomizer's spoiler file for later.

g.zx_fast_save = argument0;
file_save(f.file_num, false);
g.zx_fast_save = false;

zx_hc_write(0);
