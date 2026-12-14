/// zx_hc_leave()
// ZX: Hardcore mode ends: back at the title or file select screen, or another
// file was loaded. The player's own settings come back.

var _i;

if(!g.zx_hc)
{
    zx_pf_leave(); // the settings of the title screen come back
    exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
}

with(g)
{
    DevTools_state   = zx_hc_dt;
    DevDash_state    = zx_hc_dd;
    DoubleJump_state = zx_hc_dj;

    zx_hc          = false;
    zx_hc_pending  = false;
    zx_hc_quitting = false;
    zx_hc_dying    = false;
    zx_hc_p_lives  = -1;
    zx_hc_p_hp     = -1;
    zx_hc_p_mp     = -1;
}

zx_pf_leave(); // the settings of the title screen come back
zx_apply();
