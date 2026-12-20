/// zx_fairy_cancel()
// ZX: Redux rule, the jump button ends the Fairy spell. Called by the player
// object. Link is taller and wider than the fairy, so the spell only ends
// where his whole body is clear of solid tiles. Otherwise nothing happens and
// the fairy flies on. Returns true if the spell ended.

if(!pc_is_fairy() 
||  colliding_locked_door ) // not inside a keyhole
{
    return false;
}

g.spells_active &= ~SPL_FARY;
PC_update_1a();   // Link's size and collision points
updateCSPoints();

var _XL = csLft1X;
var _XR = csRgt1X;
var _XC = (csTop1X+csTop2X)>>1;
var _YT = csTop1Y;
var _YB = csBtm1Y-1; // the lowest row of his body. csBtm is the row under his feet
var _blocked = false;
var _y;
for(_y=_YT; _y<_YB+8; _y+=8)
{
    var _Y = min(_y,_YB);
    if (collide_solid_grid(_XL,_Y) 
    ||  collide_solid_grid(_XC,_Y) 
    ||  collide_solid_grid(_XR,_Y) )
    {
        _blocked = true;
        break;
    }
}

if (_blocked)
{
    g.spells_active |= SPL_FARY;
    PC_update_1a();
    updateCSPoints();
    return false;
}

is_fairy = false;

var _DURATION = p.SpellFlash_DURATION1;
p.Flash_Pal_timer     = _DURATION;
p.SpellFlash_PC_timer = _DURATION;
aud_play_sound(get_audio_theme_track(STR_Cast+STR_Spell));

return true;
