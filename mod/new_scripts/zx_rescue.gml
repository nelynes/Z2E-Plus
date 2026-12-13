/// zx_rescue()
// ZX: true if falling into lava or deep water should carry Link back to solid ground
// instead of taking a life. Either the rescue fairy item, or DIFFICULTY > LAVA & WATER RESCUE.


return (f.items&ITM_FRY1) || g.zx_val[13];