/// zx_hc_enforce()
// ZX: Hardcore mode. Holds the locked settings and turns the cheats off.
// Runs every frame while a Hardcore file is being played.

var _i, _v;
var _CHANGED = false;

with(g)
{
    for(_i=0; _i<ZX_COUNT; _i++)
    {
        if(!zx_hc_locked(_i)) continue;//_i
        _v = zx_hc_clamp(_i, zx_val[_i]);
        if (_v!=zx_val[_i])
        {
            zx_val[_i] = _v;
            _CHANGED = true;
        }
    }

    zx_val[12] = 1; // the preset is CUSTOM, so the settings that may be made harder are open

    DevTools_state   = false;
    DevDash_state    = 0;
    DoubleJump_state = false;
    dev_invState     = 0;
}

if (_CHANGED) zx_apply();
