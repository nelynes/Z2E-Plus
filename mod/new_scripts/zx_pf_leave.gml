/// zx_pf_leave()
// ZX: settings per save file. Back at the title or file select screen: the
// settings of the title screen come back.

var _i;

if(!g.zx_pf) exit; // !!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!

with(g)
{
    for(_i=0; _i<ZX_COUNT; _i++)
    {
        if(!zx_pf_is(_i)) continue;//_i
        zx_val[_i]  = zx_pf_val[_i];
        zx_cust[_i] = zx_pf_cust[_i];
    }
    zx_pf = 0;
}

zx_apply();
