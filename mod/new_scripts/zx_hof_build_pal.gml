/// zx_hof_build_pal()
// ZX: Hardcore Hall of Fame. Each run shows Link in the skin it was played
// with, and every skin has colors of its own. The game's palette picture has
// room for one skin only, so the Hall gets a small palette picture of its own,
// laid out the same way: column 0 holds the base colors that sprites are drawn
// in, column 1 the colors of run 0, column 2 those of run 1, and so on.
// Called from FileSelect_Draw(). Does nothing until g.zx_hof_dirty is set.

if(!g.zx_hof_dirty) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
if (is_undefined(p.pal_rm_curr)) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
if(!is_string(p.pal_rm_curr)) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
if (string_length(p.pal_rm_curr)<global.PAL_CHAR_PER_PAL) exit; // no palette yet !!!!!

g.zx_hof_dirty = false;

if (g.zx_hof_pal!=-1
&&  sprite_exists(g.zx_hof_pal) )
{
    sprite_delete(g.zx_hof_pal);
}
g.zx_hof_pal = -1;

var _COUNT = clamp(val(g.zx_hof[?"n"]), 0,10);
if(!_COUNT) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!


var _i,_j, _palette, _skin;
var _W = _COUNT+1;
var _H = global.COLORS_PER_PALETTE;
var _SKIN_COUNT = val(global.pc.dm_skins[?STR_Set+STR_Count], 1);

var _SURF = surface_create(_W,_H);
surface_set_target(_SURF);
draw_clear_alpha(c_black,0);

for(_i=0; _i<_W; _i++)
{
    if (_i==0)
    {
        _palette = string_copy(p.pal_rm_curr, 1, global.PAL_CHAR_PER_PAL);
    }
    else
    {
        _skin    = clamp(val(g.zx_hof[?"skin"+string(_i-1)]), 0,max(0,_SKIN_COUNT-1));
        _palette = get_pc_skin_palette(_skin); // the 3 tunics. The first one is used.
    }

    for(_j=0; _j<_H; _j++)
    {
        draw_point_colour(_i,_j, str_hex(string_copy(_palette, (_j*global.PAL_CHAR_PER_COLOR)+1, global.PAL_CHAR_PER_COLOR)));
    }
}

g.zx_hof_pal = sprite_create_from_surface(_SURF, 0,0, _W,_H, 0,0, 0,0);

surface_reset_target();
surface_free(_SURF);
