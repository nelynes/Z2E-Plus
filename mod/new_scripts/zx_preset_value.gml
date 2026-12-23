/// zx_preset_value(preset, setting index)
// ZX: the value a locked preset gives a zx_in_preset() setting.
// preset 0, Z2E STOCK: Hoverbat's value.
// preset 2, REDUX: the same, with every Redux rule (settings 17 to 25) turned on,
//           and the two gameplay settings Redux changes: magic cost half, no XP drain.

if (argument0==2)
{
    if (argument1>=17 && argument1<=25) return 1;
    if (argument1==2)  return 1; // magic cost: half
    if (argument1==15) return 2; // some enemies drain XP on hit: no drain
}

return g.zx_stock[argument1];
