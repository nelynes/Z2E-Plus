/// zx_width_locks(picture width)
// ZX: true if the current scene's camera is locked to its centre, horizontally, at this picture width.
// The same rule as in g_Room_Start().

var                            _ZX_SCENE = g.rm_name;
if (global.SceneRando_enabled) _ZX_SCENE = val(f.dm_rando[?dk_SceneRando+STR_Scene+STR_Randomized+g.rm_name], _ZX_SCENE);

if (clamp(val(g.dm_rm[?_ZX_SCENE+STR_View+STR_Data]), $0,$3) & $2) return true;
if (argument0>g.rm_w) return true;
if (g.rm_pages_x==2 && argument0>=480) return true;
return false;
