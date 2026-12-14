/// zx_dim_palette()
// ZX: DIFFICULTY > DARK ROOMS: DIM (g.zx_val[16]==1). Called by update_scene_palette().
// Fills the dark half of p.pal_rm_new with the room's lit colors at a part of their brightness:
// 15% with no light, and halfway from there to full with one light (the candle, or one lit torch).
// With two lights the game uses the lit half itself.


if (g.zx_val[16]!=1 
||  p.pal_rm_dark_idx<0 
||  g.rm_brightness>=g.RM_BRIGHTNESS_MAX 
||  string_length(p.pal_rm_new)<global.PAL_CHAR_PER_SCENE )
{
    exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
}


var _pi, _i, _pos, _color, _val, _dim;
var _LEVEL = string(g.rm_brightness);
var _SCALE = 0.15 + (0.85 * (g.rm_brightness/g.RM_BRIGHTNESS_MAX)); // 15%, 57%
var _LIT   = string_copy(p.pal_rm_new, 1, global.PAL_CHAR_PER_SET);
var _dark  = "";


if (g.zx_dim_key!=_LEVEL+_LIT) // only when the lit colors or the light changed
{
    for(_pi=0; _pi<p.PAL_PER_SET; _pi++)
    {
        _pos = get_pal_pos(_pi);
        
        if (_pi==global.PI_BASE 
        ||  _pi==global.PI_GUI1 
        ||  _pi==global.PI_GUI2 
        ||  _pi==global.PI_GUI3 
        ||  _pi==global.PI_GUI4 
        ||  _pi==global.PI_SPELL_PC1 
        ||  _pi==global.PI_SPELL_PC2 
        ||  _pi==global.PI_SPELL_PC3 )
        {   // menus, HUD and spell flashes keep the game's dark set
            _dark += string_copy(p.pal_rm_new, _pos+global.PAL_CHAR_PER_SET, global.PAL_CHAR_PER_PAL);
            continue;//_pi
        }
        
        for(_i=0; _i<global.COLORS_PER_PALETTE; _i++)
        {
            _color = string_copy(_LIT, _pos+(_i*global.PAL_CHAR_PER_COLOR), global.PAL_CHAR_PER_COLOR);
            _dim   = g.zx_dim_map[?_LEVEL+_color];
            if (is_undefined(_dim))
            {
                _val  = str_hex(_color);
                _dim  = color_str( (floor(((_val>>16)&$FF)*_SCALE)<<16) 
                                 | (floor(((_val>> 8)&$FF)*_SCALE)<< 8) 
                                 |  floor(( _val     &$FF)*_SCALE) );
                g.zx_dim_map[?_LEVEL+_color] = _dim;
            }
            _dark += _dim;
        }
    }
    
    g.zx_dim_key = _LEVEL+_LIT;
    g.zx_dim_pal = _dark;
}


p.pal_rm_new = _LIT + g.zx_dim_pal;