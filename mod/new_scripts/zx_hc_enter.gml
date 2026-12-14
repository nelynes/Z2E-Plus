/// zx_hc_enter()
// ZX: Hardcore mode starts for the file that was just loaded.
// The settings are the file's own, see zx_pf_enter(). zx_hc_enforce() keeps them within the rules.

var _i;

with(g)
{
    if(!zx_hc)
    {
        zx_hc_dt = DevTools_state;
        zx_hc_dd = DevDash_state;
        zx_hc_dj = DoubleJump_state;
    }

    zx_hc          = true;
    zx_hc_quitting = false;
    zx_hc_dying    = false;
    zx_hc_pending  = false;
    zx_hc_t        = 0;
    zx_hc_reen     = "";
    zx_hc_p_lives  = -1;
    zx_hc_p_hp     = -1;
    zx_hc_p_mp     = -1;
    zx_hc_hp       = -1;
    zx_hc_mp       = -1;
    zx_hc_lives    = 0;
    zx_hc_xp       = 0;
}

zx_hc_enforce();
zx_apply();
